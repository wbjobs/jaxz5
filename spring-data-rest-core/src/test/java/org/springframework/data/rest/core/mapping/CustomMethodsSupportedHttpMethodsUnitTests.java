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
import static org.mockito.Mockito.*;
import static org.springframework.data.rest.core.mapping.ResourceType.*;
import static org.springframework.http.HttpMethod.*;

import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mapping.PersistentProperty;
import org.springframework.http.HttpMethod;

/**
 * Unit tests for {@link CustomMethodsSupportedHttpMethods}.
 *
 * @author Oliver Gierke
 */
@ExtendWith(MockitoExtension.class)
class CustomMethodsSupportedHttpMethodsUnitTests {

	static final HttpMethod LOCK = HttpMethod.valueOf("LOCK");

	@Mock SupportedHttpMethods delegate;

	@Test // GH-custom
	void additivelyContributesCustomMethodsOnTopOfDelegate() {

		when(delegate.getMethodsFor(ResourceType.COLLECTION)).thenReturn(HttpMethods.of(Set.of(GET, POST)));

		CustomHttpMethods custom = new CustomHttpMethods().register(LOCK, ResourceType.COLLECTION);
		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, custom);

		assertThat(methods.getMethodsFor(ResourceType.COLLECTION)).containsExactlyInAnyOrder(GET, POST, LOCK);
	}

	@Test // GH-custom
	void doesNotDropDelegateMethodsWhenNoCustomMethodRegistered() {

		when(delegate.getMethodsFor(ITEM)).thenReturn(HttpMethods.of(Set.of(GET, PUT, DELETE)));

		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, new CustomHttpMethods());

		assertThat(methods.getMethodsFor(ITEM)).containsExactlyInAnyOrder(GET, PUT, DELETE);
	}

	@Test // GH-custom
	void onlyAddsCustomMethodsForMatchingResourceType() {

		when(delegate.getMethodsFor(ResourceType.COLLECTION)).thenReturn(HttpMethods.of(Set.of(GET)));

		CustomHttpMethods custom = new CustomHttpMethods().register(LOCK, ITEM);
		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, custom);

		assertThat(methods.getMethodsFor(ResourceType.COLLECTION)).containsExactly(GET);
	}

	@Test // GH-custom
	void readsCustomMethodsLive() {

		when(delegate.getMethodsFor(ITEM)).thenReturn(HttpMethods.of(Set.of(GET)));

		CustomHttpMethods custom = new CustomHttpMethods();
		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, custom);

		assertThat(methods.getMethodsFor(ITEM)).containsExactly(GET);

		custom.register(LOCK, ITEM);

		assertThat(methods.getMethodsFor(ITEM)).containsExactlyInAnyOrder(GET, LOCK);
	}

	@Test // GH-custom
	void delegatesPropertyLookup() {

		PersistentProperty<?> property = mock(PersistentProperty.class);
		HttpMethods expected = HttpMethods.of(Set.of(GET, PUT));
		when(delegate.getMethodsFor(property)).thenReturn(expected);

		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, new CustomHttpMethods());

		assertThat(methods.getMethodsFor(property)).isSameAs(expected);
	}

	@Test // GH-custom
	void delegatesAllowsPutForCreation() {

		when(delegate.allowsPutForCreation()).thenReturn(false);

		SupportedHttpMethods methods = new CustomMethodsSupportedHttpMethods(delegate, new CustomHttpMethods());

		assertThat(methods.allowsPutForCreation()).isFalse();
	}

	@Test // GH-custom
	void rejectsNullDelegate() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new CustomMethodsSupportedHttpMethods(null, new CustomHttpMethods()));
	}

	@Test // GH-custom
	void rejectsNullCustomHttpMethods() {
		assertThatIllegalArgumentException()
				.isThrownBy(() -> new CustomMethodsSupportedHttpMethods(delegate, null));
	}
}
