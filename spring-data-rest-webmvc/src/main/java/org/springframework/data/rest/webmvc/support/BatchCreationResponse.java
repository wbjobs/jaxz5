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
package org.springframework.data.rest.webmvc.support;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response body for batch creation operations. Returned with HTTP 207 Multi-Status, containing
 * per-item results indicating which entities were created successfully and which failed.
 *
 * @author Claude
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BatchCreationResponse {

	private final List<Item> items = new ArrayList<>();

	public void addItem(int index, int status, @Nullable String location, @Nullable List<ErrorDetail> errors) {
		items.add(new Item(index, status, location, errors));
	}

	@JsonProperty("items")
	public List<Item> getItems() {
		return items;
	}

	/**
	 * Result of a single item within a batch creation request.
	 */
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class Item {

		private final int index;
		private final int status;
		private final @Nullable String location;
		private final @Nullable List<ErrorDetail> errors;

		Item(int index, int status, @Nullable String location, @Nullable List<ErrorDetail> errors) {
			this.index = index;
			this.status = status;
			this.location = location;
			this.errors = errors;
		}

		@JsonProperty("index")
		public int getIndex() {
			return index;
		}

		@JsonProperty("status")
		public int getStatus() {
			return status;
		}

		@Nullable
		@JsonProperty("location")
		public String getLocation() {
			return location;
		}

		@Nullable
		@JsonProperty("errors")
		public List<ErrorDetail> getErrors() {
			return errors;
		}
	}

	/**
	 * Structured error detail, mirroring the format used by
	 * {@link RepositoryConstraintViolationExceptionMessage.ValidationError}.
	 */
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class ErrorDetail {

		private final String entity;
		private final String property;
		private final @Nullable Object invalidValue;
		private final String message;

		public ErrorDetail(String entity, String property, @Nullable Object invalidValue, String message) {
			this.entity = entity;
			this.property = property;
			this.invalidValue = invalidValue;
			this.message = message;
		}

		@JsonProperty("entity")
		public String getEntity() {
			return entity;
		}

		@JsonProperty("property")
		public String getProperty() {
			return property;
		}

		@Nullable
		@JsonProperty("invalidValue")
		public Object getInvalidValue() {
			return invalidValue;
		}

		@JsonProperty("message")
		public String getMessage() {
			return message;
		}
	}
}
