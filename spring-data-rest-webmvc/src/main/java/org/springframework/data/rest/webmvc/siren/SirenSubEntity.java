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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * Siren sub-entity — an embedded resource within a parent Siren entity.
 *
 * @see <a href="https://github.com/kevinswiber/siren">Siren specification</a>
 */
@JsonPropertyOrder({ "class", "properties", "entities", "links", "type", "title" })
@JsonInclude(Include.NON_NULL)
public class SirenSubEntity {

	@JsonProperty("class")
	public List<String> classes = new ArrayList<>();

	@JsonInclude(Include.NON_EMPTY)
	public @Nullable Map<String, Object> properties;

	@JsonInclude(Include.NON_EMPTY)
	public @Nullable List<SirenSubEntity> entities;

	public List<SirenLink> links = new ArrayList<>();

	/**
	 * Media type of the sub-entity (e.g., "application/vnd.siren+json").
	 */
	public @Nullable String type;

	public @Nullable String title;
}
