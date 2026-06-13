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

import java.io.Serializable;
import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.util.Lazy;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;

/**
 * Context handed to an {@link HttpMethodHandler} carrying everything needed to serve a request for a custom
 * {@link HttpMethod}. For item resources the {@link #getId() id} and a lazily resolved {@link #getDomainObject() domain
 * object} are available; the handler decides how to react to an absent domain object (no {@code 404} is forced).
 *
 * @author Oliver Gierke
 * @since 5.1
 */
public class HttpMethodHandlerContext {

	private final RootResourceInformation resourceInformation;
	private final ResourceType resourceType;
	private final HttpMethod method;
	private final @Nullable Serializable id;
	private final Lazy<Optional<Object>> domainObject;
	private final HttpServletRequest request;
	private final PersistentEntityResourceAssembler assembler;

	private HttpMethodHandlerContext(RootResourceInformation resourceInformation, ResourceType resourceType,
			HttpMethod method, @Nullable Serializable id, Supplier<Optional<Object>> domainObject,
			HttpServletRequest request, PersistentEntityResourceAssembler assembler) {

		Assert.notNull(resourceInformation, "RootResourceInformation must not be null");
		Assert.notNull(resourceType, "ResourceType must not be null");
		Assert.notNull(method, "HttpMethod must not be null");
		Assert.notNull(domainObject, "Domain object supplier must not be null");
		Assert.notNull(request, "HttpServletRequest must not be null");
		Assert.notNull(assembler, "PersistentEntityResourceAssembler must not be null");

		this.resourceInformation = resourceInformation;
		this.resourceType = resourceType;
		this.method = method;
		this.id = id;
		this.domainObject = Lazy.of(domainObject);
		this.request = request;
		this.assembler = assembler;
	}

	/**
	 * Creates a new {@link HttpMethodHandlerContext} for a collection resource ({@code /{repository}}).
	 *
	 * @param resourceInformation must not be {@literal null}.
	 * @param method must not be {@literal null}.
	 * @param request must not be {@literal null}.
	 * @param assembler must not be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public static HttpMethodHandlerContext forCollection(RootResourceInformation resourceInformation, HttpMethod method,
			HttpServletRequest request, PersistentEntityResourceAssembler assembler) {

		return new HttpMethodHandlerContext(resourceInformation, ResourceType.COLLECTION, method, null, Optional::empty,
				request, assembler);
	}

	/**
	 * Creates a new {@link HttpMethodHandlerContext} for an item resource ({@code /{repository}/{id}}). The domain object
	 * is resolved lazily through the given {@link Supplier} so that handlers that do not need it do not trigger a lookup.
	 *
	 * @param resourceInformation must not be {@literal null}.
	 * @param method must not be {@literal null}.
	 * @param id must not be {@literal null}.
	 * @param domainObject must not be {@literal null}.
	 * @param request must not be {@literal null}.
	 * @param assembler must not be {@literal null}.
	 * @return will never be {@literal null}.
	 */
	public static HttpMethodHandlerContext forItem(RootResourceInformation resourceInformation, HttpMethod method,
			Serializable id, Supplier<Optional<Object>> domainObject, HttpServletRequest request,
			PersistentEntityResourceAssembler assembler) {

		Assert.notNull(id, "Identifier must not be null");

		return new HttpMethodHandlerContext(resourceInformation, ResourceType.ITEM, method, id, domainObject, request,
				assembler);
	}

	/**
	 * Returns the {@link RootResourceInformation} for the resource the request targets.
	 *
	 * @return will never be {@literal null}.
	 */
	public RootResourceInformation getResourceInformation() {
		return resourceInformation;
	}

	/**
	 * Returns the {@link ResourceType} the request targets.
	 *
	 * @return will never be {@literal null}.
	 */
	public ResourceType getResourceType() {
		return resourceType;
	}

	/**
	 * Returns the {@link HttpMethod} of the request.
	 *
	 * @return will never be {@literal null}.
	 */
	public HttpMethod getMethod() {
		return method;
	}

	/**
	 * Returns the identifier of the item resource, if the request targets one.
	 *
	 * @return will never be {@literal null}, but may be empty for collection resources.
	 */
	public Optional<Serializable> getId() {
		return Optional.ofNullable(id);
	}

	/**
	 * Returns the domain object backing the item resource, resolved lazily. Empty for collection resources or if no
	 * object exists for the given identifier.
	 *
	 * @return will never be {@literal null}, but may be empty.
	 */
	public Optional<Object> getDomainObject() {
		return domainObject.get();
	}

	/**
	 * Returns the current {@link HttpServletRequest}.
	 *
	 * @return will never be {@literal null}.
	 */
	public HttpServletRequest getRequest() {
		return request;
	}

	/**
	 * Returns the {@link PersistentEntityResourceAssembler} to render domain objects into resources.
	 *
	 * @return will never be {@literal null}.
	 */
	public PersistentEntityResourceAssembler getAssembler() {
		return assembler;
	}
}
