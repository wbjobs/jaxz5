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

import jakarta.servlet.http.HttpServletRequest;

import java.io.Serializable;

import org.jspecify.annotations.Nullable;

import org.springframework.data.repository.support.RepositoryInvoker;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.util.Assert;

/**
 * Context object passed to {@link CustomHttpMethodHandler#handle(CustomHttpMethodRequestContext)} containing all
 * information about the current custom HTTP method request.
 *
 * @author Spring Data REST Contributors
 * @since 4.4
 */
public class CustomHttpMethodRequestContext {

	private final HttpServletRequest request;
	private final RootResourceInformation resourceInformation;
	private final ResourceType resourceType;
	private final @Nullable Serializable id;

	/**
	 * Creates a new {@link CustomHttpMethodRequestContext}.
	 *
	 * @param request the HTTP servlet request, must not be {@literal null}.
	 * @param resourceInformation the root resource information, must not be {@literal null}.
	 * @param resourceType the resource type (COLLECTION or ITEM), must not be {@literal null}.
	 * @param id the resource identifier, may be {@literal null} for collection resources.
	 */
	public CustomHttpMethodRequestContext(HttpServletRequest request, RootResourceInformation resourceInformation,
			ResourceType resourceType, @Nullable Serializable id) {

		Assert.notNull(request, "HttpServletRequest must not be null");
		Assert.notNull(resourceInformation, "RootResourceInformation must not be null");
		Assert.notNull(resourceType, "ResourceType must not be null");

		this.request = request;
		this.resourceInformation = resourceInformation;
		this.resourceType = resourceType;
		this.id = id;
	}

	/**
	 * Returns the original HTTP servlet request.
	 *
	 * @return the request, never {@literal null}.
	 */
	public HttpServletRequest getRequest() {
		return request;
	}

	/**
	 * Returns the root resource information for the targeted repository.
	 *
	 * @return the resource information, never {@literal null}.
	 */
	public RootResourceInformation getResourceInformation() {
		return resourceInformation;
	}

	/**
	 * Returns the domain type backing the targeted repository.
	 *
	 * @return the domain type, never {@literal null}.
	 */
	public Class<?> getDomainType() {
		return resourceInformation.getDomainType();
	}

	/**
	 * Returns the repository invoker for the targeted repository.
	 *
	 * @return the invoker, never {@literal null}.
	 */
	public RepositoryInvoker getInvoker() {
		return resourceInformation.getRequiredInvoker();
	}

	/**
	 * Returns the resource type (COLLECTION or ITEM).
	 *
	 * @return the resource type, never {@literal null}.
	 */
	public ResourceType getResourceType() {
		return resourceType;
	}

	/**
	 * Returns the resource identifier, or {@literal null} for collection resources.
	 *
	 * @return the identifier, may be {@literal null}.
	 */
	public @Nullable Serializable getId() {
		return id;
	}

	/**
	 * Returns the resource identifier, throwing an exception if it is {@literal null}.
	 *
	 * @return the identifier, never {@literal null}.
	 * @throws IllegalStateException if the identifier is {@literal null}.
	 */
	public Serializable getRequiredId() {

		Assert.state(id != null, "Resource identifier is not available");

		return id;
	}
}
