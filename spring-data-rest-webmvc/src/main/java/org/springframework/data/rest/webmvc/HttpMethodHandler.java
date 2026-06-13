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

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

/**
 * SPI to handle a custom {@link HttpMethod} (e.g. {@code LOCK}/{@code UNLOCK} or {@code MOVE}/{@code COPY}) on a
 * repository resource. Handlers can be registered as Spring beans or programmatically via
 * {@link org.springframework.data.rest.webmvc.config.HttpMethodHandlerRegistry}. Registering a handler automatically
 * declares the method in {@link org.springframework.data.rest.core.mapping.SupportedHttpMethods}, so it appears in the
 * {@code OPTIONS} {@code Allow} header and passes the method support check.
 *
 * @author Oliver Gierke
 * @since 5.1
 */
public interface HttpMethodHandler {

	/**
	 * Returns the {@link HttpMethod} handled by this handler.
	 *
	 * @return must not be {@literal null}.
	 */
	HttpMethod getMethod();

	/**
	 * Returns whether the handler supports the given {@link ResourceType}, i.e. whether it can handle requests against a
	 * collection ({@code /{repository}}) or item ({@code /{repository}/{id}}) resource.
	 *
	 * @param resourceType will never be {@literal null}.
	 * @return
	 */
	boolean supports(ResourceType resourceType);

	/**
	 * Handles the request described by the given {@link HttpMethodHandlerContext} and returns the
	 * {@link ResponseEntity} to be rendered.
	 *
	 * @param context will never be {@literal null}.
	 * @return must not be {@literal null}.
	 * @throws Exception in case the request cannot be handled.
	 */
	ResponseEntity<?> handle(HttpMethodHandlerContext context) throws Exception;
}
