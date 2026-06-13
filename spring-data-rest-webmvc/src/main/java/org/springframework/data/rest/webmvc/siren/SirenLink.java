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
 * Siren link. Key difference from HAL: {@code rel} is always an array of strings.
 * <p>
 * HAL: {@code {"_links": {"self": {"href": "/x"}}}}
 * <br/>
 * Siren: {@code {"links": [{"rel": ["self"], "href": "/x"}]}}
 *
 * @see <a href="https://github.com/kevinswiber/siren">Siren specification</a>
 */
@JsonPropertyOrder({ "rel", "href", "type", "title" })
@JsonInclude(Include.NON_NULL)
public class SirenLink {

	/**
	 * Link relation type — always an array per Siren specification.
	 */
	public List<String> rel;

	public String href;

	public @Nullable String type;

	public @Nullable String title;
}
