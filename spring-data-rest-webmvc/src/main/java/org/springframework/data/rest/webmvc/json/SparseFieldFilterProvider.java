/*
 * Copyright 2026-present the original author or authors.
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

import java.util.HashSet;
import java.util.Set;

import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.FilterProvider;
import tools.jackson.databind.ser.PropertyFilter;
import tools.jackson.databind.ser.std.SimpleBeanPropertyFilter;

/**
 * A Jackson {@link FilterProvider} that dynamically filters bean properties based on
 * a request-scoped set of field names stored in {@link SparseFieldContext}.
 * <p>
 * When no field set is active (i.e., no {@code ?fields} parameter), all properties
 * pass through with zero filtering overhead. When a field set is active, only
 * properties whose names are in the set (plus HAL structural fields) are serialized.
 *
 * @author Spring Data REST Contributors
 * @since 5.1
 */
public class SparseFieldFilterProvider extends FilterProvider {

	public static final String FILTER_ID = "sparseFieldFilter";

	/**
	 * HAL structural fields that must always be included in the output, regardless of
	 * the sparse field specification. These are framework-level fields, not domain fields.
	 * Includes both the JSON output names (e.g., {@code _links}) and the Java property names
	 * (e.g., {@code links}) to ensure they are never filtered out by the bean property filter.
	 */
	private static final Set<String> ALWAYS_INCLUDE = Set.of( //
			"_links", // HAL links (JSON output name)
			"_embedded", // HAL embedded resources (JSON output name)
			"links", // RepresentationModel.getLinks() property name
			"embedded", // Embedded wrappers property name
			"page", // Pagination metadata
			"content" // Collection content
	);

	@Override
	public PropertyFilter findPropertyFilter(SerializationContext ctxt, Object filterId, Object valueToFilter) {

		if (!FILTER_ID.equals(filterId)) {
			return SimpleBeanPropertyFilter.serializeAll();
		}

		Set<String> fields = SparseFieldContext.getCurrentFields();

		if (fields == null) {
			return SimpleBeanPropertyFilter.serializeAll();
		}

		Set<String> effectiveFields = new HashSet<>(fields);
		effectiveFields.addAll(ALWAYS_INCLUDE);

		return SimpleBeanPropertyFilter.filterOutAllExcept(effectiveFields);
	}
}
