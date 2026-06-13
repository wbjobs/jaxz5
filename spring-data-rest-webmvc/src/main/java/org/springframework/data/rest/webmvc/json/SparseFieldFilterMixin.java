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
package org.springframework.data.rest.webmvc.json;

import com.fasterxml.jackson.annotation.JsonFilter;

/**
 * Jackson mixin that applies a {@link JsonFilter} to all types it's mixed into.
 * Registered on {@link Object} so that every bean serialized by the mapper
 * participates in the sparse field filter managed by {@link SparseFieldFilterProvider}.
 * <p>
 * When no sparse fields are active, the filter passes all properties through unchanged.
 *
 * @author Spring Data REST Contributors
 * @since 5.1
 * @see SparseFieldFilterProvider
 * @see SparseFieldContext
 */
@JsonFilter(SparseFieldFilterProvider.FILTER_ID)
public interface SparseFieldFilterMixin {}
