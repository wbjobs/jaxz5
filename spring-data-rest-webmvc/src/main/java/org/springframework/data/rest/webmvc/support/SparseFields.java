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
package org.springframework.data.rest.webmvc.support;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * The set of top-level fields a client requested via the sparse-fieldset request parameter (e.g.
 * {@code ?fields=name,age,email}). An instance is either {@link #isUnrestricted() unrestricted} (no parameter given, so
 * all fields are rendered) or restricted to an explicit set of property names. Unknown names are simply never matched,
 * so a request containing typos degrades gracefully rather than failing.
 *
 * @author Spring Data REST
 */
public final class SparseFields {

	private static final SparseFields UNRESTRICTED = new SparseFields(true, Collections.emptySet());

	private final boolean unrestricted;
	private final Set<String> fields;

	private SparseFields(boolean unrestricted, Set<String> fields) {

		this.unrestricted = unrestricted;
		this.fields = fields;
	}

	/**
	 * Returns the instance representing "no restriction", i.e. every field is to be rendered.
	 *
	 * @return will never be {@literal null}.
	 */
	public static SparseFields unrestricted() {
		return UNRESTRICTED;
	}

	/**
	 * Creates a {@link SparseFields} restricted to the given property names. An empty collection yields an
	 * {@link #unrestricted()} instance to avoid rendering an empty representation for degenerate input.
	 *
	 * @param fieldNames must not be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public static SparseFields of(Collection<String> fieldNames) {

		Assert.notNull(fieldNames, "Field names must not be null");

		Set<String> names = new LinkedHashSet<>();

		for (String name : fieldNames) {
			if (StringUtils.hasText(name)) {
				names.add(name.trim());
			}
		}

		return names.isEmpty() ? unrestricted() : new SparseFields(false, Collections.unmodifiableSet(names));
	}

	/**
	 * Parses the raw value of a sparse-fieldset request parameter into a {@link SparseFields}. A {@literal null} or blank
	 * value, or one that contains no usable names, results in an {@link #unrestricted()} instance.
	 *
	 * @param parameter the raw request parameter value, can be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public static SparseFields parse(@Nullable String parameter) {

		if (!StringUtils.hasText(parameter)) {
			return unrestricted();
		}

		return of(java.util.Arrays.asList(parameter.split(",")));
	}

	/**
	 * Returns whether no restriction is in place and therefore all fields are to be rendered.
	 *
	 * @return
	 */
	public boolean isUnrestricted() {
		return unrestricted;
	}

	/**
	 * Returns whether the property with the given name is to be rendered. Always returns {@literal true} for an
	 * {@link #isUnrestricted() unrestricted} instance.
	 *
	 * @param propertyName must not be {@literal null}.
	 * @return
	 */
	public boolean includes(String propertyName) {

		Assert.notNull(propertyName, "Property name must not be null");

		return unrestricted || fields.contains(propertyName);
	}

	@Override
	public boolean equals(@Nullable Object obj) {

		if (this == obj) {
			return true;
		}

		if (!(obj instanceof SparseFields that)) {
			return false;
		}

		return this.unrestricted == that.unrestricted && this.fields.equals(that.fields);
	}

	@Override
	public int hashCode() {
		return Objects.hash(unrestricted, fields);
	}

	@Override
	public String toString() {
		return unrestricted ? "SparseFields(unrestricted)" : "SparseFields" + fields;
	}
}
