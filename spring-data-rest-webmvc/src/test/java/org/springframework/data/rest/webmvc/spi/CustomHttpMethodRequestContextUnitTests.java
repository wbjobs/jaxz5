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

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.repository.support.RepositoryInvoker;
import org.springframework.data.rest.core.mapping.ResourceMetadata;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.mock.web.MockHttpServletRequest;

/**
 * Unit tests for {@link CustomHttpMethodRequestContext}.
 *
 * @author Spring Data REST Contributors
 */
@ExtendWith(MockitoExtension.class)
class CustomHttpMethodRequestContextUnitTests {

	@Mock ResourceMetadata resourceMetadata;
	@Mock PersistentEntity<?, ?> persistentEntity;
	@Mock RepositoryInvoker invoker;

	@Test
	void exposesAllProperties() {

		RootResourceInformation info = createResourceInfo();
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/42");

		var context = new CustomHttpMethodRequestContext(request, info, ResourceType.ITEM, "42");

		assertThat(context.getRequest()).isSameAs(request);
		assertThat(context.getResourceInformation()).isSameAs(info);
		assertThat(context.getResourceType()).isEqualTo(ResourceType.ITEM);
		assertThat(context.getId()).isEqualTo("42");
		assertThat(context.getRequiredId()).isEqualTo("42");
	}

	@Test
	void allowsNullIdForCollectionResources() {

		RootResourceInformation info = createResourceInfo();
		MockHttpServletRequest request = new MockHttpServletRequest("BATCH", "/people");

		var context = new CustomHttpMethodRequestContext(request, info, ResourceType.COLLECTION, null);

		assertThat(context.getId()).isNull();
		assertThat(context.getResourceType()).isEqualTo(ResourceType.COLLECTION);
	}

	@Test
	void getRequiredIdThrowsWhenIdIsNull() {

		RootResourceInformation info = createResourceInfo();
		MockHttpServletRequest request = new MockHttpServletRequest("BATCH", "/people");

		var context = new CustomHttpMethodRequestContext(request, info, ResourceType.COLLECTION, null);

		assertThatThrownBy(context::getRequiredId) //
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void rejectsNullArguments() {

		RootResourceInformation info = createResourceInfo();
		MockHttpServletRequest request = new MockHttpServletRequest("LOCK", "/people/42");

		assertThatThrownBy(() -> new CustomHttpMethodRequestContext(null, info, ResourceType.ITEM, "42")) //
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CustomHttpMethodRequestContext(request, null, ResourceType.ITEM, "42")) //
				.isInstanceOf(IllegalArgumentException.class);

		assertThatThrownBy(() -> new CustomHttpMethodRequestContext(request, info, null, "42")) //
				.isInstanceOf(IllegalArgumentException.class);
	}

	private RootResourceInformation createResourceInfo() {
		when(resourceMetadata.getDomainType()).thenReturn((Class) String.class);
		when(resourceMetadata.isExported()).thenReturn(true);
		return new RootResourceInformation(resourceMetadata, persistentEntity, invoker);
	}
}
