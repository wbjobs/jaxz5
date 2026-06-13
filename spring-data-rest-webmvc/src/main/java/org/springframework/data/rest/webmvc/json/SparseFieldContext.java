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

import java.util.Set;

import org.jspecify.annotations.Nullable;

/**
 * Thread-local holder for the current sparse field set. Set by
 * {@link PersistentEntityJacksonModule.PersistentEntityResourceSerializer} before serializing a resource,
 * read by {@link SparseFieldFilterProvider} during property serialization,
 * cleared after serialization completes.
 * <p>
 * This is safe in Spring MVC's thread-per-request model. The field set
 * applies to the entire serialization tree (main resource + embedded resources).
 *
 * @author Spring Data REST Contributors
 * @since 5.1
 */
public final class SparseFieldContext {

	private static final ThreadLocal<@Nullable Set<String>> CURRENT_FIELDS = new ThreadLocal<>();

	private SparseFieldContext() {}

	/**
	 * Sets the current sparse field set for this thread. Pass {@literal null} to clear.
	 *
	 * @param fields the field names to include, or {@literal null} for no filtering.
	 */
	public static void setCurrentFields(@Nullable Set<String> fields) {

		if (fields == null) {
			CURRENT_FIELDS.remove();
		} else {
			CURRENT_FIELDS.set(fields);
		}
	}

	/**
	 * Returns the current sparse field set for this thread, or {@literal null} if no filtering is active.
	 *
	 * @return the current field set, or {@literal null}.
	 */
	public static @Nullable Set<String> getCurrentFields() {
		return CURRENT_FIELDS.get();
	}

	/**
	 * Clears the current sparse field set for this thread.
	 */
	public static void clear() {
		CURRENT_FIELDS.remove();
	}
}
