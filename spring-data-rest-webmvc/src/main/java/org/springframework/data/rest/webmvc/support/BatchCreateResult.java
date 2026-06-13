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
package org.springframework.data.rest.webmvc.support;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.webmvc.PersistentEntityResource;
import org.springframework.data.rest.webmvc.support.RepositoryConstraintViolationExceptionMessage.ValidationError;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.HttpStatus;
import org.springframework.util.Assert;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

/**
 * Representation of the outcome of a batch {@code POST} to a collection resource, rendered as the body of a
 * {@code 207 Multi-Status} response. Carries a per-element {@link Item} describing whether the individual creation
 * succeeded or failed, alongside aggregate counts.
 *
 * @author Spring Data REST
 * @since 5.1
 */
@JsonPropertyOrder({ "total", "succeeded", "failed", "results" })
public class BatchCreateResult extends RepresentationModel<BatchCreateResult> {

	private final List<Item> results;

	/**
	 * Creates a new {@link BatchCreateResult} for the given {@link Item}s.
	 *
	 * @param results must not be {@literal null}.
	 */
	public BatchCreateResult(List<Item> results) {

		Assert.notNull(results, "Results must not be null");

		this.results = new ArrayList<>(results);
	}

	/**
	 * The total number of elements that were submitted.
	 */
	public int getTotal() {
		return results.size();
	}

	/**
	 * The number of elements that were created successfully.
	 */
	public int getSucceeded() {
		return (int) results.stream().filter(Item::isSuccess).count();
	}

	/**
	 * The number of elements that failed to be created.
	 */
	public int getFailed() {
		return getTotal() - getSucceeded();
	}

	/**
	 * The individual per-element results in the order the elements were submitted.
	 */
	public List<Item> getResults() {
		return results;
	}

	/**
	 * The outcome of creating a single element of the batch.
	 *
	 * @author Spring Data REST
	 */
	@JsonInclude(Include.NON_NULL)
	@JsonPropertyOrder({ "index", "status", "location", "content", "errors", "message" })
	public static class Item {

		private final int index;
		private final int status;
		private final @Nullable PersistentEntityResource content;
		private final @Nullable String location;
		private final @Nullable List<ValidationError> errors;
		private final @Nullable String message;

		private Item(int index, int status, @Nullable PersistentEntityResource content, @Nullable String location,
				@Nullable List<ValidationError> errors, @Nullable String message) {

			this.index = index;
			this.status = status;
			this.content = content;
			this.location = location;
			this.errors = errors;
			this.message = message;
		}

		/**
		 * Creates an {@link Item} for an element that was created successfully ({@code 201 Created}).
		 *
		 * @param index the position of the element in the submitted array.
		 * @param content the created resource, must not be {@literal null}.
		 * @param location the {@code Location} of the created resource, must not be {@literal null}.
		 */
		public static Item created(int index, PersistentEntityResource content, String location) {

			Assert.notNull(content, "Content must not be null");
			Assert.notNull(location, "Location must not be null");

			return new Item(index, HttpStatus.CREATED.value(), content, location, null, null);
		}

		/**
		 * Creates an {@link Item} for an element that failed validation.
		 *
		 * @param index the position of the element in the submitted array.
		 * @param status the HTTP status to report for the element.
		 * @param errors the validation errors, must not be {@literal null}.
		 */
		public static Item invalid(int index, int status, List<ValidationError> errors) {

			Assert.notNull(errors, "Errors must not be null");

			return new Item(index, status, null, null, errors, null);
		}

		/**
		 * Creates an {@link Item} for an element that failed for a reason other than validation. The {@code message} must
		 * not expose internal exception details to the client.
		 *
		 * @param index the position of the element in the submitted array.
		 * @param status the HTTP status to report for the element.
		 * @param message a client-safe description of the failure.
		 */
		public static Item error(int index, int status, String message) {
			return new Item(index, status, null, null, null, message);
		}

		public int getIndex() {
			return index;
		}

		public int getStatus() {
			return status;
		}

		public @Nullable PersistentEntityResource getContent() {
			return content;
		}

		public @Nullable String getLocation() {
			return location;
		}

		public @Nullable List<ValidationError> getErrors() {
			return errors;
		}

		public @Nullable String getMessage() {
			return message;
		}

		/**
		 * Returns whether the element was processed successfully (i.e. the reported status is a {@code 2xx} status).
		 */
		boolean isSuccess() {
			return status >= 200 && status < 300;
		}
	}
}
