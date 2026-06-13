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
package org.springframework.data.rest.webmvc.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandlerRegistry;
import org.springframework.util.Assert;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

/**
 * A {@link HandlerInterceptor} that augments the {@code Allow} header of OPTIONS responses with custom HTTP method names
 * registered via {@link org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandler} beans.
 * <p>
 * The built-in OPTIONS handlers in {@code RepositoryEntityController} produce the standard Allow header (GET, HEAD, POST,
 * PUT, PATCH, DELETE, OPTIONS). This interceptor appends any custom methods that are registered for the targeted domain
 * type and resource type.
 *
 * @author Spring Data REST Contributors
 * @since 4.4
 */
public class CustomHttpMethodOptionsHandlerInterceptor implements HandlerInterceptor {

	private final CustomHttpMethodHandlerRegistry registry;

	/**
	 * Creates a new {@link CustomHttpMethodOptionsHandlerInterceptor} with the given registry.
	 *
	 * @param registry must not be {@literal null}.
	 */
	public CustomHttpMethodOptionsHandlerInterceptor(CustomHttpMethodHandlerRegistry registry) {

		Assert.notNull(registry, "CustomHttpMethodHandlerRegistry must not be null");

		this.registry = registry;
	}

	@Override
	public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
			@Nullable ModelAndView modelAndView) throws Exception {

		if (!"OPTIONS".equalsIgnoreCase(request.getMethod())) {
			return;
		}

		RootResourceInformation resourceInformation = (RootResourceInformation) request
				.getAttribute(RootResourceInformation.class.getName());

		if (resourceInformation == null) {
			return;
		}

		ResourceType resourceType = resolveResourceType(request);

		if (resourceType == null) {
			return;
		}

		Class<?> domainType = resourceInformation.getDomainType();

		for (String method : registry.getCustomMethodNames(domainType, resourceType)) {
			response.addHeader("Allow", method);
		}
	}

	/**
	 * Resolves the {@link ResourceType} from the request. Item resources have a path variable for the resource
	 * identifier, while collection resources do not.
	 */
	private @Nullable ResourceType resolveResourceType(HttpServletRequest request) {

		String path = request.getRequestURI();
		String basePath = (String) request.getAttribute("org.springframework.web.servlet.HandlerMapping.bestMatchingPattern");

		if (basePath != null && basePath.contains("/{id}")) {
			return ResourceType.ITEM;
		}

		if (basePath != null) {
			return ResourceType.COLLECTION;
		}

		return null;
	}
}
