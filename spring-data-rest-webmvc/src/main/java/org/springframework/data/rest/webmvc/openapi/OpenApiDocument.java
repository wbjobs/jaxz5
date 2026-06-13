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
package org.springframework.data.rest.webmvc.openapi;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Model class to render an <a href="https://spec.openapis.org/oas/v3.0.1">OpenAPI 3.0</a> document for a single
 * repository resource. Designed to be serialized by a stock Jackson JSON message converter for the
 * {@code application/vnd.oai.openapi+json} media type, mirroring how
 * {@link org.springframework.data.rest.webmvc.json.JsonSchema} is rendered for {@code application/schema+json}.
 *
 * @author Spring Data REST
 */
@JsonInclude(Include.NON_EMPTY)
public class OpenApiDocument {

	private final String openapi;
	private final Info info;
	private final List<Server> servers;
	private final Map<String, PathItem> paths;
	private final Components components;

	public OpenApiDocument(String openapi, Info info, List<Server> servers, Map<String, PathItem> paths,
			Components components) {

		this.openapi = openapi;
		this.info = info;
		this.servers = servers;
		this.paths = paths;
		this.components = components;
	}

	public String getOpenapi() {
		return openapi;
	}

	public Info getInfo() {
		return info;
	}

	public List<Server> getServers() {
		return servers;
	}

	public Map<String, PathItem> getPaths() {
		return paths;
	}

	public Components getComponents() {
		return components;
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Info {

		private final String title;
		private final String version;

		public Info(String title, String version) {
			this.title = title;
			this.version = version;
		}

		public String getTitle() {
			return title;
		}

		public String getVersion() {
			return version;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Server {

		private final String url;

		public Server(String url) {
			this.url = url;
		}

		public String getUrl() {
			return url;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class PathItem {

		public @Nullable Operation get;
		public @Nullable Operation put;
		public @Nullable Operation post;
		public @Nullable Operation patch;
		public @Nullable Operation delete;

		public Operation getGet() {
			return get;
		}

		public Operation getPut() {
			return put;
		}

		public Operation getPost() {
			return post;
		}

		public Operation getPatch() {
			return patch;
		}

		public Operation getDelete() {
			return delete;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Operation {

		public @Nullable String summary;
		public @Nullable String operationId;
		public List<Parameter> parameters = new ArrayList<>();
		public @Nullable RequestBody requestBody;
		public Map<String, Response> responses = new LinkedHashMap<>();

		public @Nullable String getSummary() {
			return summary;
		}

		public @Nullable String getOperationId() {
			return operationId;
		}

		public List<Parameter> getParameters() {
			return parameters;
		}

		public @Nullable RequestBody getRequestBody() {
			return requestBody;
		}

		public Map<String, Response> getResponses() {
			return responses;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Parameter {

		private final String name;
		private final String in;
		private final boolean required;
		private final Schema schema;

		public Parameter(String name, String in, boolean required, Schema schema) {
			this.name = name;
			this.in = in;
			this.required = required;
			this.schema = schema;
		}

		public String getName() {
			return name;
		}

		public String getIn() {
			return in;
		}

		public boolean isRequired() {
			return required;
		}

		public Schema getSchema() {
			return schema;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class RequestBody {

		private final Map<String, MediaTypeObject> content;
		private final boolean required;

		public RequestBody(Map<String, MediaTypeObject> content, boolean required) {
			this.content = content;
			this.required = required;
		}

		public Map<String, MediaTypeObject> getContent() {
			return content;
		}

		public boolean isRequired() {
			return required;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Response {

		private final String description;
		private final Map<String, MediaTypeObject> content;

		public Response(String description, @Nullable Map<String, MediaTypeObject> content) {
			this.description = description;
			this.content = content;
		}

		public String getDescription() {
			return description;
		}

		public @Nullable Map<String, MediaTypeObject> getContent() {
			return content;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class MediaTypeObject {

		private final Schema schema;

		public MediaTypeObject(Schema schema) {
			this.schema = schema;
		}

		public Schema getSchema() {
			return schema;
		}
	}

	@JsonInclude(Include.NON_EMPTY)
	public static class Components {

		private final Map<String, Schema> schemas;

		public Components(Map<String, Schema> schemas) {
			this.schemas = schemas;
		}

		public Map<String, Schema> getSchemas() {
			return schemas;
		}
	}

	/**
	 * A reusable OpenAPI {@code Schema} object. Plain mutable POJO so the converter and the validation-constraint reader
	 * can incrementally populate keywords. Only non-empty keywords are rendered.
	 */
	@JsonInclude(Include.NON_EMPTY)
	public static class Schema {

		public @Nullable String type;
		public @Nullable String format;
		public @Nullable String title;
		public @Nullable String description;
		public @Nullable Schema items;

		@JsonProperty("$ref")//
		public @Nullable String ref;

		@JsonProperty("enum")//
		public @Nullable List<String> enumValues;

		public @Nullable Map<String, Schema> properties;
		public @Nullable List<String> required;

		public @Nullable Integer minLength;
		public @Nullable Integer maxLength;
		public @Nullable Integer minItems;
		public @Nullable Integer maxItems;
		public @Nullable BigDecimal minimum;
		public @Nullable BigDecimal maximum;
		public @Nullable String pattern;
		public @Nullable Boolean uniqueItems;
		public @Nullable Boolean readOnly;

		public static Schema ofType(String type) {
			Schema schema = new Schema();
			schema.type = type;
			return schema;
		}

		public static Schema reference(String ref) {
			Schema schema = new Schema();
			schema.ref = ref;
			return schema;
		}
	}
}
