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

import static org.assertj.core.api.Assertions.*;
import static org.springframework.data.rest.tests.TestMvcClient.*;
import static org.springframework.http.HttpMethod.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Pageable;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.tests.AbstractControllerIntegrationTests;
import org.springframework.data.rest.webmvc.CustomHttpMethodIntegrationTests.CustomMethodConfiguration;
import org.springframework.data.rest.webmvc.jpa.JpaRepositoryConfig;
import org.springframework.data.rest.webmvc.jpa.Person;
import org.springframework.data.rest.webmvc.support.DefaultedPageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.HttpRequestMethodNotSupportedException;

/**
 * Integration tests for custom {@link HttpMethod} handling through {@link HttpMethodHandler} in
 * {@link RepositoryEntityController}.
 *
 * @author Oliver Gierke
 */
@ContextConfiguration(classes = { CustomMethodConfiguration.class, JpaRepositoryConfig.class })
@Transactional
class CustomHttpMethodIntegrationTests extends AbstractControllerIntegrationTests {

	static final HttpMethod LOCK = HttpMethod.valueOf("LOCK");
	static final HttpMethod MOVE = HttpMethod.valueOf("MOVE");
	static final String LOCK_BODY = "locked";

	@Autowired RepositoryEntityController controller;
	@Autowired PersistentEntityResourceAssembler assembler;

	@Configuration
	static class CustomMethodConfiguration {

		@Bean
		HttpMethodHandler lockHandler() {
			return new LockHandler();
		}
	}

	/**
	 * {@link HttpMethodHandler} for the custom {@code LOCK} verb, registered for item resources only.
	 */
	static class LockHandler implements HttpMethodHandler {

		@Override
		public HttpMethod getMethod() {
			return LOCK;
		}

		@Override
		public boolean supports(ResourceType resourceType) {
			return resourceType == ResourceType.ITEM;
		}

		@Override
		public ResponseEntity<?> handle(HttpMethodHandlerContext context) {
			return ResponseEntity.status(HttpStatus.LOCKED).body(LOCK_BODY);
		}
	}

	@Test // GH-custom
	void routesCustomMethodToHandlerForItemResource() throws Exception {

		RootResourceInformation information = getResourceInformation(Person.class);
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/1");

		ResponseEntity<?> response = controller.handleCustomMethodForItemResource(information, 1L, LOCK, assembler,
				request);

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.LOCKED);
		assertThat(response.getBody()).isEqualTo(LOCK_BODY);
	}

	@Test // GH-custom
	void includesCustomMethodInAllowHeaderForItemResource() {

		HttpEntity<?> response = controller.optionsForItemResource(getResourceInformation(Person.class));

		assertAllowHeaders(response, GET, PUT, PATCH, DELETE, HEAD, OPTIONS, LOCK);
	}

	@Test // GH-custom
	void rejectsUnregisteredCustomMethodForItemResource() {

		RootResourceInformation information = getResourceInformation(Person.class);
		MockHttpServletRequest request = new MockHttpServletRequest("MOVE", "/people/1");

		assertThatExceptionOfType(HttpRequestMethodNotSupportedException.class) //
				.isThrownBy(() -> controller.handleCustomMethodForItemResource(information, 1L, MOVE, assembler, request));
	}

	@Test // GH-custom
	void rejectsCustomMethodOnResourceTypeItIsNotRegisteredFor() {

		RootResourceInformation information = getResourceInformation(Person.class);
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people");

		assertThatExceptionOfType(HttpRequestMethodNotSupportedException.class) //
				.isThrownBy(() -> controller.handleCustomMethodForCollectionResource(information, LOCK, assembler, request));
	}

	@Test // GH-custom
	void leavesCollectionAllowHeaderUnchanged() {

		HttpEntity<?> response = controller.optionsForCollectionResource(getResourceInformation(Person.class));

		assertAllowHeaders(response, GET, POST, HEAD, OPTIONS);
	}

	@Test // GH-custom
	void keepsStandardMethodHandlersWorking() throws Exception {

		ResponseEntity<?> entity = controller.headCollectionResource(getResourceInformation(Person.class),
				new DefaultedPageable(Pageable.unpaged(), false));

		assertThat(entity.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
	}
}
