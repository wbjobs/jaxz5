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

import org.junit.jupiter.api.Test;
import org.springframework.data.rest.core.mapping.CustomHttpMethods;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests for {@link CustomHttpMethodsRequestCondition}.
 *
 * @author Oliver Gierke
 */
class CustomHttpMethodsRequestConditionUnitTests {

	static final HttpMethod LOCK = HttpMethod.valueOf("LOCK");
	static final HttpMethod MOVE = HttpMethod.valueOf("MOVE");

	CustomHttpMethods customHttpMethods = new CustomHttpMethods().register(LOCK, ResourceType.ITEM);
	CustomHttpMethodsRequestCondition condition = new CustomHttpMethodsRequestCondition(customHttpMethods);

	@Test // GH-custom
	void matchesRegisteredCustomMethod() {
		assertThat(condition.getMatchingCondition(request("LOCK"))).isSameAs(condition);
	}

	@Test // GH-custom
	void doesNotMatchUnregisteredCustomMethod() {
		assertThat(condition.getMatchingCondition(request("MOVE"))).isNull();
	}

	@Test // GH-custom
	void doesNotMatchStandardMethods() {

		assertThat(condition.getMatchingCondition(request("GET"))).isNull();
		assertThat(condition.getMatchingCondition(request("POST"))).isNull();
		assertThat(condition.getMatchingCondition(request("PUT"))).isNull();
		assertThat(condition.getMatchingCondition(request("PATCH"))).isNull();
		assertThat(condition.getMatchingCondition(request("DELETE"))).isNull();
		assertThat(condition.getMatchingCondition(request("OPTIONS"))).isNull();
		assertThat(condition.getMatchingCondition(request("HEAD"))).isNull();
	}

	@Test // GH-custom
	void matchesCaseInsensitively() {
		assertThat(condition.getMatchingCondition(request("lock"))).isSameAs(condition);
	}

	@Test // GH-custom
	void readsRegistrationsLive() {

		MockHttpServletRequest request = request("MOVE");

		assertThat(condition.getMatchingCondition(request)).isNull();

		customHttpMethods.register(MOVE, ResourceType.ITEM);

		assertThat(condition.getMatchingCondition(request)).isSameAs(condition);
	}

	@Test // GH-custom
	void combineReturnsItself() {

		CustomHttpMethodsRequestCondition other = new CustomHttpMethodsRequestCondition(new CustomHttpMethods());

		assertThat(condition.combine(other)).isSameAs(condition);
	}

	@Test // GH-custom
	void rejectsNullCustomHttpMethods() {
		assertThatIllegalArgumentException().isThrownBy(() -> new CustomHttpMethodsRequestCondition(null));
	}

	private static MockHttpServletRequest request(String method) {

		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setMethod(method);

		return request;
	}
}
