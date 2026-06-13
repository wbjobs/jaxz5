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

import org.springframework.data.mapping.PersistentProperty;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;

/**
 * {@link SupportedHttpMethods} decorator that additively contributes the {@link HttpMethod}s registered in a
 * {@link CustomHttpMethods} instance on top of a delegate. Custom methods are only ever added, never removed, and are
 * read live from the {@link CustomHttpMethods} on each call so that registrations performed during context startup are
 * reflected.
 *
 * @author Oliver Gierke
 * @since 5.1
 */
class CustomMethodsSupportedHttpMethods implements SupportedHttpMethods {

	private final SupportedHttpMethods delegate;
	private final CustomHttpMethods customHttpMethods;

	/**
	 * Creates a new {@link CustomMethodsSupportedHttpMethods} for the given delegate and {@link CustomHttpMethods}.
	 *
	 * @param delegate must not be {@literal null}.
	 * @param customHttpMethods must not be {@literal null}.
	 */
	CustomMethodsSupportedHttpMethods(SupportedHttpMethods delegate, CustomHttpMethods customHttpMethods) {

		Assert.notNull(delegate, "Delegate SupportedHttpMethods must not be null");
		Assert.notNull(customHttpMethods, "CustomHttpMethods must not be null");

		this.delegate = delegate;
		this.customHttpMethods = customHttpMethods;
	}

	@Override
	public HttpMethods getMethodsFor(ResourceType type) {

		HttpMethods custom = customHttpMethods.getMethodsFor(type);

		return delegate.getMethodsFor(type).and(custom.stream().toArray(HttpMethod[]::new));
	}

	@Override
	public HttpMethods getMethodsFor(PersistentProperty<?> property) {
		return delegate.getMethodsFor(property);
	}

	@Override
	public boolean allowsPutForCreation() {
		return delegate.allowsPutForCreation();
	}
}
