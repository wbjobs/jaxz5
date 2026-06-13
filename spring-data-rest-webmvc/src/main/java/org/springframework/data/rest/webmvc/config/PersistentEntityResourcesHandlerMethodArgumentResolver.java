/*
 * Copyright 2025-present the original author or authors.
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.rest.webmvc.PersistentEntityResource;
import org.springframework.data.rest.webmvc.PersistentEntityResources;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.http.converter.AbstractJacksonHttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.util.Assert;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * {@link HandlerMethodArgumentResolver} to create a {@link PersistentEntityResources} instance from a request body
 * carrying a JSON array of entity representations. Each element is deserialized into the domain type using the same
 * Spring Data REST configured Jackson {@link ObjectMapper} that backs single-object creation, so the resulting entities
 * are read in exactly the same way as for a regular {@code POST}.
 *
 * @author Spring Data REST
 * @since 5.1
 * @see PersistentEntityResourceHandlerMethodArgumentResolver
 */
public class PersistentEntityResourcesHandlerMethodArgumentResolver implements HandlerMethodArgumentResolver {

	private static final String ERROR_MESSAGE = "Could not read an object of type %s from the request";
	private static final String NOT_AN_ARRAY = "Batch creation expects a JSON array of entity representations";
	private static final String NO_CONVERTER_FOUND = "No suitable Jackson HttpMessageConverter found to read the request body";

	private final List<HttpMessageConverter<?>> messageConverters;
	private final RootResourceInformationHandlerMethodArgumentResolver resourceInformationResolver;

	public PersistentEntityResourcesHandlerMethodArgumentResolver(List<HttpMessageConverter<?>> messageConverters,
			RootResourceInformationHandlerMethodArgumentResolver resourceInformationResolver) {

		Assert.notNull(messageConverters, "HttpMessageConverters must not be null");
		Assert.notNull(resourceInformationResolver, "RootResourceInformation resolver must not be null");

		this.messageConverters = messageConverters;
		this.resourceInformationResolver = resourceInformationResolver;
	}

	@Override
	public boolean supportsParameter(MethodParameter parameter) {
		return PersistentEntityResources.class.isAssignableFrom(parameter.getParameterType());
	}

	@Override
	public @Nullable Object resolveArgument(MethodParameter parameter, @Nullable ModelAndViewContainer mavContainer,
			NativeWebRequest webRequest, @Nullable WebDataBinderFactory binderFactory) throws Exception {

		RootResourceInformation resourceInformation = resourceInformationResolver.resolveArgument(parameter, mavContainer,
				webRequest, binderFactory);

		if (resourceInformation == null) {
			throw new IllegalStateException(
					"Could not resolve RootResourceInformation for parameter '%s'".formatted(parameter.getParameterName()));
		}

		HttpServletRequest nativeRequest = webRequest.getNativeRequest(HttpServletRequest.class);

		if (nativeRequest == null) {
			throw new IllegalStateException("No HttpServletRequest found in the current request context");
		}

		ServletServerHttpRequest request = new ServletServerHttpRequest(nativeRequest);
		Class<?> domainType = resourceInformation.getDomainType();
		PersistentEntity<?, ?> entity = resourceInformation.getPersistentEntity();
		ObjectMapper mapper = getMapper(request);

		JsonNode root;

		try {
			root = mapper.readTree(request.getBody());
		} catch (Exception o_O) {
			throw new HttpMessageNotReadableException(String.format(ERROR_MESSAGE, domainType), o_O, request);
		}

		if (root == null || !root.isArray()) {
			throw new HttpMessageNotReadableException(NOT_AN_ARRAY, request);
		}

		List<PersistentEntityResource> resources = new ArrayList<>(root.size());

		for (JsonNode element : root) {

			Object bean;

			try {
				bean = mapper.treeToValue(element, domainType);
			} catch (Exception o_O) {
				throw new HttpMessageNotReadableException(String.format(ERROR_MESSAGE, domainType), o_O, request);
			}

			if (bean == null) {
				throw new HttpMessageNotReadableException(String.format(ERROR_MESSAGE, domainType), request);
			}

			resources.add(PersistentEntityResource.build(bean, entity).forCreation());
		}

		return new PersistentEntityResources(resources);
	}

	private ObjectMapper getMapper(ServletServerHttpRequest request) {

		for (HttpMessageConverter<?> converter : messageConverters) {
			if (converter instanceof AbstractJacksonHttpMessageConverter jacksonConverter) {
				return jacksonConverter.getMapper();
			}
		}

		throw new HttpMessageNotReadableException(NO_CONVERTER_FOUND, request);
	}
}
