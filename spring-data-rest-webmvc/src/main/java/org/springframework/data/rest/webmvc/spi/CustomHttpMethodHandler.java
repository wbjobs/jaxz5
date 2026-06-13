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

import java.util.EnumSet;
import java.util.Set;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.http.ResponseEntity;

/**
 * SPI interface for handling custom (non-standard) HTTP methods on repository resources. Implementations are
 * automatically discovered as Spring beans and registered in the custom HTTP method dispatching pipeline.
 * <p>
 * Standard HTTP methods (GET, POST, PUT, PATCH, DELETE, HEAD, OPTIONS) are handled by the built-in
 * {@code RepositoryEntityController} and cannot be overridden via this mechanism.
 *
 * @author Spring Data REST Contributors
 * @since 4.4
 * @see CustomHttpMethodRequestContext
 * @see CustomHttpMethodHandlerRegistry
 */
public interface CustomHttpMethodHandler {

	/**
	 * Returns the HTTP method name this handler supports (e.g. "LOCK", "UNLOCK", "MOVE", "COPY"). The comparison is
	 * case-insensitive.
	 *
	 * @return the HTTP method name, must not be {@literal null} or empty.
	 */
	String getHttpMethod();

	/**
	 * Returns the set of {@link ResourceType}s this handler applies to. Defaults to both {@link ResourceType#COLLECTION}
	 * and {@link ResourceType#ITEM}.
	 *
	 * @return a non-empty set of supported resource types.
	 */
	default Set<ResourceType> getSupportedResourceTypes() {
		return EnumSet.allOf(ResourceType.class);
	}

	/**
	 * Returns whether this handler supports the given domain type. Defaults to {@literal true} for all types.
	 *
	 * @param domainType the domain type to check, will never be {@literal null}.
	 * @return {@literal true} if this handler should be invoked for the given domain type.
	 */
	default boolean supports(Class<?> domainType) {
		return true;
	}

	/**
	 * Handles the custom HTTP method request and returns a response.
	 *
	 * @param context the request context containing all relevant information, will never be {@literal null}.
	 * @return the response entity, must not be {@literal null}.
	 */
	ResponseEntity<?> handle(CustomHttpMethodRequestContext context);
}
