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

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.mapping.PersistentProperty;
import org.springframework.data.mapping.context.PersistentEntities;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.core.mapping.HttpMethods;
import org.springframework.data.rest.core.mapping.ResourceMetadata;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.core.mapping.SearchResourceMappings;
import org.springframework.data.rest.core.mapping.SupportedHttpMethods;
import org.springframework.data.rest.webmvc.json.JacksonMetadata;
import org.springframework.data.rest.webmvc.mapping.Associations;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Components;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Info;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.MediaTypeObject;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Operation;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Parameter;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.PathItem;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.RequestBody;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Response;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Schema;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Server;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;

/**
 * Converter to create {@link OpenApiDocument} instances describing the resources exposed for a single
 * {@link PersistentEntity}. Mirrors {@link org.springframework.data.rest.webmvc.json.PersistentEntityToJsonSchemaConverter}
 * end-to-end: it iterates the entity's Jackson view to build {@code components.schemas}, derives {@code paths} from the
 * resource metadata (collection, item, association sub-resources and search methods) and translates Jakarta Bean
 * Validation constraints into OpenAPI schema keywords.
 * <p>
 * The Bean Validation reader is only loaded and invoked when {@code jakarta.validation} is present on the class path so
 * applications without the optional dependency keep working.
 *
 * @author Spring Data REST
 */
@SuppressWarnings("NullAway")
public class PersistentEntityToOpenApiConverter implements ConditionalGenericConverter {

	private static final String OPENAPI_VERSION = "3.0.1";
	private static final String DOCUMENT_VERSION = "1.0";
	private static final String SCHEMA_REF_PREFIX = "#/components/schemas/";
	private static final String JSON_MEDIA_TYPE = "application/json";
	private static final String URI_LIST_MEDIA_TYPE = "text/uri-list";

	private static final List<Class<?>> INTEGER_TYPES = Arrays.asList(Long.class, long.class, Integer.class, int.class,
			Short.class, short.class, Byte.class, byte.class);
	private static final List<Class<?>> FLOATING_POINT_TYPES = Arrays.asList(Double.class, double.class, Float.class,
			float.class);

	private final Set<ConvertiblePair> convertiblePairs = new HashSet<>();
	private final PersistentEntities entities;
	private final Associations associations;
	private final RepositoryRestConfiguration configuration;
	private final ObjectMapper objectMapper;
	private final @Nullable OpenApiValidationConstraintReader constraintReader;

	/**
	 * Creates a new {@link PersistentEntityToOpenApiConverter}.
	 *
	 * @param entities must not be {@literal null}.
	 * @param associations must not be {@literal null}.
	 * @param configuration must not be {@literal null}.
	 * @param objectMapper must not be {@literal null}.
	 */
	public PersistentEntityToOpenApiConverter(PersistentEntities entities, Associations associations,
			RepositoryRestConfiguration configuration, ObjectMapper objectMapper) {

		Assert.notNull(entities, "PersistentEntities must not be null");
		Assert.notNull(associations, "Associations must not be null");
		Assert.notNull(configuration, "RepositoryRestConfiguration must not be null");
		Assert.notNull(objectMapper, "ObjectMapper must not be null");

		this.entities = entities;
		this.associations = associations;
		this.configuration = configuration;
		this.objectMapper = objectMapper;
		this.constraintReader = ClassUtils.isPresent("jakarta.validation.constraints.NotNull", getClass().getClassLoader())
				? new OpenApiValidationConstraintReader()
				: null;

		for (TypeInformation<?> domainType : entities.getManagedTypes()) {
			convertiblePairs.add(new ConvertiblePair(domainType.getType(), OpenApiDocument.class));
		}
	}

	@Override
	public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
		return Class.class.isAssignableFrom(sourceType.getType())
				&& OpenApiDocument.class.isAssignableFrom(targetType.getType());
	}

	@Override
	public Set<ConvertiblePair> getConvertibleTypes() {
		return convertiblePairs;
	}

	@Override
	public OpenApiDocument convert(@Nullable Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {

		Assert.notNull(source, "Source must not be null");

		return convert((Class<?>) source);
	}

	/**
	 * Converts the given domain type into an {@link OpenApiDocument}.
	 *
	 * @param domainType must not be {@literal null}.
	 * @return
	 */
	public OpenApiDocument convert(Class<?> domainType) {

		Assert.notNull(domainType, "Domain type must not be null");

		PersistentEntity<?, ?> entity = entities.getRequiredPersistentEntity(domainType);
		ResourceMetadata metadata = associations.getMappings().getRequiredMetadataFor(domainType);

		Map<String, Schema> schemas = new LinkedHashMap<>();
		buildObjectSchema(domainType, schemas);

		Info info = new Info(domainType.getSimpleName(), DOCUMENT_VERSION);
		List<Server> servers = Collections.singletonList(new Server(getBasePath()));
		Map<String, PathItem> paths = buildPaths(entity, metadata);

		return new OpenApiDocument(OPENAPI_VERSION, info, servers, paths, new Components(schemas));
	}

	/**
	 * Builds the object {@link Schema} for the given type, registering it (and any referenced nested entity schemas) in
	 * the given map. Returns the schema key the type was registered under.
	 */
	private String buildObjectSchema(Class<?> type, Map<String, Schema> schemas) {

		String key = schemaKey(type);

		if (schemas.containsKey(key)) {
			return key;
		}

		Schema object = Schema.ofType("object");
		object.properties = new LinkedHashMap<>();
		schemas.put(key, object); // register early to break reference cycles

		Optional<? extends PersistentEntity<?, ?>> candidate = entities.getPersistentEntity(type);

		if (candidate.isEmpty()) {
			return key;
		}

		PersistentEntity<?, ?> entity = candidate.get();
		JacksonMetadata jackson = new JacksonMetadata(objectMapper, type);

		for (BeanPropertyDefinition definition : jackson) {

			PersistentProperty<?> property = entity.getPersistentProperty(definition.getInternalName());

			if (property != null) {

				if (property.isIdProperty() && !configuration.isIdExposedFor(type)) {
					continue;
				}

				if (property.isVersionProperty()) {
					continue;
				}

				if (!definition.couldSerialize()) {
					continue;
				}
			}

			if (definition.getPrimaryMember() == null) {
				continue;
			}

			String name = definition.getName();
			Schema propertySchema = toPropertySchema(property, definition, schemas);

			if (property == null || !property.isWritable() || jackson.isReadOnly(property)) {
				propertySchema.readOnly = true;
			}

			object.properties.put(name, propertySchema);

			if (constraintReader != null) {
				constraintReader.apply(definition, propertySchema, object, name);
			}
		}

		return key;
	}

	private Schema toPropertySchema(@Nullable PersistentProperty<?> property, BeanPropertyDefinition definition,
			Map<String, Schema> schemas) {

		if (property != null && associations.isLinkableAssociation(property)) {

			Schema schema = Schema.ofType("string");
			schema.format = "uri";
			return schema;
		}

		if (property != null && property.isEntity() && !configuration.isLookupType(property.getActualType())) {

			String reference = SCHEMA_REF_PREFIX + buildObjectSchema(property.getActualType(), schemas);

			if (property.isCollectionLike()) {

				Schema schema = Schema.ofType("array");
				schema.items = Schema.reference(reference);
				return schema;
			}

			return Schema.reference(reference);
		}

		TypeInformation<?> typeInformation = property != null //
				? property.getTypeInformation() //
				: TypeInformation.of(definition.getPrimaryMember().getRawType());

		Schema schema = new Schema();
		applyType(schema, typeInformation);
		return schema;
	}

	private void applyType(Schema schema, TypeInformation<?> type) {

		Class<?> raw = type.getType();

		if (type.isCollectionLike()) {

			schema.type = "array";

			TypeInformation<?> componentType = type.getActualType();
			Schema items = new Schema();

			if (componentType != null && !componentType.equals(type)) {
				applyType(items, componentType);
			} else {
				items.type = "string";
			}

			schema.items = items;

			if (Set.class.isAssignableFrom(raw)) {
				schema.uniqueItems = true;
			}

			return;
		}

		if (Boolean.class.equals(raw) || boolean.class.equals(raw)) {
			schema.type = "boolean";
		} else if (raw.isEnum()) {

			schema.type = "string";

			List<String> values = new ArrayList<>();
			for (Object value : raw.getEnumConstants()) {
				values.add(value.toString());
			}
			schema.enumValues = values;

		} else if (String.class.equals(raw) || Character.class.equals(raw) || char.class.equals(raw)) {
			schema.type = "string";
		} else if (isDate(raw)) {
			schema.type = "string";
			schema.format = "date-time";
		} else if (INTEGER_TYPES.contains(raw)) {
			schema.type = "integer";
		} else if (FLOATING_POINT_TYPES.contains(raw) || Number.class.isAssignableFrom(raw)) {
			schema.type = "number";
		} else {
			schema.type = "object";
		}
	}

	private Map<String, PathItem> buildPaths(PersistentEntity<?, ?> entity, ResourceMetadata metadata) {

		Map<String, PathItem> paths = new LinkedHashMap<>();

		String collectionPath = metadata.getPath().toString();
		String itemPath = collectionPath + "/{id}";
		String reference = SCHEMA_REF_PREFIX + schemaKey(entity.getType());
		SupportedHttpMethods supported = metadata.getSupportedHttpMethods();

		addCollectionPath(paths, collectionPath, supported.getMethodsFor(ResourceType.COLLECTION), reference);
		addItemPath(paths, itemPath, supported.getMethodsFor(ResourceType.ITEM), reference);
		addAssociationPaths(paths, entity, metadata, itemPath, supported);
		addSearchPaths(paths, collectionPath, metadata.getSearchResourceMappings());

		return paths;
	}

	private void addCollectionPath(Map<String, PathItem> paths, String path, HttpMethods methods, String reference) {

		PathItem item = new PathItem();

		if (methods.contains(HttpMethod.GET)) {
			Operation get = operation("Retrieve collection", pagingParameters(), null, "200", okResponse(arraySchema(reference)));
			item.get = get;
		}

		if (methods.contains(HttpMethod.POST)) {
			item.post = operation("Create resource", new ArrayList<>(), jsonBody(reference, true), "201",
					new Response("Created", null));
		}

		if (hasOperation(item)) {
			paths.put(path, item);
		}
	}

	private void addItemPath(Map<String, PathItem> paths, String path, HttpMethods methods, String reference) {

		PathItem item = new PathItem();

		if (methods.contains(HttpMethod.GET)) {
			item.get = operation("Retrieve resource", idParameters(), null, "200", okResponse(Schema.reference(reference)));
		}

		if (methods.contains(HttpMethod.PUT)) {
			item.put = operation("Replace resource", idParameters(), jsonBody(reference, true), "200",
					okResponse(Schema.reference(reference)));
		}

		if (methods.contains(HttpMethod.PATCH)) {
			item.patch = operation("Patch resource", idParameters(), jsonBody(reference, false), "200",
					okResponse(Schema.reference(reference)));
		}

		if (methods.contains(HttpMethod.DELETE)) {
			item.delete = operation("Delete resource", idParameters(), null, "204", new Response("No Content", null));
		}

		if (hasOperation(item)) {
			paths.put(path, item);
		}
	}

	private void addAssociationPaths(Map<String, PathItem> paths, PersistentEntity<?, ?> entity,
			ResourceMetadata metadata, String itemPath, SupportedHttpMethods supported) {

		JacksonMetadata jackson = new JacksonMetadata(objectMapper, entity.getType());

		for (BeanPropertyDefinition definition : jackson) {

			PersistentProperty<?> property = entity.getPersistentProperty(definition.getInternalName());

			if (property == null || !associations.isLinkableAssociation(property)) {
				continue;
			}

			String associationPath = itemPath + metadata.getMappingFor(property).getPath().toString();
			HttpMethods methods = supported.getMethodsFor(property);

			PathItem association = new PathItem();

			if (methods.contains(HttpMethod.GET)) {
				association.get = operation("Retrieve association", idParameters(), null, "200", new Response("OK", null));
			}

			if (methods.contains(HttpMethod.PUT)) {
				association.put = operation("Bind association", idParameters(), uriListBody(true), "204",
						new Response("No Content", null));
			}

			if (methods.contains(HttpMethod.POST)) {
				association.post = operation("Add to association", idParameters(), uriListBody(true), "204",
						new Response("No Content", null));
			}

			if (methods.contains(HttpMethod.PATCH)) {
				association.patch = operation("Patch association", idParameters(), uriListBody(false), "204",
						new Response("No Content", null));
			}

			if (methods.contains(HttpMethod.DELETE)) {
				association.delete = operation("Remove association", idParameters(), null, "204",
						new Response("No Content", null));
			}

			if (hasOperation(association)) {
				paths.put(associationPath, association);
			}

			if (property.isCollectionLike()) {

				PathItem associationItem = new PathItem();

				if (methods.contains(HttpMethod.GET)) {
					associationItem.get = operation("Retrieve associated resource", associationItemParameters(), null, "200",
							new Response("OK", null));
				}

				if (methods.contains(HttpMethod.DELETE)) {
					associationItem.delete = operation("Remove associated resource", associationItemParameters(), null, "204",
							new Response("No Content", null));
				}

				if (hasOperation(associationItem)) {
					paths.put(associationPath + "/{propertyId}", associationItem);
				}
			}
		}
	}

	private void addSearchPaths(Map<String, PathItem> paths, String collectionPath, SearchResourceMappings mappings) {

		if (!mappings.isExported()) {
			return;
		}

		String searchBase = collectionPath + mappings.getPath().toString();

		mappings.getExportedMappings().forEach(mapping -> {

			Operation get = new Operation();
			get.summary = "Search: " + mapping.getMethod().getName();
			get.operationId = mapping.getMethod().getName();

			for (String parameterName : mapping.getParametersMetadata().getParameterNames()) {
				get.parameters.add(new Parameter(parameterName, "query", false, Schema.ofType("string")));
			}

			if (mapping.isSortableResource()) {
				get.parameters.addAll(pagingParameters());
			}

			get.responses.put("200", new Response("OK", null));

			PathItem item = new PathItem();
			item.get = get;
			paths.put(searchBase + mapping.getPath().toString(), item);
		});
	}

	private String getBasePath() {

		URI basePath = configuration.getBasePath();
		String value = basePath == null ? "" : basePath.toString();

		return StringUtils.hasText(value) ? value : "/";
	}

	private static String schemaKey(Class<?> type) {
		return StringUtils.uncapitalize(type.getSimpleName());
	}

	private static boolean isDate(Class<?> type) {

		if (java.util.Date.class.isAssignableFrom(type) || java.util.Calendar.class.isAssignableFrom(type)) {
			return true;
		}

		for (String datePackage : Arrays.asList("java.time", "org.threeten.bp", "org.joda.time")) {
			if (type.getName().startsWith(datePackage)) {
				return true;
			}
		}

		return false;
	}

	private static Operation operation(String summary, List<Parameter> parameters, @Nullable RequestBody body,
			String status, Response response) {

		Operation operation = new Operation();
		operation.summary = summary;
		operation.parameters.addAll(parameters);
		operation.requestBody = body;
		operation.responses.put(status, response);

		return operation;
	}

	private static boolean hasOperation(PathItem item) {
		return item.get != null || item.put != null || item.post != null || item.patch != null || item.delete != null;
	}

	private static List<Parameter> idParameters() {
		return new ArrayList<>(Collections.singletonList(pathParameter("id")));
	}

	private static List<Parameter> associationItemParameters() {
		return new ArrayList<>(Arrays.asList(pathParameter("id"), pathParameter("propertyId")));
	}

	private static Parameter pathParameter(String name) {
		return new Parameter(name, "path", true, Schema.ofType("string"));
	}

	private static List<Parameter> pagingParameters() {

		List<Parameter> parameters = new ArrayList<>();
		parameters.add(new Parameter("page", "query", false, Schema.ofType("integer")));
		parameters.add(new Parameter("size", "query", false, Schema.ofType("integer")));
		parameters.add(new Parameter("sort", "query", false, Schema.ofType("string")));

		return parameters;
	}

	private static Schema arraySchema(String reference) {

		Schema schema = Schema.ofType("array");
		schema.items = Schema.reference(reference);

		return schema;
	}

	private static RequestBody jsonBody(String reference, boolean required) {
		return new RequestBody(content(JSON_MEDIA_TYPE, Schema.reference(reference)), required);
	}

	private static RequestBody uriListBody(boolean required) {
		return new RequestBody(content(URI_LIST_MEDIA_TYPE, Schema.ofType("string")), required);
	}

	private static Response okResponse(Schema schema) {
		return new Response("OK", content(JSON_MEDIA_TYPE, schema));
	}

	private static Map<String, MediaTypeObject> content(String mediaType, Schema schema) {

		Map<String, MediaTypeObject> content = new LinkedHashMap<>();
		content.put(mediaType, new MediaTypeObject(schema));

		return content;
	}
}
