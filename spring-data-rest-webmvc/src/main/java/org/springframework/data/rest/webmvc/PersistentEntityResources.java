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
package org.springframework.data.rest.webmvc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import org.springframework.util.Assert;

/**
 * A collection of {@link PersistentEntityResource}s read from a single (batch) request body. Used to carry the entities
 * to be created by a batch {@code POST} to the collection resource so that each one can be processed individually.
 *
 * @author Spring Data REST
 * @since 5.1
 */
public class PersistentEntityResources implements Iterable<PersistentEntityResource> {

	private final List<PersistentEntityResource> content;

	/**
	 * Creates a new {@link PersistentEntityResources} for the given {@link PersistentEntityResource}s.
	 *
	 * @param content must not be {@literal null}.
	 */
	public PersistentEntityResources(List<PersistentEntityResource> content) {

		Assert.notNull(content, "Content must not be null");

		this.content = new ArrayList<>(content);
	}

	/**
	 * Returns the contained {@link PersistentEntityResource}s.
	 *
	 * @return will never be {@literal null}.
	 */
	public List<PersistentEntityResource> getContent() {
		return Collections.unmodifiableList(content);
	}

	/**
	 * Returns the number of contained {@link PersistentEntityResource}s.
	 */
	public int size() {
		return content.size();
	}

	/**
	 * Returns whether no {@link PersistentEntityResource} is contained.
	 */
	public boolean isEmpty() {
		return content.isEmpty();
	}

	@Override
	public Iterator<PersistentEntityResource> iterator() {
		return getContent().iterator();
	}
}
