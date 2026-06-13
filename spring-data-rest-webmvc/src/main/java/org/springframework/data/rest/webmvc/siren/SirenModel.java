/*
 * Copyright 2025-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.data.rest.webmvc.siren;

import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.annotation.JsonSerialize;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import org.springframework.hateoas.Link;
import org.springframework.hateoas.Links;
import org.springframework.hateoas.RepresentationModel;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * Siren entity model representing the root entity in the Siren hypermedia format
 * ({@code application/vnd.siren+json}).
 * <p>
 * Extends {@link RepresentationModel} so that type-constrained message converters
 * recognize it as a Spring HATEOAS model type. The inherited links are serialized
 * in Siren format via a custom {@link SirenLinksSerializer}.
 *
 * @see <a href="https://github.com/kevinswiber/siren">Siren specification</a>
 */
@JsonPropertyOrder({ "class", "properties", "entities", "actions", "links", "title" })
@JsonInclude(Include.NON_NULL)
public class SirenModel extends RepresentationModel<SirenModel> {

	/**
	 * Siren "class" — describes the nature of the entity (e.g., ["person"]).
	 */
	@JsonProperty("class")
	public List<String> classes = new ArrayList<>();

	/**
	 * Scalar properties of the entity (associations excluded).
	 */
	@JsonInclude(Include.NON_EMPTY)
	public @Nullable Map<String, Object> properties;

	/**
	 * Embedded sub-entities (Siren equivalent of HAL _embedded).
	 */
	@JsonInclude(Include.NON_EMPTY)
	public List<SirenSubEntity> entities = new ArrayList<>();

	/**
	 * Available actions (form-like interactions).
	 */
	@JsonInclude(Include.NON_EMPTY)
	public @Nullable List<SirenAction> actions;

	/**
	 * Optional human-readable title.
	 */
	public @Nullable String title;

	/**
	 * Returns the links in Siren format. Overrides the inherited HATEOAS links serialization
	 * to produce the Siren array-of-objects format instead of HAL's map format.
	 */
	@Override
	@JsonProperty("links")
	@JsonSerialize(using = SirenLinksSerializer.class)
	public Links getLinks() {
		return super.getLinks();
	}

	/**
	 * Custom Jackson serializer that writes Spring HATEOAS {@link Links} in Siren format.
	 * Siren links are an array of objects with {@code rel} as a list, unlike HAL's map format.
	 */
	static class SirenLinksSerializer extends ValueSerializer<Links> {

		@Override
		public void serialize(Links value, JsonGenerator gen, SerializationContext ctxt) throws JacksonException {

			gen.writeStartArray();

			for (Link link : value) {
				gen.writeStartObject();

				gen.writeArrayFieldStart("rel");
				gen.writeString(link.getRel().value());
				gen.writeEndArray();

				gen.writeStringField("href", link.getHref());

				link.getType().ifPresent(t -> writeStringField(gen, "type", t));
				link.getTitle().ifPresent(t -> writeStringField(gen, "title", t));

				gen.writeEndObject();
			}

			gen.writeEndArray();
		}

		private static void writeStringField(JsonGenerator gen, String fieldName, String value) {
			try {
				gen.writeStringField(fieldName, value);
			} catch (Exception e) {
				// Ignore optional fields
			}
		}
	}
}
