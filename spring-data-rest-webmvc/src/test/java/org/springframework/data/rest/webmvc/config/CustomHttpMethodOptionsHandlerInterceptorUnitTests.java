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

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.repository.support.RepositoryInvoker;
import org.springframework.data.rest.core.mapping.ResourceMetadata;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandler;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandlerRegistry;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodRequestContext;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests for {@link CustomHttpMethodOptionsHandlerInterceptor}.
 *
 * @author Spring Data REST Contributors
 */
@ExtendWith(MockitoExtension.class)
class CustomHttpMethodOptionsHandlerInterceptorUnitTests {

	@Mock ResourceMetadata resourceMetadata;
	@Mock PersistentEntity<?, ?> persistentEntity;
	@Mock RepositoryInvoker invoker;

	@Test
	void augmentsAllowHeaderForOptionsRequests() throws Exception {

		var lockHandler = stubHandler("LOCK");
		var unlockHandler = stubHandler("UNLOCK");
		var registry = new CustomHttpMethodHandlerRegistry(List.of(lockHandler, unlockHandler));
		var interceptor = new CustomHttpMethodOptionsHandlerInterceptor(registry);

		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/people/42");
		request.setAttribute(RootResourceInformation.class.getName(), createResourceInfo());

		MockHttpServletResponse response = new MockHttpServletResponse();
		response.addHeader("Allow", "GET");
		response.addHeader("Allow", "PUT");

		interceptor.postHandle(request, response, new Object(), null);

		List<String> allowHeaders = response.getHeaders("Allow");
		assertThat(allowHeaders).contains("LOCK", "UNLOCK");
	}

	@Test
	void doesNothingForNonOptionsRequests() throws Exception {

		var handler = stubHandler("LOCK");
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var interceptor = new CustomHttpMethodOptionsHandlerInterceptor(registry);

		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/people/42");
		MockHttpServletResponse response = new MockHttpServletResponse();

		interceptor.postHandle(request, response, new Object(), null);

		assertThat(response.getHeaders("Allow")).isEmpty();
	}

	@Test
	void doesNothingWhenNoRootResourceInformationAttribute() throws Exception {

		var handler = stubHandler("LOCK");
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var interceptor = new CustomHttpMethodOptionsHandlerInterceptor(registry);

		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/people/42");
		// Do NOT set the RootResourceInformation attribute
		MockHttpServletResponse response = new MockHttpServletResponse();

		interceptor.postHandle(request, response, new Object(), null);

		assertThat(response.getHeaders("Allow")).isEmpty();
	}

	@Test
	void doesNothingWhenRegistryIsEmpty() throws Exception {

		var registry = new CustomHttpMethodHandlerRegistry(Collections.emptyList());
		var interceptor = new CustomHttpMethodOptionsHandlerInterceptor(registry);

		MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/people/42");
		request.setAttribute(RootResourceInformation.class.getName(), createResourceInfo());
		MockHttpServletResponse response = new MockHttpServletResponse();

		interceptor.postHandle(request, response, new Object(), null);

		assertThat(response.getHeaders("Allow")).isEmpty();
	}

	private RootResourceInformation createResourceInfo() {
		when(resourceMetadata.getDomainType()).thenReturn((Class) String.class);
		when(resourceMetadata.isExported()).thenReturn(true);
		return new RootResourceInformation(resourceMetadata, persistentEntity, invoker);
	}

	private static CustomHttpMethodHandler stubHandler(String method) {
		return new CustomHttpMethodHandler() {
			@Override
			public String getHttpMethod() {
				return method;
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				return ResponseEntity.ok().build();
			}
		};
	}
}
