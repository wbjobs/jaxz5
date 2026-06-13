/*
 * Copyright 2024-present the original author or authors.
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
package org.springframework.data.rest.webmvc.spi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.util.Assert;

/**
 * Registry that collects all {@link CustomHttpMethodHandler} beans and provides lookup by HTTP method name, domain type
 * and resource type.
 *
 * @author Spring Data REST Contributors
 * @since 4.4
 */
public class CustomHttpMethodHandlerRegistry {

	private final List<CustomHttpMethodHandler> handlers;

	/**
	 * Creates a new {@link CustomHttpMethodHandlerRegistry} from the given list of handlers.
	 *
	 * @param handlers the handlers to register, must not be {@literal null}.
	 */
	public CustomHttpMethodHandlerRegistry(List<CustomHttpMethodHandler> handlers) {

		Assert.notNull(handlers, "Handlers must not be null");

		this.handlers = new ArrayList<>(handlers);
	}

	/**
	 * Finds a handler matching the given HTTP method name, domain type, and resource type.
	 *
	 * @param domainType the domain type of the targeted repository, must not be {@literal null}.
	 * @param httpMethod the HTTP method name (e.g. "LOCK"), must not be {@literal null}.
	 * @param resourceType the resource type (COLLECTION or ITEM), must not be {@literal null}.
	 * @return the matching handler, or {@link Optional#empty()} if none matches.
	 */
	public Optional<CustomHttpMethodHandler> getHandler(Class<?> domainType, String httpMethod,
			ResourceType resourceType) {

		Assert.notNull(domainType, "Domain type must not be null");
		Assert.notNull(httpMethod, "HTTP method must not be null");
		Assert.notNull(resourceType, "ResourceType must not be null");

		String normalizedMethod = httpMethod.toUpperCase(Locale.ROOT);

		return handlers.stream() //
				.filter(handler -> handler.getHttpMethod().toUpperCase(Locale.ROOT).equals(normalizedMethod)) //
				.filter(handler -> handler.getSupportedResourceTypes().contains(resourceType)) //
				.filter(handler -> handler.supports(domainType)) //
				.findFirst();
	}

	/**
	 * Returns all custom HTTP method names registered for the given domain type and resource type.
	 *
	 * @param domainType the domain type of the targeted repository, must not be {@literal null}.
	 * @param resourceType the resource type (COLLECTION or ITEM), must not be {@literal null}.
	 * @return a set of HTTP method names (upper-cased), never {@literal null}.
	 */
	public Set<String> getCustomMethodNames(Class<?> domainType, ResourceType resourceType) {

		Assert.notNull(domainType, "Domain type must not be null");
		Assert.notNull(resourceType, "ResourceType must not be null");

		return handlers.stream() //
				.filter(handler -> handler.getSupportedResourceTypes().contains(resourceType)) //
				.filter(handler -> handler.supports(domainType)) //
				.map(handler -> handler.getHttpMethod().toUpperCase(Locale.ROOT)) //
				.collect(Collectors.toSet());
	}

	/**
	 * Returns all registered custom method names across all domain types and resource types.
	 *
	 * @return a set of HTTP method names (upper-cased), never {@literal null}.
	 */
	public Set<String> getAllCustomMethodNames() {

		return handlers.stream() //
				.map(handler -> handler.getHttpMethod().toUpperCase(Locale.ROOT)) //
				.collect(Collectors.toSet());
	}

	/**
	 * Returns whether this registry is empty (no handlers registered).
	 *
	 * @return {@literal true} if no handlers are registered.
	 */
	public boolean isEmpty() {
		return handlers.isEmpty();
	}

	/**
	 * Returns an unmodifiable view of the registered handlers.
	 *
	 * @return the list of registered handlers, never {@literal null}.
	 */
	public List<CustomHttpMethodHandler> getHandlers() {
		return Collections.unmodifiableList(handlers);
	}
}
