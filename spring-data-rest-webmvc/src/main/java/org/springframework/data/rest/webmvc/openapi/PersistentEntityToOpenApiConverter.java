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

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import org.springframework.context.NoSuchMessageException;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.mapping.Association;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.mapping.PersistentProperty;
import org.springframework.data.mapping.SimpleAssociationHandler;
import org.springframework.data.mapping.context.PersistentEntities;
import org.springframework.data.repository.core.RepositoryInformation;
import org.springframework.data.repository.support.Repositories;
import org.springframework.data.rest.core.config.JsonSchemaFormat;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.core.mapping.MethodResourceMapping;
import org.springframework.data.rest.core.mapping.ParameterMetadata;
import org.springframework.data.rest.core.mapping.ResourceDescription;
import org.springframework.data.rest.core.mapping.ResourceMapping;
import org.springframework.data.rest.core.mapping.ResourceMetadata;
import org.springframework.data.rest.core.mapping.ResourceType;
import org.springframework.data.rest.core.mapping.SupportedHttpMethods;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.data.rest.webmvc.json.EnumTranslator;
import org.springframework.data.rest.webmvc.json.JacksonMetadata;
import org.springframework.data.rest.webmvc.mapping.Associations;
import org.springframework.hateoas.mediatype.MessageResolver;
import org.springframework.hateoas.server.EntityLinks;
import org.springframework.http.HttpMethod;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * Converter to create an {@link OpenApiDocument} from a {@link RootResourceInformation}.
 * <p>
 * Converts domain type fields, associations, and validation constraints into OpenAPI paths, schemas, and parameters.
 * Covers GET/POST/PUT/PATCH/DELETE operations, association sub-resources, and search methods.
 *
 * @author Spring Data REST
 */
@SuppressWarnings("NullAway")
public class PersistentEntityToOpenApiConverter {

	private static final List<HttpMethod> UNDOCUMENTED_METHODS = Arrays.asList(HttpMethod.OPTIONS, HttpMethod.HEAD);

	private final Associations associations;
	private final Repositories repositories;
	private final PersistentEntities persistentEntities;
	private final EntityLinks entityLinks;
	private final MessageResolver resolver;
	private final RepositoryRestConfiguration configuration;
	private final ObjectMapper mapper;
	private final EnumTranslator translator;

	/**
	 * Creates a new {@link PersistentEntityToOpenApiConverter}.
	 *
	 * @param associations must not be {@literal null}.
	 * @param repositories must not be {@literal null}.
	 * @param persistentEntities must not be {@literal null}.
	 * @param entityLinks must not be {@literal null}.
	 * @param resolver must not be {@literal null}.
	 * @param configuration must not be {@literal null}.
	 * @param mapper must not be {@literal null}.
	 * @param translator must not be {@literal null}.
	 */
	public PersistentEntityToOpenApiConverter(Associations associations, Repositories repositories,
			PersistentEntities persistentEntities, EntityLinks entityLinks, MessageResolver resolver,
			RepositoryRestConfiguration configuration, ObjectMapper mapper, EnumTranslator translator) {

		Assert.notNull(associations, "Associations must not be null");
		Assert.notNull(repositories, "Repositories must not be null");
		Assert.notNull(persistentEntities, "PersistentEntities must not be null");
		Assert.notNull(entityLinks, "EntityLinks must not be null");
		Assert.notNull(resolver, "MessageResolver must not be null");
		Assert.notNull(configuration, "RepositoryRestConfiguration must not be null");
		Assert.notNull(mapper, "ObjectMapper must not be null");
		Assert.notNull(translator, "EnumTranslator must not be null");

		this.associations = associations;
		this.repositories = repositories;
		this.persistentEntities = persistentEntities;
		this.entityLinks = entityLinks;
		this.resolver = resolver;
		this.configuration = configuration;
		this.mapper = mapper;
		this.translator = translator;
	}

	/**
	 * Converts the given {@link RootResourceInformation} into an {@link OpenApiDocument}.
	 *
	 * @param resourceInformation must not be {@literal null}.
	 * @return never {@literal null}.
	 */
	public OpenApiDocument convert(RootResourceInformation resourceInformation) {

		Class<?> type = resourceInformation.getDomainType();
		PersistentEntity<?, ?> entity = resourceInformation.getPersistentEntity();
		ResourceMetadata metadata = associations.getMetadataFor(type);
		SupportedHttpMethods supportedHttpMethods = resourceInformation.getSupportedMethods();

		OpenApiDocument.Builder builder = new OpenApiDocument.Builder();

		String title = resolveTitle(type);
		builder.title(title);
		builder.description(resolveDescription(metadata.getItemResourceDescription()));

		// Build entity schema → components/schemas
		String schemaName = schemaName(type);
		OpenApiDocument.OpenApiSchema entitySchema = buildEntitySchema(type, metadata, entity);
		builder.addSchema(schemaName, entitySchema);

		// Build CRUD paths
		String collectionPath = "/" + metadata.getPath();
		String itemPath = collectionPath + "/{id}";

		buildCollectionOperations(collectionPath, metadata, type, schemaName, supportedHttpMethods, builder);
		buildItemOperations(itemPath, metadata, type, schemaName, supportedHttpMethods, builder);

		// Build association paths
		buildAssociationPaths(entity, metadata, itemPath, builder);

		// Build search method paths
		buildSearchPaths(entity, metadata, schemaName, builder);

		return builder.build();
	}

	/**
	 * Builds the OpenAPI schema for the given entity type.
	 */
	private OpenApiDocument.OpenApiSchema buildEntitySchema(Class<?> type, ResourceMetadata metadata,
			PersistentEntity<?, ?> entity) {

		JacksonMetadata jackson = new JacksonMetadata(mapper, type);
		Map<String, OpenApiDocument.OpenApiSchema> properties = new LinkedHashMap<>();
		List<String> requiredProps = new ArrayList<>();

		for (BeanPropertyDefinition definition : jackson) {

			Optional<? extends PersistentProperty<?>> prop = Optional
					.ofNullable(entity.getPersistentProperty(definition.getInternalName()));

			// Skip rules matching PersistentEntityToJsonSchemaConverter
			if (prop.isPresent()) {

				PersistentProperty<?> p = prop.get();

				if (p.isIdProperty() && !configuration.isIdExposedFor(type)) {
					continue;
				}

				if (p.isVersionProperty()) {
					continue;
				}

				if (!definition.couldSerialize()) {
					continue;
				}
			}

			if (definition.getPrimaryMember() == null) {
				continue;
			}

			String propName = definition.getName();
			OpenApiDocument.OpenApiSchema propSchema = buildPropertySchema(prop, definition, jackson, metadata, type);
			properties.put(propName, propSchema);

			if (definition.isRequired()) {
				requiredProps.add(propName);
			}
		}

		OpenApiDocument.OpenApiSchema schema = new OpenApiDocument.OpenApiSchema();
		schema.setType("object");
		schema.setProperties(properties);

		if (!requiredProps.isEmpty()) {
			schema.setRequired(requiredProps);
		}

		return schema;
	}

	/**
	 * Builds an OpenAPI schema for a single property.
	 */
	private OpenApiDocument.OpenApiSchema buildPropertySchema(
			Optional<? extends PersistentProperty<?>> prop,
			BeanPropertyDefinition definition,
			JacksonMetadata jackson,
			ResourceMetadata metadata,
			Class<?> ownerType) {

		TypeInformation<?> propertyType = prop.map(it -> (TypeInformation<?>) it.getTypeInformation())
				.orElseGet(() -> TypeInformation.of(definition.getPrimaryMember().getRawType()));

		Class<?> rawPropertyType = propertyType.getType();

		OpenApiDocument.OpenApiSchema schema = new OpenApiDocument.OpenApiSchema();

		// 1. Check registered JsonSchemaFormat
		JsonSchemaFormat format = configuration.getMetadataConfiguration().getSchemaFormatFor(rawPropertyType);

		if (format != null) {
			schema.setType("string");
			schema.setFormat(format.toString());
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 2. Check registered patterns
		java.util.regex.Pattern pattern = configuration.getMetadataConfiguration().getPatternFor(rawPropertyType);

		if (pattern != null) {
			schema.setType("string");
			schema.setPattern(pattern.toString());
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 3. Enum types
		if (rawPropertyType.isEnum()) {
			schema.setType("string");
			List<String> values = new ArrayList<>();

			for (Object value : rawPropertyType.getEnumConstants()) {
				values.add(value.toString());
			}

			schema.setEnumValues(values);
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 4. Collection-like types
		if (propertyType.isCollectionLike()) {
			schema.setType("array");
			schema.setItems(mapBasicType(propertyType.getActualType()));
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 5. Linkable associations
		if (prop.isPresent() && associations.isLinkableAssociation(prop.get())) {
			schema.setType("string");
			schema.setFormat("uri");
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 6. Date types
		if (isDate(propertyType)) {
			schema.setType("string");
			schema.setFormat("date-time");
			applyDescriptionAndReadOnly(schema, prop, jackson, metadata);
			return schema;
		}

		// 7. Basic type mapping
		mapBasicType(rawPropertyType, schema);
		applyDescriptionAndReadOnly(schema, prop, jackson, metadata);

		return schema;
	}

	private void applyDescriptionAndReadOnly(OpenApiDocument.OpenApiSchema schema,
			Optional<? extends PersistentProperty<?>> prop,
			JacksonMetadata jackson,
			ResourceMetadata metadata) {

		if (prop.isPresent()) {
			PersistentProperty<?> property = prop.get();
			ResourceMapping mapping = metadata.getMappingFor(property);
			String description = resolveDescription(mapping.getDescription());
			schema.setDescription(description);

			if (!property.isWritable() || jackson.isReadOnly(property)) {
				schema.setReadOnly(true);
			}
		}
	}

	/**
	 * Maps a Java type to an OpenAPI type/format pair.
	 */
	private void mapBasicType(Class<?> type, OpenApiDocument.OpenApiSchema schema) {

		if (String.class.equals(type)) {
			schema.setType("string");
		} else if (Boolean.class.equals(type) || boolean.class.equals(type)) {
			schema.setType("boolean");
		} else if (Long.class.equals(type) || long.class.equals(type)) {
			schema.setType("integer");
			schema.setFormat("int64");
		} else if (Integer.class.equals(type) || int.class.equals(type)) {
			schema.setType("integer");
			schema.setFormat("int32");
		} else if (Short.class.equals(type) || short.class.equals(type)) {
			schema.setType("integer");
			schema.setFormat("int32");
		} else if (Number.class.isAssignableFrom(type)) {
			schema.setType("number");
		} else {
			schema.setType("object");
		}
	}

	/**
	 * Creates a basic type schema (for use in array items etc.).
	 */
	private OpenApiDocument.OpenApiSchema mapBasicType(@Nullable TypeInformation<?> typeInfo) {

		if (typeInfo == null) {
			return OpenApiDocument.OpenApiSchema.ofType("object");
		}

		Class<?> type = typeInfo.getType();

		if (String.class.equals(type)) {
			return OpenApiDocument.OpenApiSchema.ofType("string");
		} else if (Boolean.class.equals(type) || boolean.class.equals(type)) {
			return OpenApiDocument.OpenApiSchema.ofType("boolean");
		} else if (Long.class.equals(type) || long.class.equals(type)) {
			return OpenApiDocument.OpenApiSchema.ofType("integer", "int64");
		} else if (Integer.class.equals(type) || int.class.equals(type)) {
			return OpenApiDocument.OpenApiSchema.ofType("integer", "int32");
		} else if (Number.class.isAssignableFrom(type)) {
			return OpenApiDocument.OpenApiSchema.ofType("number");
		}

		return OpenApiDocument.OpenApiSchema.ofType("object");
	}

	// ---- CRUD Operations ----

	private void buildCollectionOperations(String path, ResourceMetadata metadata, Class<?> type,
			String schemaName, SupportedHttpMethods supportedMethods, OpenApiDocument.Builder builder) {

		for (HttpMethod method : supportedMethods.getMethodsFor(ResourceType.COLLECTION)) {

			if (UNDOCUMENTED_METHODS.contains(method)) {
				continue;
			}

			if (HttpMethod.GET.equals(method)) {

				List<OpenApiDocument.OpenApiParameter> parameters = new ArrayList<>();

				// Pagination parameters
				RepositoryInformation info = repositories.getRequiredRepositoryInformation(type);

				if (info.isPagingRepository()) {
					parameters.add(pageParam());
					parameters.add(sizeParam());
				}

				OpenApiDocument.OpenApiResponse response = arrayResponse(schemaName);
				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("200", response);

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"list-" + metadata.getRel().value(),
						"List all " + metadata.getRel().value(),
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, null, responses);

				builder.addPath(path, "get", op);

			} else if (HttpMethod.POST.equals(method)) {

				OpenApiDocument.OpenApiRequestBody body = requestBody(schemaName);
				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("201", new OpenApiDocument.OpenApiResponse("Created", null));

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"create-" + metadata.getItemResourceRel().value(),
						"Create a new " + metadata.getItemResourceRel().value(),
						null,
						Collections.singletonList(metadata.getRel().value()),
						Collections.emptyList(), body, responses);

				builder.addPath(path, "post", op);
			}
		}
	}

	private void buildItemOperations(String path, ResourceMetadata metadata, Class<?> type,
			String schemaName, SupportedHttpMethods supportedMethods, OpenApiDocument.Builder builder) {

		for (HttpMethod method : supportedMethods.getMethodsFor(ResourceType.ITEM)) {

			if (UNDOCUMENTED_METHODS.contains(method)) {
				continue;
			}

			List<OpenApiDocument.OpenApiParameter> parameters = new ArrayList<>();
			parameters.add(idPathParameter());

			if (HttpMethod.GET.equals(method)) {

				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("200", schemaResponse(schemaName));

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"get-" + metadata.getItemResourceRel().value(),
						"Get a " + metadata.getItemResourceRel().value() + " by ID",
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, null, responses);

				builder.addPath(path, "get", op);

			} else if (HttpMethod.PUT.equals(method)) {

				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("200", schemaResponse(schemaName));

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"update-" + metadata.getItemResourceRel().value(),
						"Update a " + metadata.getItemResourceRel().value(),
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, requestBody(schemaName), responses);

				builder.addPath(path, "put", op);

			} else if (HttpMethod.PATCH.equals(method)) {

				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("200", schemaResponse(schemaName));

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"patch-" + metadata.getItemResourceRel().value(),
						"Partially update a " + metadata.getItemResourceRel().value(),
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, requestBody(schemaName), responses);

				builder.addPath(path, "patch", op);

			} else if (HttpMethod.DELETE.equals(method)) {

				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
				responses.put("204", new OpenApiDocument.OpenApiResponse("No Content", null));

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"delete-" + metadata.getItemResourceRel().value(),
						"Delete a " + metadata.getItemResourceRel().value(),
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, null, responses);

				builder.addPath(path, "delete", op);
			}
		}
	}

	// ---- Association Paths ----

	private void buildAssociationPaths(PersistentEntity<?, ?> entity, ResourceMetadata metadata,
			String itemPath, OpenApiDocument.Builder builder) {

		JacksonMetadata jackson = new JacksonMetadata(mapper, entity.getType());

		entity.doWithAssociations(new SimpleAssociationHandler() {

			@Override
			public void doWithAssociation(Association<? extends PersistentProperty<?>> association) {

				PersistentProperty<?> property = association.getInverse();

				if (!jackson.isExported(property) || !associations.isLinkableAssociation(property)) {
					return;
				}

				ResourceMapping mapping = metadata.getMappingFor(property);
				String assocPath = itemPath + "/" + mapping.getPath();

				List<OpenApiDocument.OpenApiParameter> parameters = new ArrayList<>();
				parameters.add(idPathParameter());

				Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();

				ResourceMetadata targetMeta = associations.getMetadataFor(property.getActualType());
				if (targetMeta != null) {
					String targetSchemaName = schemaName(targetMeta.getDomainType());
					responses.put("200", schemaResponse(targetSchemaName));
				} else {
					responses.put("200", new OpenApiDocument.OpenApiResponse("Success", null));
				}

				OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
						"get-" + mapping.getRel().value(),
						"Get " + mapping.getRel().value() + " association",
						null,
						Collections.singletonList(metadata.getRel().value()),
						parameters, null, responses);

				builder.addPath(assocPath, "get", op);

				// Writable associations also support PUT, PATCH, DELETE
				SupportedHttpMethods supportedMethods = metadata.getSupportedHttpMethods();
				org.springframework.data.rest.core.mapping.HttpMethods assocMethods = supportedMethods
						.getMethodsFor(property);

				if (assocMethods.contains(HttpMethod.PUT)) {

					Map<String, OpenApiDocument.OpenApiResponse> putResponses = new LinkedHashMap<>();
					putResponses.put("204", new OpenApiDocument.OpenApiResponse("No Content", null));

					OpenApiDocument.OpenApiOperation putOp = new OpenApiDocument.OpenApiOperation(
							"update-" + mapping.getRel().value(),
							"Update " + mapping.getRel().value() + " association",
							null,
							Collections.singletonList(metadata.getRel().value()),
							parameters, null, putResponses);

					builder.addPath(assocPath, "put", putOp);
				}

				if (assocMethods.contains(HttpMethod.PATCH)) {

					Map<String, OpenApiDocument.OpenApiResponse> patchResponses = new LinkedHashMap<>();
					patchResponses.put("204", new OpenApiDocument.OpenApiResponse("No Content", null));

					OpenApiDocument.OpenApiOperation patchOp = new OpenApiDocument.OpenApiOperation(
							"patch-" + mapping.getRel().value(),
							"Partially update " + mapping.getRel().value() + " association",
							null,
							Collections.singletonList(metadata.getRel().value()),
							parameters, null, patchResponses);

					builder.addPath(assocPath, "patch", patchOp);
				}

				if (assocMethods.contains(HttpMethod.DELETE)) {

					Map<String, OpenApiDocument.OpenApiResponse> deleteResponses = new LinkedHashMap<>();
					deleteResponses.put("204", new OpenApiDocument.OpenApiResponse("No Content", null));

					OpenApiDocument.OpenApiOperation deleteOp = new OpenApiDocument.OpenApiOperation(
							"delete-" + mapping.getRel().value(),
							"Delete " + mapping.getRel().value() + " association",
							null,
							Collections.singletonList(metadata.getRel().value()),
							parameters, null, deleteResponses);

					builder.addPath(assocPath, "delete", deleteOp);
				}
			}
		});
	}

	// ---- Search Method Paths ----

	private void buildSearchPaths(PersistentEntity<?, ?> entity, ResourceMetadata metadata,
			String schemaName, OpenApiDocument.Builder builder) {

		String searchBasePath = "/" + metadata.getPath() + "/search";

		for (MethodResourceMapping methodMapping : metadata.getSearchResourceMappings()) {

			String searchPath = searchBasePath + "/" + methodMapping.getPath();
			List<OpenApiDocument.OpenApiParameter> parameters = new ArrayList<>();

			for (ParameterMetadata paramMeta : methodMapping.getParametersMetadata()) {
				OpenApiDocument.OpenApiSchema paramSchema = new OpenApiDocument.OpenApiSchema();
				paramSchema.setType("string");

				parameters.add(new OpenApiDocument.OpenApiParameter(
						paramMeta.getName(), "query",
						resolveDescription(paramMeta.getDescription()),
						true, paramSchema));
			}

			if (methodMapping.isSortableResource()) {
				parameters.add(sortParam());
			}

			Map<String, OpenApiDocument.OpenApiResponse> responses = new LinkedHashMap<>();
			responses.put("200", schemaResponse(schemaName));

			OpenApiDocument.OpenApiOperation op = new OpenApiDocument.OpenApiOperation(
					"search-" + methodMapping.getRel().value(),
					"Search by " + methodMapping.getRel().value(),
					null,
					Collections.singletonList(metadata.getRel().value()),
					parameters, null, responses);

			builder.addPath(searchPath, "get", op);
		}
	}

	// ---- Helper Methods ----

	private static String schemaName(Class<?> type) {
		return StringUtils.uncapitalize(type.getSimpleName());
	}

	private OpenApiDocument.OpenApiResponse schemaResponse(String schemaName) {

		OpenApiDocument.OpenApiSchema refSchema = OpenApiDocument.OpenApiSchema.ref(schemaName);
		Map<String, OpenApiDocument.OpenApiMediaType> content = new LinkedHashMap<>();
		content.put("application/json", new OpenApiDocument.OpenApiMediaType(refSchema));

		return new OpenApiDocument.OpenApiResponse("Success", content);
	}

	private OpenApiDocument.OpenApiResponse arrayResponse(String schemaName) {

		OpenApiDocument.OpenApiSchema arraySchema = new OpenApiDocument.OpenApiSchema();
		arraySchema.setType("array");
		arraySchema.setItems(OpenApiDocument.OpenApiSchema.ref(schemaName));

		Map<String, OpenApiDocument.OpenApiMediaType> content = new LinkedHashMap<>();
		content.put("application/json", new OpenApiDocument.OpenApiMediaType(arraySchema));

		return new OpenApiDocument.OpenApiResponse("Success", content);
	}

	private OpenApiDocument.OpenApiRequestBody requestBody(String schemaName) {

		OpenApiDocument.OpenApiSchema refSchema = OpenApiDocument.OpenApiSchema.ref(schemaName);
		Map<String, OpenApiDocument.OpenApiMediaType> content = new LinkedHashMap<>();
		content.put("application/json", new OpenApiDocument.OpenApiMediaType(refSchema));

		return new OpenApiDocument.OpenApiRequestBody(null, true, content);
	}

	private OpenApiDocument.OpenApiParameter idPathParameter() {
		return new OpenApiDocument.OpenApiParameter("id", "path", "Entity identifier", true,
				OpenApiDocument.OpenApiSchema.ofType("string"));
	}

	private OpenApiDocument.OpenApiParameter pageParam() {
		return new OpenApiDocument.OpenApiParameter("page", "query", "Page number (zero-based)", false,
				OpenApiDocument.OpenApiSchema.ofType("integer", "int32"));
	}

	private OpenApiDocument.OpenApiParameter sizeParam() {
		return new OpenApiDocument.OpenApiParameter("size", "query", "Page size", false,
				OpenApiDocument.OpenApiSchema.ofType("integer", "int32"));
	}

	private OpenApiDocument.OpenApiParameter sortParam() {
		return new OpenApiDocument.OpenApiParameter("sort", "query", "Sort criteria (e.g. property,asc)", false,
				OpenApiDocument.OpenApiSchema.ofType("string"));
	}

	private String resolveTitle(Class<?> type) {

		try {
			return resolver.resolve(new org.springframework.context.support.DefaultMessageSourceResolvable(
					new String[] { type.getName().concat("._title"), type.getSimpleName().concat("._title") },
					StringUtils.capitalize(type.getSimpleName())));
		} catch (NoSuchMessageException e) {
			return StringUtils.capitalize(type.getSimpleName());
		}
	}

	private @Nullable String resolveDescription(@Nullable ResourceDescription description) {

		if (description == null) {
			return null;
		}

		if (!description.isDefault()) {
			return description.getMessage();
		}

		try {
			return resolver.resolve(description);
		} catch (NoSuchMessageException e) {
			return configuration.getMetadataConfiguration().omitUnresolvableDescriptionKeys()
					? null
					: description.getMessage();
		}
	}

	/**
	 * Returns whether the given {@link TypeInformation} represents a date.
	 */
	private static boolean isDate(TypeInformation<?> type) {

		Class<?> rawType = type.getType();

		if (Date.class.equals(rawType)) {
			return true;
		}

		for (String datePackage : Arrays.asList("java.time", "org.threeten.bp", "org.joda.time")) {
			if (rawType.getName().startsWith(datePackage)) {
				return true;
			}
		}

		return false;
	}
}
