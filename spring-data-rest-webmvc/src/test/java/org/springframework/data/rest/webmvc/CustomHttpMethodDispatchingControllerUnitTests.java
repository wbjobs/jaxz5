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
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandler;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodHandlerRegistry;
import org.springframework.data.rest.webmvc.spi.CustomHttpMethodRequestContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;

/**
 * Unit tests for {@link CustomHttpMethodDispatchingController}.
 *
 * @author Spring Data REST Contributors
 */
@ExtendWith(MockitoExtension.class)
class CustomHttpMethodDispatchingControllerUnitTests {

	@Mock ResourceMetadata resourceMetadata;
	@Mock PersistentEntity<?, ?> persistentEntity;
	@Mock RepositoryInvoker invoker;

	@Test
	void dispatchesToRegisteredHandler() throws Exception {

		var handler = lockHandler();
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/42");

		ResponseEntity<?> response = controller.handleItemResource(resourceInfo, "42", request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
	}

	@Test
	void throwsMethodNotSupportedForUnknownMethod() {

		var registry = new CustomHttpMethodHandlerRegistry(Collections.emptyList());
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/42");

		assertThatThrownBy(() -> controller.handleItemResource(resourceInfo, "42", request)) //
				.isInstanceOf(HttpRequestMethodNotSupportedException.class);
	}

	@Test
	void rejectsStandardMethods() {

		var registry = new CustomHttpMethodHandlerRegistry(Collections.emptyList());
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");

		for (String method : new String[] { "GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS" }) {
			MockHttpServletRequest request = new MockHttpServletRequest(method, "/people");

			assertThatThrownBy(() -> controller.handleCollectionResource(resourceInfo, request)) //
					.isInstanceOf(HttpRequestMethodNotSupportedException.class);
		}
	}

	@Test
	void dispatchesToCollectionResourceHandler() throws Exception {

		var handler = collectionOnlyHandler();
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("BATCH", "/people");

		ResponseEntity<?> response = controller.handleCollectionResource(resourceInfo, request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
	}

	@Test
	void itemResourceHandlerReturns405WhenOnlyCollectionHandlerRegistered() {

		var handler = collectionOnlyHandler();
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("BATCH", "/people/42");

		assertThatThrownBy(() -> controller.handleItemResource(resourceInfo, "42", request)) //
				.isInstanceOf(HttpRequestMethodNotSupportedException.class);
	}

	@Test
	void handlerReceivesCorrectContext() throws Exception {

		var captor = new java.util.concurrent.atomic.AtomicReference<CustomHttpMethodRequestContext>();

		CustomHttpMethodHandler handler = new CustomHttpMethodHandler() {
			@Override
			public String getHttpMethod() {
				return "LOCK";
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				captor.set(context);
				return ResponseEntity.ok().build();
			}
		};

		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/42");

		controller.handleItemResource(resourceInfo, "42", request);

		CustomHttpMethodRequestContext captured = captor.get();
		assertThat(captured).isNotNull();
		assertThat(captured.getRequest()).isSameAs(request);
		assertThat(captured.getResourceType()).isEqualTo(ResourceType.ITEM);
		assertThat(captured.getId()).isEqualTo("42");
		assertThat(captured.getRequiredId()).isEqualTo("42");
		assertThat(captured.getResourceInformation()).isSameAs(resourceInfo);
	}

	@Test
	void collectionResourceContextHasNullId() throws Exception {

		var captor = new java.util.concurrent.atomic.AtomicReference<CustomHttpMethodRequestContext>();

		CustomHttpMethodHandler handler = new CustomHttpMethodHandler() {
			@Override
			public String getHttpMethod() {
				return "MOVE";
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				captor.set(context);
				return ResponseEntity.ok().build();
			}
		};

		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));
		var controller = new CustomHttpMethodDispatchingController(registry);

		RootResourceInformation resourceInfo = createResourceInfo("com.example.Person");
		MockHttpServletRequest request = new MockHttpServletRequest("MOVE", "/people");

		controller.handleCollectionResource(resourceInfo, request);

		CustomHttpMethodRequestContext captured = captor.get();
		assertThat(captured).isNotNull();
		assertThat(captured.getResourceType()).isEqualTo(ResourceType.COLLECTION);
		assertThat(captured.getId()).isNull();
	}

	private RootResourceInformation createResourceInfo(String domainTypeName) {

		when(resourceMetadata.getDomainType()).thenReturn((Class) loadClass(domainTypeName));
		when(resourceMetadata.isExported()).thenReturn(true);

		return new RootResourceInformation(resourceMetadata, persistentEntity, invoker);
	}

	@SuppressWarnings("unchecked")
	private static Class<?> loadClass(String name) {
		try {
			return Class.forName(name);
		} catch (ClassNotFoundException e) {
			// Fallback to String.class for test purposes
			return String.class;
		}
	}

	private static CustomHttpMethodHandler lockHandler() {
		return new CustomHttpMethodHandler() {
			@Override
			public String getHttpMethod() {
				return "LOCK";
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				return ResponseEntity.ok().build();
			}
		};
	}

	private static CustomHttpMethodHandler collectionOnlyHandler() {
		return new CustomHttpMethodHandler() {
			@Override
			public String getHttpMethod() {
				return "BATCH";
			}

			@Override
			public java.util.Set<ResourceType> getSupportedResourceTypes() {
				return EnumSet.of(ResourceType.COLLECTION);
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				return ResponseEntity.accepted().build();
			}
		};
	}
}
