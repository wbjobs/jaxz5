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
package org.springframework.data.rest.webmvc;

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandler;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandlerRegistry;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodRequestContext;
import org.springframework.data.rest.webmvc.support.BackendId;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * A catch-all {@link RepositoryRestController} that dispatches requests to registered {@link CustomHttpMethodHandler}
 * instances for non-standard HTTP methods (e.g. LOCK, UNLOCK, MOVE, COPY).
 * <p>
 * Standard HTTP methods (GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS) are handled by {@link RepositoryEntityController}
 * which takes priority due to Spring MVC's specificity-based dispatch: handlers with explicit {@code method} constraints
 * always win over handlers without constraints.
 *
 * @author Spring Data REST Contributors
 * @since 4.4
 * @see CustomHttpMethodHandler
 * @see CustomHttpMethodHandlerRegistry
 */
@RepositoryRestController
class CustomHttpMethodDispatchingController {

	private static final String BASE_MAPPING = "/{repository}";

	private static final Set<String> STANDARD_METHODS = Stream
			.of(HttpMethod.GET, HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE, HttpMethod.HEAD,
					HttpMethod.OPTIONS)
			.map(HttpMethod::name)
			.collect(Collectors.toSet());

	private final CustomHttpMethodHandlerRegistry registry;

	/**
	 * Creates a new {@link CustomHttpMethodDispatchingController} with the given {@link CustomHttpMethodHandlerRegistry}.
	 *
	 * @param registry must not be {@literal null}.
	 */
	CustomHttpMethodDispatchingController(CustomHttpMethodHandlerRegistry registry) {

		Assert.notNull(registry, "CustomHttpMethodHandlerRegistry must not be null");

		this.registry = registry;
	}

	/**
	 * Handles custom HTTP methods on collection resources ({@code /{repository}}).
	 *
	 * @param resourceInformation the root resource information.
	 * @param request the HTTP servlet request.
	 * @return the response entity.
	 * @throws HttpRequestMethodNotSupportedException if no handler is registered for the HTTP method.
	 */
	@RequestMapping(value = BASE_MAPPING)
	ResponseEntity<?> handleCollectionResource(RootResourceInformation resourceInformation,
			HttpServletRequest request) throws HttpRequestMethodNotSupportedException {

		return dispatch(resourceInformation, request, ResourceType.COLLECTION, null);
	}

	/**
	 * Handles custom HTTP methods on item resources ({@code /{repository}/{id}}).
	 *
	 * @param resourceInformation the root resource information.
	 * @param id the resource identifier.
	 * @param request the HTTP servlet request.
	 * @return the response entity.
	 * @throws HttpRequestMethodNotSupportedException if no handler is registered for the HTTP method.
	 */
	@RequestMapping(value = BASE_MAPPING + "/{id}")
	ResponseEntity<?> handleItemResource(RootResourceInformation resourceInformation, @BackendId Serializable id,
			HttpServletRequest request) throws HttpRequestMethodNotSupportedException {

		return dispatch(resourceInformation, request, ResourceType.ITEM, id);
	}

	private ResponseEntity<?> dispatch(RootResourceInformation resourceInformation, HttpServletRequest request,
			ResourceType resourceType, Serializable id) throws HttpRequestMethodNotSupportedException {

		String httpMethod = request.getMethod();

		// Standard methods should never reach here due to Spring MVC specificity dispatch,
		// but guard against it just in case.
		if (STANDARD_METHODS.contains(httpMethod.toUpperCase(java.util.Locale.ROOT))) {
			throw new HttpRequestMethodNotSupportedException(httpMethod);
		}

		Class<?> domainType = resourceInformation.getDomainType();
		Optional<CustomHttpMethodHandler> handler = registry.getHandler(domainType, httpMethod, resourceType);

		if (handler.isPresent()) {
			CustomHttpMethodRequestContext context = new CustomHttpMethodRequestContext(request, resourceInformation,
					resourceType, id);
			return handler.get().handle(context);
		}

		// Build the set of allowed methods for the 405 response
		Set<String> allowedMethods = registry.getCustomMethodNames(domainType, resourceType);

		throw new HttpRequestMethodNotSupportedException(httpMethod, allowedMethods);
	}
}
