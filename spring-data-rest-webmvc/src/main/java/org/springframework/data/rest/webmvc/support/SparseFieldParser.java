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
package org.springframework.data.rest.webmvc.support;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import org.springframework.util.StringUtils;

/**
 * Utility to parse a sparse fields query parameter value into a set of field names.
 * <p>
 * The expected format is a comma-separated list of field names, e.g. {@code "name,age,email"}.
 * Whitespace around names is trimmed. Empty entries are ignored. Field names are kept as-is
 * (case-sensitive) to match Java bean property names.
 *
 * @author Spring Data REST Contributors
 * @since 5.1
 */
public final class SparseFieldParser {

	private SparseFieldParser() {}

	/**
	 * Parses a comma-separated fields parameter value into an immutable set of field names.
	 *
	 * @param parameter the raw query parameter value, e.g. {@literal "name,age,email"}.
	 * @return an unmodifiable {@link Set} of trimmed field names, or {@literal null} if the parameter
	 *         is null or blank (meaning no sparse field filtering).
	 */
	public static @Nullable Set<String> parse(@Nullable String parameter) {

		if (!StringUtils.hasText(parameter)) {
			return null;
		}

		Set<String> fields = Arrays.stream(parameter.split(",")) //
				.map(String::trim) //
				.filter(StringUtils::hasText) //
				.collect(Collectors.toUnmodifiableSet());

		return fields.isEmpty() ? null : fields;
	}
}
