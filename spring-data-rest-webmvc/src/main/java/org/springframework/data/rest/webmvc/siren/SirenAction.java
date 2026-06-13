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

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * Siren action — represents an available action on the entity, similar to an HTML form.
 * Can be mapped from HAL FORMS affordances/templates.
 *
 * @see <a href="https://github.com/kevinswiber/siren">Siren specification</a>
 */
@JsonPropertyOrder({ "name", "title", "method", "href", "type", "fields" })
@JsonInclude(Include.NON_NULL)
public class SirenAction {

	public String name;

	public String method;

	public String href;

	public @Nullable String title;

	public @Nullable String type;

	@JsonInclude(Include.NON_EMPTY)
	public @Nullable List<SirenField> fields;
}
