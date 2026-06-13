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
package org.springframework.data.rest.webmvc.siren;

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import org.springframework.core.MethodParameter;
import org.springframework.core.ResolvableType;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.mapping.PersistentProperty;
import org.springframework.data.mapping.PersistentPropertyAccessor;
import org.springframework.data.mapping.context.PersistentEntities;
import org.springframework.data.rest.webmvc.PersistentEntityResource;
import org.springframework.data.rest.webmvc.RestMediaTypes;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.Links;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.hateoas.server.core.EmbeddedWrapper;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.util.Assert;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * {@link HttpMessageConverter} to render {@link RepresentationModel} instances as
 * {@code application/vnd.siren+json} (Siren hypermedia format).
 * <p>
 * Also implements {@link ResponseBodyAdvice} to transform Spring HATEOAS model types
 * ({@link PersistentEntityResource}, {@link CollectionModel}, {@link PagedModel}) into
 * the Siren-specific {@link SirenModel} before serialization.
 * <p>
 * Follows the same dual-role pattern as
 * {@link org.springframework.data.rest.webmvc.alps.AlpsJacksonJsonHttpMessageConverter}.
 *
 * @see SirenModel
 * @see <a href="https://github.com/kevinswiber/siren">Siren specification</a>
 */
public class SirenHttpMessageConverter extends JacksonJsonHttpMessageConverter
		implements ResponseBodyAdvice<RepresentationModel<?>> {

	private final PersistentEntities persistentEntities;
	private final JsonMapper propertyMapper;

	/**
	 * Creates a new {@link SirenHttpMessageConverter} for the given {@link PersistentEntities}.
	 *
	 * @param persistentEntities must not be {@literal null}.
	 */
	public SirenHttpMessageConverter(PersistentEntities persistentEntities) {
		this(persistentEntities, JsonMapper.builder()
				.enable(SerializationFeature.INDENT_OUTPUT)
				.build());
	}

	/**
	 * Creates a new {@link SirenHttpMessageConverter} for the given {@link PersistentEntities}
	 * and {@link JsonMapper}.
	 *
	 * @param persistentEntities must not be {@literal null}.
	 * @param mapper must not be {@literal null}.
	 */
	public SirenHttpMessageConverter(PersistentEntities persistentEntities, JsonMapper mapper) {

		super(mapper);

		Assert.notNull(persistentEntities, "PersistentEntities must not be null");

		this.persistentEntities = persistentEntities;
		this.propertyMapper = mapper;

		setSupportedMediaTypes(List.of(RestMediaTypes.SIREN_JSON));
	}

	// -- HttpMessageConverter overrides --

	@Override
	public boolean canWrite(ResolvableType type, Class<?> clazz, @Nullable MediaType mediaType) {
		return RepresentationModel.class.isAssignableFrom(clazz)
				&& super.canWrite(type, clazz, mediaType);
	}

	@Override
	public boolean canRead(ResolvableType type, @Nullable MediaType mediaType) {
		return false;
	}

	// -- ResponseBodyAdvice --

	@Override
	public boolean supports(MethodParameter returnType,
			Class<? extends HttpMessageConverter<?>> converterType) {
		return SirenHttpMessageConverter.class.isAssignableFrom(converterType);
	}

	@Override
	public @Nullable RepresentationModel<?> beforeBodyWrite(@Nullable RepresentationModel<?> body,
			MethodParameter returnType, MediaType selectedContentType,
			Class<? extends HttpMessageConverter<?>> selectedConverterType,
			ServerHttpRequest request, ServerHttpResponse response) {

		if (body == null || !RestMediaTypes.SIREN_JSON.isCompatibleWith(selectedContentType)) {
			return body;
		}

		return convertToSirenModel(body);
	}

	/**
	 * Converts any {@link RepresentationModel} to its Siren representation.
	 * Dispatches based on the concrete type:
	 * <ul>
	 * <li>{@link PersistentEntityResource} → Siren entity with class, properties, entities</li>
	 * <li>{@link PagedModel} → Siren collection with page metadata</li>
	 * <li>{@link CollectionModel} → Siren collection</li>
	 * <li>Other → generic Siren model</li>
	 * </ul>
	 *
	 * @param body must not be {@literal null}.
	 * @return the Siren representation, never {@literal null}.
	 */
	public SirenModel convertToSirenModel(RepresentationModel<?> body) {

		Assert.notNull(body, "Body must not be null");

		if (body instanceof PersistentEntityResource per) {
			return convertSingleEntity(per);
		}
		if (body instanceof PagedModel<?> paged) {
			return convertPagedCollection(paged);
		}
		if (body instanceof CollectionModel<?> cm) {
			return convertCollection(cm);
		}

		return convertGenericModel(body);
	}

	// -- Conversion: Single Entity --

	private SirenModel convertSingleEntity(PersistentEntityResource resource) {

		var model = new SirenModel();
		model.classes = List.of(getEntityClassName(resource));
		model.properties = extractProperties(resource);
		model.entities = convertEmbeddeds(resource.getEmbeddeds());
		model.add(resource.getLinks());

		return model;
	}

	// -- Conversion: Collection --

	private SirenModel convertPagedCollection(PagedModel<?> paged) {

		var model = new SirenModel();
		model.classes = List.of("collection");

		var meta = paged.getMetadata();
		model.properties = Map.of("page", Map.of(
				"size", meta.getSize(),
				"totalElements", meta.getTotalElements(),
				"totalPages", meta.getTotalPages(),
				"number", meta.getNumber()));

		model.entities = convertCollectionContent(paged.getContent());
		model.add(paged.getLinks());

		return model;
	}

	private SirenModel convertCollection(CollectionModel<?> collection) {

		var model = new SirenModel();
		model.classes = List.of("collection");
		model.entities = convertCollectionContent(collection.getContent());
		model.add(collection.getLinks());

		return model;
	}

	// -- Conversion: Generic --

	private SirenModel convertGenericModel(RepresentationModel<?> body) {

		var model = new SirenModel();
		model.classes = List.of(body.getClass().getSimpleName());
		model.add(body.getLinks());

		return model;
	}

	// -- Helper methods --

	private List<SirenSubEntity> convertCollectionContent(Collection<?> content) {

		List<SirenSubEntity> subEntities = new ArrayList<>();

		for (Object item : content) {
			if (item instanceof PersistentEntityResource per) {
				subEntities.add(toSubEntity(per));
			} else if (item instanceof EmbeddedWrapper wrapper) {
				subEntities.addAll(convertEmbeddedWrapper(wrapper));
			}
		}

		return subEntities;
	}

	private SirenSubEntity toSubEntity(PersistentEntityResource resource) {

		var sub = new SirenSubEntity();
		sub.classes = List.of(getEntityClassName(resource));
		sub.properties = extractProperties(resource);
		sub.links = convertLinks(resource.getLinks());
		sub.type = RestMediaTypes.SIREN_JSON_VALUE;

		return sub;
	}

	private List<SirenSubEntity> convertEmbeddedWrapper(EmbeddedWrapper wrapper) {

		List<SirenSubEntity> result = new ArrayList<>();
		Object value = wrapper.getValue();

		if (value instanceof Collection<?> coll) {
			for (Object item : coll) {
				result.add(populateSubEntity(item));
			}
		} else {
			result.add(populateSubEntity(value));
		}

		return result;
	}

	private List<SirenSubEntity> convertEmbeddeds(Iterable<EmbeddedWrapper> embeddeds) {

		List<SirenSubEntity> result = new ArrayList<>();

		for (EmbeddedWrapper wrapper : embeddeds) {
			result.addAll(convertEmbeddedWrapper(wrapper));
		}

		return result;
	}

	@SuppressWarnings("unchecked")
	private SirenSubEntity populateSubEntity(Object value) {

		var sub = new SirenSubEntity();
		sub.classes = List.of(value.getClass().getSimpleName().toLowerCase());
		sub.type = RestMediaTypes.SIREN_JSON_VALUE;

		persistentEntities.getPersistentEntity(value.getClass()).ifPresent(entity -> {
			sub.properties = extractScalarProperties(value, entity);
			sub.links = List.of(createSelfLink(value));
		});

		return sub;
	}

	private SirenLink createSelfLink(Object instance) {
		var link = new SirenLink();
		link.rel = List.of("self");
		link.href = "/" + instance.getClass().getSimpleName().toLowerCase() + "s";
		return link;
	}

	/**
	 * Returns the entity class name in lower case, used as the Siren "class" value.
	 */
	private String getEntityClassName(PersistentEntityResource resource) {
		return resource.getPersistentEntity().getType().getSimpleName().toLowerCase();
	}

	/**
	 * Extracts scalar properties from a {@link PersistentEntityResource}, filtering out
	 * association properties (which are rendered as Siren sub-entities instead).
	 */
	private Map<String, Object> extractProperties(PersistentEntityResource resource) {
		return extractScalarProperties(resource.getTarget(), resource.getPersistentEntity());
	}

	/**
	 * Extracts scalar (non-association) properties from the given entity using the
	 * {@link PersistentPropertyAccessor}. Complex types (dates, enums, nested objects)
	 * are converted via Jackson to ensure proper serialization.
	 */
	private Map<String, Object> extractScalarProperties(Object instance, PersistentEntity<?, ?> entity) {

		Map<String, Object> result = new LinkedHashMap<>();
		PersistentPropertyAccessor<?> accessor = entity.getPropertyAccessor(instance);

		entity.doWithProperties((PersistentProperty<?> property) -> {

			if (property.isAssociation() || property.isCollectionLike() || property.isMap()) {
				return;
			}

			Object value = accessor.getProperty(property);

			if (value != null) {
				result.put(property.getName(), convertPropertyValue(value));
			}
		});

		return result;
	}

	/**
	 * Converts a property value using Jackson for proper type serialization
	 * (dates, enums, etc.).
	 */
	private @Nullable Object convertPropertyValue(Object value) {

		if (value instanceof String || value instanceof Number || value instanceof Boolean) {
			return value;
		}

		try {
			return propertyMapper.convertValue(value, Object.class);
		} catch (Exception e) {
			return value.toString();
		}
	}

	/**
	 * Converts Spring HATEOAS {@link Links} into Siren {@link SirenLink} instances.
	 * Key difference: Siren uses an array of link objects with {@code rel} as a list,
	 * whereas HAL uses a map keyed by rel.
	 */
	private List<SirenLink> convertLinks(Links links) {

		List<SirenLink> result = new ArrayList<>();

		for (Link link : links) {
			var sirenLink = new SirenLink();
			sirenLink.rel = List.of(link.getRel().value());
			sirenLink.href = link.getHref();

			link.getType().ifPresent(t -> sirenLink.type = t);
			link.getTitle().ifPresent(t -> sirenLink.title = t);

			result.add(sirenLink);
		}

		return result;
	}
}
