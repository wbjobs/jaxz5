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
package org.springframework.data.rest.core.mapping;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.data.rest.core.mapping.ResourceType.*;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/**
 * Unit tests for {@link CustomHttpMethods}.
 *
 * @author Oliver Gierke
 */
class CustomHttpMethodsUnitTests {

	static final HttpMethod LOCK = HttpMethod.valueOf("LOCK");
	static final HttpMethod MOVE = HttpMethod.valueOf("MOVE");

	@Test // GH-custom
	void registersMethodForSpecificResourceTypeOnly() {

		CustomHttpMethods methods = new CustomHttpMethods().register(LOCK, ITEM);

		assertThat(methods.getMethodsFor(ITEM)).containsExactly(LOCK);
		assertThat(methods.getMethodsFor(ResourceType.COLLECTION)).isEmpty();
	}

	@Test // GH-custom
	void registersMethodForAllResourceTypesByDefault() {

		CustomHttpMethods methods = new CustomHttpMethods().register(MOVE);

		assertThat(methods.getMethodsFor(ITEM)).containsExactly(MOVE);
		assertThat(methods.getMethodsFor(ResourceType.COLLECTION)).containsExactly(MOVE);
	}

	@Test // GH-custom
	void aggregatesMultipleRegistrationsForSameResourceType() {

		CustomHttpMethods methods = new CustomHttpMethods() //
				.register(LOCK, ITEM) //
				.register(MOVE, ITEM);

		assertThat(methods.getMethodsFor(ITEM)).containsExactlyInAnyOrder(LOCK, MOVE);
	}

	@Test // GH-custom
	void containsReflectsRegistrations() {

		CustomHttpMethods methods = new CustomHttpMethods().register(LOCK, ITEM);

		assertThat(methods.contains(LOCK)).isTrue();
		assertThat(methods.contains(MOVE)).isFalse();
	}

	@Test // GH-custom
	void isEmptyByDefaultAndPopulatedAfterRegistration() {

		CustomHttpMethods methods = new CustomHttpMethods();

		assertThat(methods.isEmpty()).isTrue();

		methods.register(LOCK, ITEM);

		assertThat(methods.isEmpty()).isFalse();
	}

	@Test // GH-custom
	void rejectsNullMethodOnRegister() {
		assertThatIllegalArgumentException().isThrownBy(() -> new CustomHttpMethods().register(null, ITEM));
	}

	@Test // GH-custom
	void rejectsNullResourceTypeOnLookup() {
		assertThatIllegalArgumentException().isThrownBy(() -> new CustomHttpMethods().getMethodsFor(null));
	}

	@Test // GH-custom
	void rejectsNullMethodOnContains() {
		assertThatIllegalArgumentException().isThrownBy(() -> new CustomHttpMethods().contains(null));
	}
}
