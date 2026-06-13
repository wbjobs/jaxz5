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
package org.springframework.data.rest.webmvc.jpa;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.rest.core.event.AfterCreateEvent;
import org.springframework.data.rest.core.event.BeforeCreateEvent;
import org.springframework.data.rest.core.event.RepositoryEvent;
import org.springframework.data.rest.core.event.ValidatingRepositoryEventListener;
import org.springframework.data.rest.tests.AbstractWebIntegrationTests;
import org.springframework.data.rest.webmvc.RestMediaTypes;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;

/**
 * Web integration tests for batch creation via {@code POST /{repository}} with
 * {@code Content-Type: application/x-spring-data-batch+json}. Verifies that each element is created through the regular
 * {@link BeforeCreateEvent}/{@link AfterCreateEvent} (and therefore validation) pipeline, that a single element's failure
 * does not abort the others, that the per-element outcome is reported as a {@code 207 Multi-Status} response, and that
 * the existing single-object {@code POST} keeps returning {@code 201 Created}.
 *
 * @author Spring Data REST
 */
@Transactional
@ContextConfiguration(classes = { JpaRepositoryConfig.class, JpaBatchCreateWebTests.BatchConfig.class })
class JpaBatchCreateWebTests extends AbstractWebIntegrationTests {

	private static final String PEOPLE = "/people";

	private static final String INVALID_FIRST_NAME = "INVALID";

	private static final String ALL_VALID = """
			[
				{ "firstName" : "Alpha", "lastName" : "One" },
				{ "firstName" : "Beta", "lastName" : "Two" }
			]
			""";

	private static final String ONE_INVALID = """
			[
				{ "firstName" : "Valid", "lastName" : "One" },
				{ "firstName" : "INVALID", "lastName" : "Two" }
			]
			""";

	private static final String NON_ARRAY = """
			{ "firstName" : "Solo", "lastName" : "X" }
			""";

	private static final String SINGLE = """
			{ "firstName" : "Single", "lastName" : "Post" }
			""";

	@Autowired EventCounter eventCounter;

	@BeforeEach
	void resetEventCounter() {
		eventCounter.reset();
	}

	@Test // batch create
	void allValidElementsAreCreatedAndReportedAs207() throws Exception {

		MvcTestResult result = postBatch(ALL_VALID);

		assertThat(result).hasStatus(HttpStatus.MULTI_STATUS);

		String body = result.getResponse().getContentAsString();

		assertThat((Integer) JsonPath.read(body, "$.total")).isEqualTo(2);
		assertThat((Integer) JsonPath.read(body, "$.succeeded")).isEqualTo(2);
		assertThat((Integer) JsonPath.read(body, "$.failed")).isEqualTo(0);

		assertThat((Integer) JsonPath.read(body, "$.results[0].status")).isEqualTo(201);
		assertThat((Integer) JsonPath.read(body, "$.results[1].status")).isEqualTo(201);

		assertThat((String) JsonPath.read(body, "$.results[0].location")).isNotBlank();
		assertThat((String) JsonPath.read(body, "$.results[0].content.firstName")).isEqualTo("Alpha");

		String selfLink = JsonPath.read(body, "$.results[0].content._links.self.href");
		assertThat(selfLink).isNotBlank();

		// The reported resource can actually be retrieved.
		MvcTestResult followed = mvc.perform(get(selfLink));
		assertThat(followed).hasStatus(HttpStatus.OK);
		assertThat((String) JsonPath.read(followed.getResponse().getContentAsString(), "$.firstName")).isEqualTo("Alpha");

		// Both elements have been persisted.
		assertThat(collectionCount()).isEqualTo(2);
	}

	@Test // batch create - isolation
	void aFailingElementDoesNotAbortTheOthers() throws Exception {

		MvcTestResult result = postBatch(ONE_INVALID);

		assertThat(result).hasStatus(HttpStatus.MULTI_STATUS);

		String body = result.getResponse().getContentAsString();

		assertThat((Integer) JsonPath.read(body, "$.total")).isEqualTo(2);
		assertThat((Integer) JsonPath.read(body, "$.succeeded")).isEqualTo(1);
		assertThat((Integer) JsonPath.read(body, "$.failed")).isEqualTo(1);

		assertThat((Integer) JsonPath.read(body, "$.results[0].status")).isEqualTo(201);
		assertThat((Integer) JsonPath.read(body, "$.results[1].status")).isEqualTo(400);

		// The invalid element reports validation errors but no created content.
		List<?> errors = JsonPath.read(body, "$.results[1].errors");
		assertThat(errors).isNotEmpty();
		assertThatThrownBy(() -> JsonPath.read(body, "$.results[1].content")).isInstanceOf(PathNotFoundException.class);

		// Only the valid element has been persisted.
		assertThat(collectionCount()).isEqualTo(1);
	}

	@Test // batch create - events
	void firesCreationEventsForEachSuccessfulElement() throws Exception {

		assertThat(postBatch(ALL_VALID)).hasStatus(HttpStatus.MULTI_STATUS);

		assertThat(eventCounter.beforeCreate.get()).isEqualTo(2);
		assertThat(eventCounter.afterCreate.get()).isEqualTo(2);
	}

	@Test // batch create - regression
	void singleObjectPostStillReturns201() throws Exception {

		MvcTestResult result = mvc.perform(post(PEOPLE).content(SINGLE).contentType(MediaType.APPLICATION_JSON));

		assertThat(result).hasStatus(HttpStatus.CREATED).headers().containsHeader(HttpHeaders.LOCATION);
	}

	@Test // batch create - malformed request
	void nonArrayBodyResultsInBadRequest() throws Exception {

		MvcTestResult result = mvc
				.perform(post(PEOPLE).content(NON_ARRAY).contentType(RestMediaTypes.SPRING_DATA_BATCH_JSON));

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
	}

	private MvcTestResult postBatch(String payload) {
		return mvc.perform(post(PEOPLE).content(payload).contentType(RestMediaTypes.SPRING_DATA_BATCH_JSON));
	}

	private int collectionCount() throws Exception {

		MvcTestResult result = mvc.perform(get(PEOPLE));
		assertThat(result).hasStatus(HttpStatus.OK);

		return JsonPath.read(result.getResponse().getContentAsString(), "$.page.totalElements");
	}

	@Configuration
	static class BatchConfig {

		@Bean
		RepositoryRestConfigurer batchValidatingConfigurer() {

			return new RepositoryRestConfigurer() {

				@Override
				public void configureValidatingRepositoryEventListener(ValidatingRepositoryEventListener listener) {
					listener.addValidator("beforeCreate", new PersonValidator());
				}
			};
		}

		@Bean
		EventCounter eventCounter() {
			return new EventCounter();
		}
	}

	/**
	 * Rejects {@link Person}s carrying a sentinel first name so that a single element of a batch can be made to fail
	 * validation.
	 */
	static class PersonValidator implements Validator {

		@Override
		public boolean supports(Class<?> clazz) {
			return Person.class.isAssignableFrom(clazz);
		}

		@Override
		public void validate(Object target, Errors errors) {

			Person person = (Person) target;

			if (INVALID_FIRST_NAME.equals(person.getFirstName())) {
				errors.rejectValue("firstName", "person.firstName.invalid", "First name must not be " + INVALID_FIRST_NAME);
			}
		}
	}

	/**
	 * Counts the {@link BeforeCreateEvent}s and {@link AfterCreateEvent}s published while processing a request.
	 */
	static class EventCounter implements ApplicationListener<RepositoryEvent> {

		final AtomicInteger beforeCreate = new AtomicInteger();
		final AtomicInteger afterCreate = new AtomicInteger();

		@Override
		public void onApplicationEvent(RepositoryEvent event) {

			if (event instanceof BeforeCreateEvent) {
				beforeCreate.incrementAndGet();
			} else if (event instanceof AfterCreateEvent) {
				afterCreate.incrementAndGet();
			}
		}

		void reset() {
			beforeCreate.set(0);
			afterCreate.set(0);
		}
	}
}
