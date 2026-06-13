/*
 * Copyright 2016-present the original author or authors.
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

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

import org.springframework.core.convert.support.ConfigurableConversionService;
import org.springframework.core.convert.support.DefaultConversionService;
import org.springframework.data.auditing.AuditableBeanWrapper;
import org.springframework.data.auditing.AuditableBeanWrapperFactory;
import org.springframework.data.convert.Jsr310Converters;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mapping.PersistentEntity;
import org.springframework.data.rest.webmvc.support.DefaultedPageable;
import org.springframework.data.rest.webmvc.support.ETag;
import org.springframework.http.HttpHeaders;
import org.springframework.util.Assert;
import org.springframework.util.DigestUtils;

/**
 * Value object to prepare {@link HttpHeaders} for {@link PersistentEntityResource} and {@link PersistentEntity}
 * instances.
 *
 * @author Oliver Gierke
 * @author Dario Seidl
 * @soundtrack Ron Spielman Trio - Matchstick
 */
public class HttpHeadersPreparer {

	private final AuditableBeanWrapperFactory auditableBeanWrapperFactory;
	private final ConfigurableConversionService conversionService = new DefaultConversionService();

	public HttpHeadersPreparer(AuditableBeanWrapperFactory auditableBeanWrapperFactory) {

		Assert.notNull(auditableBeanWrapperFactory, "AuditableBeanWrapperFactory must not be null");

		Jsr310Converters.getConvertersToRegister().forEach(conversionService::addConverter);

		this.auditableBeanWrapperFactory = auditableBeanWrapperFactory;
	}

	/**
	 * Returns the default headers to be returned for the given {@link PersistentEntityResource}. Will set {@link ETag}
	 * and {@code Last-Modified} headers if applicable.
	 *
	 * @param resource can be {@literal null}.
	 * @return
	 */
	public HttpHeaders prepareHeaders(Optional<PersistentEntityResource> resource) {

		return resource//
				.map(it -> prepareHeaders(it.getPersistentEntity(), it.getTarget()))//
				.orElseGet(() -> new HttpHeaders());
	}

	/**
	 * Returns the default headers to be returned for the given {@link PersistentEntity} and value. Will set {@link ETag}
	 * and {@code Last-Modified} headers if applicable.
	 *
	 * @param entity must not be {@literal null}.
	 * @param value must not be {@literal null}.
	 * @return
	 */
	public HttpHeaders prepareHeaders(PersistentEntity<?, ?> entity, Object value) {

		Assert.notNull(entity, "PersistentEntity must not be null");
		Assert.notNull(value, "Entity value must not be null");
		Assert.isInstanceOf(entity.getType(), value, () ->
			String.format("Target bean of type %s is not of type of the persistent entity (%s)", value.getClass().getName(), entity.getType().getName()));

		// Add ETag
		HttpHeaders headers = ETag.from(entity, value).addTo(new HttpHeaders());

		// Add Last-Modified
		getLastModifiedInMilliseconds(value).ifPresent(it -> headers.setLastModified(it));

		return headers;
	}

	/**
	 * Returns the default headers to be returned for the given collection of entities. Sets an {@link ETag} computed from
	 * the page descriptor (page number, size, totals and sort) combined with the identity, version and last modification
	 * date of every contained item, so that different pages or sort orders never share an ETag and a change to any
	 * contained item invalidates it. Sets {@code Last-Modified} to the latest modification date found across the items, if
	 * any.
	 *
	 * @param entity must not be {@literal null}.
	 * @param collection must not be {@literal null}.
	 * @param pageable must not be {@literal null}.
	 * @return
	 * @since 5.2
	 */
	public HttpHeaders prepareHeaders(PersistentEntity<?, ?> entity, Iterable<?> collection, DefaultedPageable pageable) {

		Assert.notNull(entity, "PersistentEntity must not be null");
		Assert.notNull(collection, "Collection must not be null");
		Assert.notNull(pageable, "DefaultedPageable must not be null");

		StringBuilder descriptor = new StringBuilder(describePage(collection, pageable));
		Long lastModified = null;

		for (Object element : collection) {

			descriptor.append('|').append(entity.getIdentifierAccessor(element).getIdentifier());

			ETag elementETag = ETag.from(entity, element);

			if (elementETag != ETag.NO_ETAG) {
				descriptor.append(':').append(elementETag);
			}

			Optional<Long> elementLastModified = getLastModifiedInMilliseconds(element);

			if (elementLastModified.isPresent()) {

				long value = elementLastModified.get();
				descriptor.append('@').append(value);

				if (lastModified == null || value > lastModified) {
					lastModified = value;
				}
			}
		}

		HttpHeaders headers = ETag
				.from(DigestUtils.md5DigestAsHex(descriptor.toString().getBytes(StandardCharsets.UTF_8)))
				.addTo(new HttpHeaders());

		if (lastModified != null) {
			headers.setLastModified(lastModified);
		}

		return headers;
	}

	/**
	 * Returns whether the given object is still valid in the context of the given {@link HttpHeaders}' requirements.
	 *
	 * @param source must not be {@literal null}.
	 * @param headers must not be {@literal null}.
	 * @return
	 */
	public boolean isObjectStillValid(Object source, HttpHeaders headers) {

		Assert.notNull(source, "Source object must not be null");
		Assert.notNull(headers, "HttpHeaders must not be null");

		if (headers.getIfModifiedSince() == -1) {
			return false;
		}

		return getLastModifiedInMilliseconds(source)//
				.map(it -> it / 1000 * 1000 <= headers.getIfModifiedSince())//
				.orElse(true);
	}

	/**
	 * Returns whether the given collection is still valid in the context of the given {@link HttpHeaders}' requirements,
	 * comparing the latest modification date found across the contained items against the {@code If-Modified-Since}
	 * header. In contrast to {@link #isObjectStillValid(Object, HttpHeaders)}, a collection without any modification
	 * information is never considered still valid, as the {@link ETag} is the authoritative validator for collections.
	 *
	 * @param collection must not be {@literal null}.
	 * @param headers must not be {@literal null}.
	 * @return
	 * @since 5.2
	 */
	public boolean isCollectionStillValid(Iterable<?> collection, HttpHeaders headers) {

		Assert.notNull(collection, "Collection must not be null");
		Assert.notNull(headers, "HttpHeaders must not be null");

		if (headers.getIfModifiedSince() == -1) {
			return false;
		}

		return getLatestLastModifiedInMilliseconds(collection)//
				.map(it -> it / 1000 * 1000 <= headers.getIfModifiedSince())//
				.orElse(false);
	}

	/**
	 * Returns a deterministic description of the page the given collection represents, including the page number, size,
	 * totals and sort order if it is a {@link Page}, so that different pages or sort orders never produce the same ETag.
	 *
	 * @param collection must not be {@literal null}.
	 * @param pageable must not be {@literal null}.
	 * @return
	 */
	private static String describePage(Iterable<?> collection, DefaultedPageable pageable) {

		if (collection instanceof Page<?> page) {
			return new StringBuilder("number=").append(page.getNumber())//
					.append(";size=").append(page.getSize())//
					.append(";totalElements=").append(page.getTotalElements())//
					.append(";totalPages=").append(page.getTotalPages())//
					.append(";sort=").append(page.getSort())//
					.toString();
		}

		Pageable source = pageable.getPageable();
		return "unpaged;sort=" + source.getSort();
	}

	private Optional<Long> getLatestLastModifiedInMilliseconds(Iterable<?> collection) {

		Long latest = null;

		for (Object element : collection) {

			Optional<Long> elementLastModified = getLastModifiedInMilliseconds(element);

			if (elementLastModified.isPresent() && (latest == null || elementLastModified.get() > latest)) {
				latest = elementLastModified.get();
			}
		}

		return Optional.ofNullable(latest);
	}

	/**
	 * Returns the {@link AuditableBeanWrapper} for the given source.
	 *
	 * @param source can be {@literal null}.
	 * @return
	 */
	private Optional<AuditableBeanWrapper<Object>> getAuditableBeanWrapper(Object source) {
		return auditableBeanWrapperFactory.getBeanWrapperFor(source);
	}

	private Optional<Long> getLastModifiedInMilliseconds(Object object) {

		return getAuditableBeanWrapper(object)//
				.flatMap(it -> it.getLastModifiedDate())//
				.map(it -> conversionService.convert(it, Date.class))//
				.map(it -> conversionService.convert(it, Instant.class))//
				.map(it -> it.toEpochMilli());
	}
}
