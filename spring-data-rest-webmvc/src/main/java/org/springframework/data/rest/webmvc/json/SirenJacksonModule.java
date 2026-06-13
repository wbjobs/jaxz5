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
package org.springframework.data.rest.webmvc.json;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.Version;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.StdSerializer;

import java.io.Serial;
import java.util.Collections;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.webmvc.PersistentEntityResource;
import org.springframework.data.rest.webmvc.mapping.LinkCollector;
import org.springframework.hateoas.AffordanceModel;
import org.springframework.hateoas.AffordanceModel.PropertyMetadata;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.LinkRelation;
import org.springframework.hateoas.Links;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.LinkRelationProvider;
import org.springframework.hateoas.server.core.EmbeddedWrapper;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;

/**
 * Jackson 3 module to render Spring HATEOAS representation models as the Siren media type
 * ({@code application/vnd.siren+json}). Unlike HAL ({@code _embedded}/{@code _links}), Siren structures a resource as
 * {@code class}, {@code properties}, {@code entities}, {@code actions} and {@code links}.
 * <p>
 * Single resources and collection resources both funnel through {@link SirenEntityWriter} so that nested (sub-)entities
 * are rendered consistently. State-changing {@link org.springframework.hateoas.Affordance affordances} attached to links
 * are rendered as Siren {@code actions}.
 *
 * @author Spring Data REST
 * @since 5.2
 */
public class SirenJacksonModule extends SimpleModule {

	private static final @Serial long serialVersionUID = 8362038461492866043L;

	/**
	 * Creates a new {@link SirenJacksonModule}.
	 *
	 * @param collector must not be {@literal null}.
	 * @param relProvider must not be {@literal null}.
	 */
	public SirenJacksonModule(LinkCollector collector, LinkRelationProvider relProvider) {

		super("siren-module", new Version(1, 0, 0, null, "org.springframework.data.rest", "jackson-siren"));

		Assert.notNull(collector, "LinkCollector must not be null");
		Assert.notNull(relProvider, "LinkRelationProvider must not be null");

		addSerializer(new SirenPersistentEntityResourceSerializer(collector, relProvider));
		addSerializer(new SirenCollectionModelSerializer(relProvider));
		addSerializer(new SirenRepresentationModelSerializer(relProvider));
	}

	/**
	 * Serializer for {@link PersistentEntityResource}s. Collects association links via the {@link LinkCollector} (mirroring
	 * the HAL setup) and renders the resource as a top-level Siren entity.
	 */
	static class SirenPersistentEntityResourceSerializer extends StdSerializer<PersistentEntityResource> {

		@Serial private static final long serialVersionUID = 1L;

		private final transient LinkCollector collector;
		private final transient LinkRelationProvider relProvider;

		SirenPersistentEntityResourceSerializer(LinkCollector collector, LinkRelationProvider relProvider) {

			super(PersistentEntityResource.class);

			this.collector = collector;
			this.relProvider = relProvider;
		}

		@Override
		public void serialize(PersistentEntityResource resource, JsonGenerator gen, SerializationContext ctxt) {

			Class<?> domainType = resource.getPersistentEntity().getType();
			Links links = resource.isNested() //
					? collector.getLinksForNested(resource.getTarget(), resource.getLinks()) //
					: collector.getLinksFor(resource.getTarget(), resource.getLinks());

			LinkRelation classRel = relProvider.getItemResourceRelFor(domainType);

			SirenEntityWriter.writeEntity(gen, ctxt, relProvider, resource.getContent(), links, resource.getEmbeddeds(),
					classRel, null);
		}
	}

	/**
	 * Serializer for plain {@link RepresentationModel}s (including {@link EntityModel}s that are not
	 * {@link PersistentEntityResource}s, e.g. the API root resource).
	 */
	static class SirenRepresentationModelSerializer extends StdSerializer<RepresentationModel<?>> {

		@Serial private static final long serialVersionUID = 1L;

		private final transient LinkRelationProvider relProvider;

		@SuppressWarnings({ "unchecked", "rawtypes" })
		SirenRepresentationModelSerializer(LinkRelationProvider relProvider) {

			super((Class) RepresentationModel.class);

			this.relProvider = relProvider;
		}

		@Override
		public void serialize(RepresentationModel<?> model, JsonGenerator gen, SerializationContext ctxt) {

			Object content = model instanceof EntityModel<?> entityModel ? entityModel.getContent() : null;
			LinkRelation classRel = content != null ? relProvider.getItemResourceRelFor(content.getClass()) : null;

			SirenEntityWriter.writeEntity(gen, ctxt, relProvider, content, model.getLinks(),
					Collections.<EmbeddedWrapper> emptyList(), classRel, null);
		}
	}

	/**
	 * Serializer for {@link CollectionModel}s (and {@link PagedModel}s). Renders the collection as a Siren entity whose
	 * elements become sub-entities, folding pagination metadata into {@code properties}.
	 */
	static class SirenCollectionModelSerializer extends StdSerializer<CollectionModel<?>> {

		@Serial private static final long serialVersionUID = 1L;

		private final transient LinkRelationProvider relProvider;

		@SuppressWarnings({ "unchecked", "rawtypes" })
		SirenCollectionModelSerializer(LinkRelationProvider relProvider) {

			super((Class) CollectionModel.class);

			this.relProvider = relProvider;
		}

		@Override
		public void serialize(CollectionModel<?> collection, JsonGenerator gen, SerializationContext ctxt) {
			SirenEntityWriter.writeCollection(gen, ctxt, relProvider, collection);
		}
	}

	/**
	 * Stateless helper that writes the actual Siren JSON. Used by all Siren serializers so that top-level entities and
	 * collection sub-entities share identical rendering (sub-entities additionally carry a {@code rel}).
	 */
	static final class SirenEntityWriter {

		private SirenEntityWriter() {}

		static void writeEntity(JsonGenerator gen, SerializationContext ctxt, LinkRelationProvider relProvider,
				@Nullable Object content, Links links, Iterable<EmbeddedWrapper> embeddeds, @Nullable LinkRelation classRel,
				@Nullable LinkRelation rel) {

			gen.writeStartObject();

			writeClass(gen, classRel);

			if (rel != null) {
				writeRelArray(gen, rel);
			}

			if (content != null) {
				gen.writeName("properties");
				ctxt.writeValue(gen, content);
			}

			writeSubEntities(gen, ctxt, relProvider, embeddeds);
			writeActions(gen, links);
			writeLinks(gen, links);

			gen.writeEndObject();
		}

		static void writeCollection(JsonGenerator gen, SerializationContext ctxt, LinkRelationProvider relProvider,
				CollectionModel<?> collection) {

			Class<?> domainType = resolveDomainType(collection);
			LinkRelation itemRel = domainType != null ? relProvider.getItemResourceRelFor(domainType)
					: LinkRelation.of("item");

			gen.writeStartObject();

			if (domainType != null) {
				writeClass(gen, relProvider.getCollectionResourceRelFor(domainType));
			}

			if (collection instanceof PagedModel<?> paged && paged.getMetadata() != null) {

				PagedModel.PageMetadata metadata = paged.getMetadata();

				gen.writeName("properties");
				gen.writeStartObject();
				gen.writeName("page");
				gen.writeStartObject();
				gen.writeName("size");
				gen.writeNumber(metadata.getSize());
				gen.writeName("totalElements");
				gen.writeNumber(metadata.getTotalElements());
				gen.writeName("totalPages");
				gen.writeNumber(metadata.getTotalPages());
				gen.writeName("number");
				gen.writeNumber(metadata.getNumber());
				gen.writeEndObject();
				gen.writeEndObject();
			}

			gen.writeName("entities");
			gen.writeStartArray();
			for (Object element : collection.getContent()) {
				writeSubEntity(gen, ctxt, relProvider, element, itemRel);
			}
			gen.writeEndArray();

			writeActions(gen, collection.getLinks());
			writeLinks(gen, collection.getLinks());

			gen.writeEndObject();
		}

		private static void writeSubEntities(JsonGenerator gen, SerializationContext ctxt,
				LinkRelationProvider relProvider, Iterable<EmbeddedWrapper> embeddeds) {

			if (embeddeds == null || !embeddeds.iterator().hasNext()) {
				return;
			}

			gen.writeName("entities");
			gen.writeStartArray();

			for (EmbeddedWrapper wrapper : embeddeds) {

				LinkRelation rel = wrapper.getRel().orElse(LinkRelation.of("item"));
				Object value = wrapper.getValue();

				if (value instanceof Iterable<?> iterable) {
					for (Object element : iterable) {
						writeSubEntity(gen, ctxt, relProvider, element, rel);
					}
				} else if (value != null) {
					writeSubEntity(gen, ctxt, relProvider, value, rel);
				}
			}

			gen.writeEndArray();
		}

		private static void writeSubEntity(JsonGenerator gen, SerializationContext ctxt,
				LinkRelationProvider relProvider, Object value, LinkRelation rel) {

			if (value instanceof PersistentEntityResource per) {

				LinkRelation classRel = relProvider.getItemResourceRelFor(per.getPersistentEntity().getType());
				writeEntity(gen, ctxt, relProvider, per.getContent(), per.getLinks(), per.getEmbeddeds(), classRel, rel);

			} else if (value instanceof EntityModel<?> entityModel) {

				Object content = entityModel.getContent();
				LinkRelation classRel = content != null ? relProvider.getItemResourceRelFor(content.getClass()) : null;
				writeEntity(gen, ctxt, relProvider, content, entityModel.getLinks(),
						Collections.<EmbeddedWrapper> emptyList(), classRel, rel);

			} else if (value instanceof CollectionModel<?> nested) {

				for (Object element : nested.getContent()) {
					writeSubEntity(gen, ctxt, relProvider, element, rel);
				}

			} else {

				gen.writeStartObject();
				writeClass(gen, relProvider.getItemResourceRelFor(value.getClass()));
				writeRelArray(gen, rel);
				gen.writeName("properties");
				ctxt.writeValue(gen, value);
				gen.writeEndObject();
			}
		}

		private static void writeLinks(JsonGenerator gen, Links links) {

			if (links.isEmpty()) {
				return;
			}

			gen.writeName("links");
			gen.writeStartArray();

			for (Link link : links) {

				gen.writeStartObject();
				writeRelArray(gen, link.getRel());
				gen.writeName("href");
				gen.writeString(link.getHref());

				if (link.getTitle() != null) {
					gen.writeName("title");
					gen.writeString(link.getTitle());
				}

				gen.writeEndObject();
			}

			gen.writeEndArray();
		}

		private static void writeActions(JsonGenerator gen, Links links) {

			boolean hasAffordances = links.stream().anyMatch(it -> !it.getAffordances().isEmpty());

			if (!hasAffordances) {
				return;
			}

			gen.writeName("actions");
			gen.writeStartArray();

			for (Link link : links) {
				link.getAffordances().forEach(affordance -> {

					AffordanceModel model = affordance.getAffordanceModel(MediaTypes.HAL_FORMS_JSON);

					if (model == null) {
						return;
					}

					HttpMethod method = model.getHttpMethod();

					if (HttpMethod.GET.equals(method)) {
						return;
					}

					gen.writeStartObject();
					gen.writeName("name");
					gen.writeString(model.getName());
					gen.writeName("method");
					gen.writeString(method.name());
					gen.writeName("href");
					gen.writeString(link.getHref());

					AffordanceModel.InputPayloadMetadata input = model.getInput();

					if (input != null) {

						gen.writeName("type");
						gen.writeString("application/json");

						gen.writeName("fields");
						gen.writeStartArray();

						input.stream().forEach(property -> writeField(gen, property));

						gen.writeEndArray();
					}

					gen.writeEndObject();
				});
			}

			gen.writeEndArray();
		}

		private static void writeField(JsonGenerator gen, PropertyMetadata property) {

			gen.writeStartObject();
			gen.writeName("name");
			gen.writeString(property.getName());
			gen.writeName("type");
			gen.writeString(property.getInputType() != null ? property.getInputType() : "text");
			gen.writeEndObject();
		}

		private static void writeClass(JsonGenerator gen, @Nullable LinkRelation rel) {

			if (rel == null) {
				return;
			}

			gen.writeName("class");
			gen.writeStartArray();
			gen.writeString(rel.value());
			gen.writeEndArray();
		}

		private static void writeRelArray(JsonGenerator gen, LinkRelation rel) {

			gen.writeName("rel");
			gen.writeStartArray();
			gen.writeString(rel.value());
			gen.writeEndArray();
		}

		private static @Nullable Class<?> resolveDomainType(CollectionModel<?> collection) {

			for (Object element : collection.getContent()) {

				if (element instanceof PersistentEntityResource per) {
					return per.getPersistentEntity().getType();
				}

				if (element instanceof EntityModel<?> entityModel && entityModel.getContent() != null) {
					return entityModel.getContent().getClass();
				}

				if (element != null) {
					return element.getClass();
				}
			}

			return null;
		}
	}
}
