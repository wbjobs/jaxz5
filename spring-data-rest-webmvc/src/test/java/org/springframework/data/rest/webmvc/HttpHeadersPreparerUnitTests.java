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

import static org.assertj.core.api.Assertions.*;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.auditing.AuditableBeanWrapperFactory;
import org.springframework.data.auditing.MappingAuditableBeanWrapperFactory;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.keyvalue.core.mapping.KeyValuePersistentEntity;
import org.springframework.data.keyvalue.core.mapping.context.KeyValueMappingContext;
import org.springframework.data.mapping.context.PersistentEntities;
import org.springframework.data.rest.webmvc.support.DefaultedPageable;
import org.springframework.http.HttpHeaders;

/**
 * Unit tests for the collection-related header preparation of {@link HttpHeadersPreparer}.
 *
 * @author Claude Opus 4.6
 */
class HttpHeadersPreparerUnitTests {

	HttpHeadersPreparer preparer;
	KeyValuePersistentEntity<?, ?> entity;

	@BeforeEach
	void setUp() {

		KeyValueMappingContext<?, ?> context = new KeyValueMappingContext<>();
		this.entity = context.getRequiredPersistentEntity(Sample.class);

		PersistentEntities entities = PersistentEntities.of(context);
		AuditableBeanWrapperFactory factory = new MappingAuditableBeanWrapperFactory(entities);

		this.preparer = new HttpHeadersPreparer(factory);
	}

	@Test
	void differentPageNumbersProduceDifferentETags() {

		List<Sample> content = List.of(new Sample(1L, 0, null));
		Pageable first = PageRequest.of(0, 10);
		Pageable second = PageRequest.of(1, 10);

		String firstETag = etagOf(new PageImpl<>(content, first, 20), first);
		String secondETag = etagOf(new PageImpl<>(content, second, 20), second);

		assertThat(firstETag).isNotNull();
		assertThat(secondETag).isNotNull();
		assertThat(firstETag).isNotEqualTo(secondETag);
	}

	@Test
	void differentSortProducesDifferentETags() {

		List<Sample> content = List.of(new Sample(1L, 0, null));
		Pageable ascending = PageRequest.of(0, 10, Sort.by("id").ascending());
		Pageable descending = PageRequest.of(0, 10, Sort.by("id").descending());

		String ascendingETag = etagOf(new PageImpl<>(content, ascending, 20), ascending);
		String descendingETag = etagOf(new PageImpl<>(content, descending, 20), descending);

		assertThat(ascendingETag).isNotEqualTo(descendingETag);
	}

	@Test
	void samePageAndContentProducesStableETag() {

		List<Sample> content = List.of(new Sample(1L, 0, null), new Sample(2L, 0, null));
		Pageable pageable = PageRequest.of(0, 10);

		String first = etagOf(new PageImpl<>(content, pageable, 20), pageable);
		String second = etagOf(new PageImpl<>(content, pageable, 20), pageable);

		assertThat(first).isNotNull();
		assertThat(first).isEqualTo(second);
	}

	@Test
	void changingItemVersionChangesETag() {

		Pageable pageable = PageRequest.of(0, 10);

		String original = etagOf(new PageImpl<>(List.of(new Sample(1L, 1, null)), pageable, 1), pageable);
		String updated = etagOf(new PageImpl<>(List.of(new Sample(1L, 2, null)), pageable, 1), pageable);

		assertThat(original).isNotEqualTo(updated);
	}

	@Test
	void setsLastModifiedToLatestAuditDate() {

		Date earlier = Date.from(Instant.ofEpochSecond(1_700_000_000L));
		Date later = Date.from(Instant.ofEpochSecond(1_700_000_500L));

		List<Sample> content = List.of(new Sample(1L, 0, earlier), new Sample(2L, 0, later));
		Pageable pageable = PageRequest.of(0, 10);

		HttpHeaders headers = preparer.prepareHeaders(entity, new PageImpl<>(content, pageable, 2),
				new DefaultedPageable(pageable, false));

		assertThat(headers.getLastModified()).isEqualTo(later.getTime());
	}

	@Test
	void emptyPageProducesStableETagWithoutLastModified() {

		Pageable pageable = PageRequest.of(0, 10);

		HttpHeaders first = preparer.prepareHeaders(entity, new PageImpl<>(List.of(), pageable, 0),
				new DefaultedPageable(pageable, false));
		HttpHeaders second = preparer.prepareHeaders(entity, new PageImpl<>(List.of(), pageable, 0),
				new DefaultedPageable(pageable, false));

		assertThat(first.getETag()).isNotNull();
		assertThat(first.getETag()).isEqualTo(second.getETag());
		assertThat(first.getLastModified()).isEqualTo(-1);
	}

	private String etagOf(Iterable<?> collection, Pageable pageable) {
		return preparer.prepareHeaders(entity, collection, new DefaultedPageable(pageable, false)).getETag();
	}

	static class Sample {

		@Id final Long id;
		@Version final int version;
		@LastModifiedDate final Date lastModified;

		Sample(Long id, int version, Date lastModified) {

			this.id = id;
			this.version = version;
			this.lastModified = lastModified;
		}

		public Long getId() {
			return id;
		}

		public int getVersion() {
			return version;
		}

		public Date getLastModified() {
			return lastModified;
		}
	}
}
