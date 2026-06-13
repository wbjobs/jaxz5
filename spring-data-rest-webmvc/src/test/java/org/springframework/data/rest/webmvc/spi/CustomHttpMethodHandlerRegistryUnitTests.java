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

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests for {@link CustomHttpMethodHandlerRegistry}.
 *
 * @author Spring Data REST Contributors
 */
class CustomHttpMethodHandlerRegistryUnitTests {

	@Test
	void emptyRegistryReturnsEmpty() {

		var registry = new CustomHttpMethodHandlerRegistry(Collections.emptyList());

		assertThat(registry.isEmpty()).isTrue();
		assertThat(registry.getHandler(String.class, "LOCK", ResourceType.ITEM)).isEmpty();
		assertThat(registry.getCustomMethodNames(String.class, ResourceType.ITEM)).isEmpty();
	}

	@Test
	void findsHandlerByMethodName() {

		var handler = stubHandler("LOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));

		assertThat(registry.isEmpty()).isFalse();

		Optional<CustomHttpMethodHandler> result = registry.getHandler(String.class, "LOCK", ResourceType.ITEM);
		assertThat(result).isPresent().contains(handler);
	}

	@Test
	void methodNameLookupIsCaseInsensitive() {

		var handler = stubHandler("lock", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));

		assertThat(registry.getHandler(String.class, "LOCK", ResourceType.ITEM)).isPresent();
		assertThat(registry.getHandler(String.class, "Lock", ResourceType.ITEM)).isPresent();
		assertThat(registry.getHandler(String.class, "lock", ResourceType.ITEM)).isPresent();
	}

	@Test
	void returnsEmptyForUnregisteredMethod() {

		var handler = stubHandler("LOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));

		assertThat(registry.getHandler(String.class, "UNLOCK", ResourceType.ITEM)).isEmpty();
	}

	@Test
	void filtersByResourceType() {

		var handler = stubHandler("LOCK", EnumSet.of(ResourceType.ITEM), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));

		assertThat(registry.getHandler(String.class, "LOCK", ResourceType.ITEM)).isPresent();
		assertThat(registry.getHandler(String.class, "LOCK", ResourceType.COLLECTION)).isEmpty();
	}

	@Test
	void filtersByDomainType() {

		var handler = stubHandler("LOCK", EnumSet.allOf(ResourceType.class),
				domainType -> String.class.isAssignableFrom(domainType));
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler));

		assertThat(registry.getHandler(String.class, "LOCK", ResourceType.ITEM)).isPresent();
		assertThat(registry.getHandler(Integer.class, "LOCK", ResourceType.ITEM)).isEmpty();
	}

	@Test
	void returnsCustomMethodNames() {

		var lockHandler = stubHandler("LOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var unlockHandler = stubHandler("UNLOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(lockHandler, unlockHandler));

		Set<String> names = registry.getCustomMethodNames(String.class, ResourceType.ITEM);
		assertThat(names).containsExactlyInAnyOrder("LOCK", "UNLOCK");
	}

	@Test
	void customMethodNamesRespectDomainTypeFilter() {

		var stringOnlyHandler = stubHandler("LOCK", EnumSet.allOf(ResourceType.class),
				domainType -> String.class.isAssignableFrom(domainType));
		var allTypesHandler = stubHandler("MOVE", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(stringOnlyHandler, allTypesHandler));

		Set<String> stringNames = registry.getCustomMethodNames(String.class, ResourceType.ITEM);
		assertThat(stringNames).containsExactlyInAnyOrder("LOCK", "MOVE");

		Set<String> integerNames = registry.getCustomMethodNames(Integer.class, ResourceType.ITEM);
		assertThat(integerNames).containsExactly("MOVE");
	}

	@Test
	void returnsFirstMatchingHandlerWhenMultipleRegistered() {

		var first = stubHandler("LOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var second = stubHandler("LOCK", EnumSet.allOf(ResourceType.class), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(first, second));

		Optional<CustomHttpMethodHandler> result = registry.getHandler(String.class, "LOCK", ResourceType.ITEM);
		assertThat(result).isPresent().contains(first);
	}

	@Test
	void getAllCustomMethodNamesReturnsAll() {

		var handler1 = stubHandler("LOCK", EnumSet.of(ResourceType.ITEM), domainType -> true);
		var handler2 = stubHandler("COPY", EnumSet.of(ResourceType.COLLECTION), domainType -> true);
		var registry = new CustomHttpMethodHandlerRegistry(List.of(handler1, handler2));

		assertThat(registry.getAllCustomMethodNames()).containsExactlyInAnyOrder("LOCK", "COPY");
	}

	private static CustomHttpMethodHandler stubHandler(String method, Set<ResourceType> resourceTypes,
			java.util.function.Predicate<Class<?>> domainTypeFilter) {

		return new CustomHttpMethodHandler() {

			@Override
			public String getHttpMethod() {
				return method;
			}

			@Override
			public Set<ResourceType> getSupportedResourceTypes() {
				return resourceTypes;
			}

			@Override
			public boolean supports(Class<?> domainType) {
				return domainTypeFilter.test(domainType);
			}

			@Override
			public ResponseEntity<?> handle(CustomHttpMethodRequestContext context) {
				return ResponseEntity.ok().build();
			}
		};
	}
}
