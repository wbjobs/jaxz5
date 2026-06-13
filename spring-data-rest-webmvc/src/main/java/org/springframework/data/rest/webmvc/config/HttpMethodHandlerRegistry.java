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
package org.springframework.data.rest.webmvc.config;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.HttpMethodHandler;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;

/**
 * Registry of {@link HttpMethodHandler}s used to serve requests for custom {@link HttpMethod}s. Handlers can be
 * contributed as Spring beans (auto-collected) or programmatically through
 * {@link RepositoryRestConfigurer#configureHttpMethodHandlers(HttpMethodHandlerRegistry)}.
 *
 * @author Oliver Gierke
 * @since 5.1
 */
public class HttpMethodHandlerRegistry {

	private final List<HttpMethodHandler> handlers = new CopyOnWriteArrayList<>();

	/**
	 * Registers the given {@link HttpMethodHandler}.
	 *
	 * @param handler must not be {@literal null}.
	 * @return the current instance.
	 */
	public HttpMethodHandlerRegistry register(HttpMethodHandler handler) {

		Assert.notNull(handler, "HttpMethodHandler must not be null");

		this.handlers.add(handler);

		return this;
	}

	/**
	 * Returns the {@link HttpMethodHandler} registered for the given {@link HttpMethod} and {@link ResourceType}, if any.
	 *
	 * @param method must not be {@literal null}.
	 * @param resourceType must not be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public Optional<HttpMethodHandler> getHandler(HttpMethod method, ResourceType resourceType) {

		Assert.notNull(method, "HttpMethod must not be null");
		Assert.notNull(resourceType, "ResourceType must not be null");

		return handlers.stream() //
				.filter(it -> it.getMethod().equals(method) && it.supports(resourceType)) //
				.findFirst();
	}

	/**
	 * Returns all registered {@link HttpMethodHandler}s.
	 *
	 * @return will never be {@literal null}.
	 */
	public List<HttpMethodHandler> getHandlers() {
		return Collections.unmodifiableList(handlers);
	}
}
