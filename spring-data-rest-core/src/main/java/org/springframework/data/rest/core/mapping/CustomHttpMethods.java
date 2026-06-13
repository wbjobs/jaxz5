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
package org.springframework.data.rest.core.mapping;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;

/**
 * A registry of custom {@link HttpMethod}s declared for individual {@link ResourceType}s. Allows applications to expose
 * verbs beyond the ones built into Spring Data REST (e.g. {@code LOCK}/{@code UNLOCK} or {@code MOVE}/{@code COPY}) so
 * that they appear in {@link SupportedHttpMethods} and the {@code OPTIONS} {@code Allow} header.
 *
 * @author Oliver Gierke
 * @since 5.1
 */
public class CustomHttpMethods {

	private final List<CustomHttpMethod> methods = new CopyOnWriteArrayList<>();

	/**
	 * Registers the given {@link HttpMethod} for the given {@link ResourceType}s. If no {@link ResourceType} is given the
	 * method is registered for all of them.
	 *
	 * @param method must not be {@literal null}.
	 * @param resourceTypes must not be {@literal null}.
	 * @return the current instance.
	 */
	public CustomHttpMethods register(HttpMethod method, ResourceType... resourceTypes) {

		Assert.notNull(method, "HttpMethod must not be null");
		Assert.notNull(resourceTypes, "ResourceTypes must not be null");

		Set<ResourceType> types = resourceTypes.length == 0 //
				? EnumSet.allOf(ResourceType.class) //
				: EnumSet.copyOf(Arrays.asList(resourceTypes));

		this.methods.add(new CustomHttpMethod(method, types));

		return this;
	}

	/**
	 * Returns the {@link HttpMethods} registered for the given {@link ResourceType}.
	 *
	 * @param type must not be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public HttpMethods getMethodsFor(ResourceType type) {

		Assert.notNull(type, "ResourceType must not be null");

		return HttpMethods.of(methods.stream() //
				.filter(it -> it.supports(type)) //
				.map(CustomHttpMethod::method) //
				.collect(Collectors.toSet()));
	}

	/**
	 * Returns whether the given {@link HttpMethod} is registered for any {@link ResourceType}.
	 *
	 * @param method must not be {@literal null}.
	 * @return
	 */
	public boolean contains(HttpMethod method) {

		Assert.notNull(method, "HttpMethod must not be null");

		return methods.stream().anyMatch(it -> it.method().equals(method));
	}

	/**
	 * Returns whether any custom {@link HttpMethod} has been registered at all.
	 *
	 * @return
	 */
	public boolean isEmpty() {
		return methods.isEmpty();
	}

	/**
	 * A single custom {@link HttpMethod} registration alongside the {@link ResourceType}s it applies to.
	 *
	 * @author Oliver Gierke
	 */
	record CustomHttpMethod(HttpMethod method, Set<ResourceType> resourceTypes) {

		boolean supports(ResourceType type) {
			return resourceTypes.contains(type);
		}
	}
}
