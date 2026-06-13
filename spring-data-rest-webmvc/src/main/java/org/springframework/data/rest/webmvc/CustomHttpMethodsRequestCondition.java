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
package org.springframework.data.rest.webmvc;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.core.mapping.CustomHttpMethods;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.condition.AbstractRequestCondition;

/**
 * {@link org.springframework.web.servlet.mvc.condition.RequestCondition} that matches a request if and only if its HTTP
 * method is a verb registered as a custom method in {@link CustomHttpMethods} and not one of the standard verbs handled
 * by the dedicated handler methods. The {@link CustomHttpMethods} are read live on every match so that registrations
 * performed during context startup are reflected.
 *
 * @author Oliver Gierke
 * @since 5.1
 */
class CustomHttpMethodsRequestCondition extends AbstractRequestCondition<CustomHttpMethodsRequestCondition> {

	private static final Set<String> STANDARD_METHODS = Arrays.stream(RequestMethod.values()) //
			.map(Enum::name) //
			.collect(Collectors.toUnmodifiableSet());

	private final CustomHttpMethods customHttpMethods;

	/**
	 * Creates a new {@link CustomHttpMethodsRequestCondition} for the given {@link CustomHttpMethods}.
	 *
	 * @param customHttpMethods must not be {@literal null}.
	 */
	CustomHttpMethodsRequestCondition(CustomHttpMethods customHttpMethods) {

		Assert.notNull(customHttpMethods, "CustomHttpMethods must not be null");

		this.customHttpMethods = customHttpMethods;
	}

	@Override
	public CustomHttpMethodsRequestCondition combine(CustomHttpMethodsRequestCondition other) {
		return this;
	}

	@Override
	public @Nullable CustomHttpMethodsRequestCondition getMatchingCondition(HttpServletRequest request) {

		String method = request.getMethod();

		if (method == null) {
			return null;
		}

		String name = method.trim().toUpperCase(Locale.ROOT);

		if (STANDARD_METHODS.contains(name)) {
			return null;
		}

		return customHttpMethods.contains(HttpMethod.valueOf(name)) ? this : null;
	}

	@Override
	public int compareTo(CustomHttpMethodsRequestCondition other, HttpServletRequest request) {
		return 0;
	}

	@Override
	protected Collection<?> getContent() {
		return Collections.singletonList("customHttpMethods");
	}

	@Override
	protected String getToStringInfix() {
		return " || ";
	}
}
