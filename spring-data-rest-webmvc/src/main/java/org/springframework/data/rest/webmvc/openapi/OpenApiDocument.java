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
package org.springframework.data.rest.webmvc.openapi;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Model class representing an OpenAPI 3.0 document.
 *
 * @author Spring Data REST
 * @see <a href="https://spec.openapis.org/oas/v3.0.3">OpenAPI Specification 3.0.3</a>
 */
@JsonInclude(Include.NON_EMPTY)
public class OpenApiDocument {

	private final String openapi = "3.0.3";
	private final OpenApiInfo info;
	private final Map<String, Map<String, OpenApiOperation>> paths;
	private final OpenApiComponents components;

	public OpenApiDocument(OpenApiInfo info, Map<String, Map<String, OpenApiOperation>> paths,
			OpenApiComponents components) {

		this.info = info;
		this.paths = paths;
		this.components = components;
	}

	public String getOpenapi() {
		return openapi;
	}

	public OpenApiInfo getInfo() {
		return info;
	}

	public Map<String, Map<String, OpenApiOperation>> getPaths() {
		return paths;
	}

	public OpenApiComponents getComponents() {
		return components;
	}

	/**
	 * OpenAPI Info Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiInfo {

		private final String title;
		private final @Nullable String description;
		private final String version;

		public OpenApiInfo(String title, @Nullable String description, String version) {
			this.title = title;
			this.description = description;
			this.version = version;
		}

		public String getTitle() {
			return title;
		}

		public @Nullable String getDescription() {
			return description;
		}

		public String getVersion() {
			return version;
		}
	}

	/**
	 * OpenAPI Operation Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiOperation {

		private final String operationId;
		private final @Nullable String summary;
		private final @Nullable String description;
		private final List<String> tags;
		private final List<OpenApiParameter> parameters;
		private final @Nullable OpenApiRequestBody requestBody;
		private final Map<String, OpenApiResponse> responses;

		public OpenApiOperation(String operationId, @Nullable String summary, @Nullable String description,
				List<String> tags, List<OpenApiParameter> parameters, @Nullable OpenApiRequestBody requestBody,
				Map<String, OpenApiResponse> responses) {

			this.operationId = operationId;
			this.summary = summary;
			this.description = description;
			this.tags = tags;
			this.parameters = parameters;
			this.requestBody = requestBody;
			this.responses = responses;
		}

		public String getOperationId() {
			return operationId;
		}

		public @Nullable String getSummary() {
			return summary;
		}

		public @Nullable String getDescription() {
			return description;
		}

		public List<String> getTags() {
			return tags;
		}

		public List<OpenApiParameter> getParameters() {
			return parameters;
		}

		public @Nullable OpenApiRequestBody getRequestBody() {
			return requestBody;
		}

		public Map<String, OpenApiResponse> getResponses() {
			return responses;
		}
	}

	/**
	 * OpenAPI Parameter Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiParameter {

		private final String name;
		private final String in;
		private final @Nullable String description;
		private final boolean required;
		private final OpenApiSchema schema;

		public OpenApiParameter(String name, String in, @Nullable String description, boolean required,
				OpenApiSchema schema) {

			this.name = name;
			this.in = in;
			this.description = description;
			this.required = required;
			this.schema = schema;
		}

		public String getName() {
			return name;
		}

		public String getIn() {
			return in;
		}

		public @Nullable String getDescription() {
			return description;
		}

		public boolean isRequired() {
			return required;
		}

		public OpenApiSchema getSchema() {
			return schema;
		}
	}

	/**
	 * OpenAPI Request Body Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiRequestBody {

		private final @Nullable String description;
		private final boolean required;
		private final Map<String, OpenApiMediaType> content;

		public OpenApiRequestBody(@Nullable String description, boolean required,
				Map<String, OpenApiMediaType> content) {

			this.description = description;
			this.required = required;
			this.content = content;
		}

		public @Nullable String getDescription() {
			return description;
		}

		public boolean isRequired() {
			return required;
		}

		public Map<String, OpenApiMediaType> getContent() {
			return content;
		}
	}

	/**
	 * OpenAPI Response Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiResponse {

		private final String description;
		private final @Nullable Map<String, OpenApiMediaType> content;

		public OpenApiResponse(String description, @Nullable Map<String, OpenApiMediaType> content) {

			this.description = description;
			this.content = content;
		}

		public String getDescription() {
			return description;
		}

		public @Nullable Map<String, OpenApiMediaType> getContent() {
			return content;
		}
	}

	/**
	 * OpenAPI Media Type Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiMediaType {

		private final OpenApiSchema schema;

		public OpenApiMediaType(OpenApiSchema schema) {
			this.schema = schema;
		}

		public OpenApiSchema getSchema() {
			return schema;
		}
	}

	/**
	 * OpenAPI Schema Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiSchema {

		private @Nullable String type;
		private @Nullable String format;
		private @Nullable String description;
		private @Nullable String pattern;
		private @Nullable Boolean readOnly;
		private @Nullable List<String> enumValues;
		private @Nullable Map<String, OpenApiSchema> properties;
		private @Nullable List<String> required;
		private @Nullable OpenApiSchema items;
		private @Nullable String ref;

		public OpenApiSchema() {}

		public @Nullable String getType() {
			return type;
		}

		public void setType(@Nullable String type) {
			this.type = type;
		}

		public @Nullable String getFormat() {
			return format;
		}

		public void setFormat(@Nullable String format) {
			this.format = format;
		}

		public @Nullable String getDescription() {
			return description;
		}

		public void setDescription(@Nullable String description) {
			this.description = description;
		}

		public @Nullable String getPattern() {
			return pattern;
		}

		public void setPattern(@Nullable String pattern) {
			this.pattern = pattern;
		}

		public @Nullable Boolean getReadOnly() {
			return readOnly;
		}

		public void setReadOnly(@Nullable Boolean readOnly) {
			this.readOnly = readOnly;
		}

		@JsonProperty("enum")
		public @Nullable List<String> getEnumValues() {
			return enumValues;
		}

		public void setEnumValues(@Nullable List<String> enumValues) {
			this.enumValues = enumValues;
		}

		public @Nullable Map<String, OpenApiSchema> getProperties() {
			return properties;
		}

		public void setProperties(@Nullable Map<String, OpenApiSchema> properties) {
			this.properties = properties;
		}

		public @Nullable List<String> getRequired() {
			return required;
		}

		public void setRequired(@Nullable List<String> required) {
			this.required = required;
		}

		public @Nullable OpenApiSchema getItems() {
			return items;
		}

		public void setItems(@Nullable OpenApiSchema items) {
			this.items = items;
		}

		@JsonProperty("$ref")
		public @Nullable String getRef() {
			return ref;
		}

		public void setRef(@Nullable String ref) {
			this.ref = ref;
		}

		/**
		 * Creates a schema reference pointing to the given schema name.
		 */
		@JsonIgnore
		public static OpenApiSchema ref(String schemaName) {
			OpenApiSchema schema = new OpenApiSchema();
			schema.setRef("#/components/schemas/" + schemaName);
			return schema;
		}

		/**
		 * Creates a simple schema with the given type.
		 */
		@JsonIgnore
		public static OpenApiSchema ofType(String type) {
			OpenApiSchema schema = new OpenApiSchema();
			schema.setType(type);
			return schema;
		}

		/**
		 * Creates a simple schema with the given type and format.
		 */
		@JsonIgnore
		public static OpenApiSchema ofType(String type, String format) {
			OpenApiSchema schema = new OpenApiSchema();
			schema.setType(type);
			schema.setFormat(format);
			return schema;
		}
	}

	/**
	 * OpenAPI Components Object.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class OpenApiComponents {

		private final Map<String, OpenApiSchema> schemas;

		public OpenApiComponents(Map<String, OpenApiSchema> schemas) {
			this.schemas = schemas;
		}

		public Map<String, OpenApiSchema> getSchemas() {
			return schemas;
		}
	}

	/**
	 * Builder for constructing {@link OpenApiDocument} instances.
	 */
	public static class Builder {

		private String title = "API";
		private @Nullable String description;
		private final Map<String, Map<String, OpenApiOperation>> paths = new LinkedHashMap<>();
		private final Map<String, OpenApiSchema> schemas = new LinkedHashMap<>();

		public Builder title(String title) {
			this.title = title;
			return this;
		}

		public Builder description(@Nullable String description) {
			this.description = description;
			return this;
		}

		public Builder addPath(String path, String method, OpenApiOperation operation) {
			paths.computeIfAbsent(path, k -> new LinkedHashMap<>()).put(method.toLowerCase(), operation);
			return this;
		}

		public Builder addSchema(String name, OpenApiSchema schema) {
			schemas.put(name, schema);
			return this;
		}

		public OpenApiDocument build() {
			OpenApiInfo info = new OpenApiInfo(title, description, "1.0.0");
			OpenApiComponents components = schemas.isEmpty() ? null : new OpenApiComponents(schemas);
			return new OpenApiDocument(info, paths, components);
		}
	}
}
