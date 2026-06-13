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
package org.springframework.data.rest.webmvc;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.auditing.AuditableBeanWrapper;
import org.springframework.data.auditing.AuditableBeanWrapperFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.keyvalue.core.mapping.KeyValuePersistentEntity;
import org.springframework.data.keyvalue.core.mapping.context.KeyValueMappingContext;
import org.springframework.http.HttpHeaders;

/**
 * Unit tests for {@link HttpHeadersPreparer}.
 */
@ExtendWith(MockitoExtension.class)
class HttpHeadersPreparerUnitTests {

	@Mock AuditableBeanWrapperFactory auditableBeanWrapperFactory;
	@Mock AuditableBeanWrapper<Object> auditableBeanWrapper;

	HttpHeadersPreparer preparer;
	KeyValuePersistentEntity<?, ?> entity;

	@BeforeEach
	void setUp() {

		preparer = new HttpHeadersPreparer(auditableBeanWrapperFactory);

		KeyValueMappingContext<?, ?> context = new KeyValueMappingContext<>();
		this.entity = context.getRequiredPersistentEntity(SampleWithVersion.class);
	}

	@Test
	void prepareHeadersForCollectionWithVersionedEntities() {

		SampleWithVersion sample1 = new SampleWithVersion("1", 1L);
		SampleWithVersion sample2 = new SampleWithVersion("2", 2L);
		List<SampleWithVersion> results = Arrays.asList(sample1, sample2);
		Pageable pageable = PageRequest.of(0, 20);

		HttpHeaders headers = preparer.prepareHeadersForCollection(results, entity, pageable);

		assertThat(headers.getETag()).isNotNull();
		assertThat(headers.getETag()).isNotEmpty();
	}

	@Test
	void prepareHeadersForCollectionWithoutVersion() {

		KeyValueMappingContext<?, ?> context = new KeyValueMappingContext<>();
		KeyValuePersistentEntity<?, ?> entityWithoutVersion = context.getRequiredPersistentEntity(SampleWithoutVersion.class);

		SampleWithoutVersion sample1 = new SampleWithoutVersion("1");
		SampleWithoutVersion sample2 = new SampleWithoutVersion("2");
		List<SampleWithoutVersion> results = Arrays.asList(sample1, sample2);
		Pageable pageable = PageRequest.of(0, 20);

		HttpHeaders headers = preparer.prepareHeadersForCollection(results, entityWithoutVersion, pageable);

		// Should still have ETag based on IDs and pagination
		assertThat(headers.getETag()).isNotNull();
		assertThat(headers.getETag()).isNotEmpty();
	}

	@Test
	void prepareHeadersForEmptyCollection() {

		List<SampleWithVersion> results = Collections.emptyList();
		Pageable pageable = PageRequest.of(0, 20);

		HttpHeaders headers = preparer.prepareHeadersForCollection(results, entity, pageable);

		// Should have ETag based on pagination alone
		assertThat(headers.getETag()).isNotNull();
		assertThat(headers.getETag()).isNotEmpty();
		// Should not have Last-Modified for empty collection
		assertThat(headers.getLastModified()).isEqualTo(-1L);
	}

	@Test
	void differentPagesProduceDifferentETags() {

		SampleWithVersion sample1 = new SampleWithVersion("1", 1L);
		SampleWithVersion sample2 = new SampleWithVersion("2", 2L);
		List<SampleWithVersion> results = Arrays.asList(sample1, sample2);

		HttpHeaders headers1 = preparer.prepareHeadersForCollection(results, entity, PageRequest.of(0, 20));
		HttpHeaders headers2 = preparer.prepareHeadersForCollection(results, entity, PageRequest.of(1, 20));

		assertThat(headers1.getETag()).isNotEqualTo(headers2.getETag());
	}

	@Test
	void differentSortsProduceDifferentETags() {

		SampleWithVersion sample1 = new SampleWithVersion("1", 1L);
		SampleWithVersion sample2 = new SampleWithVersion("2", 2L);
		List<SampleWithVersion> results = Arrays.asList(sample1, sample2);

		HttpHeaders headers1 = preparer.prepareHeadersForCollection(results, entity,
				PageRequest.of(0, 20, Sort.by("id")));
		HttpHeaders headers2 = preparer.prepareHeadersForCollection(results, entity,
				PageRequest.of(0, 20, Sort.by("version")));

		assertThat(headers1.getETag()).isNotEqualTo(headers2.getETag());
	}

	@Test
	void prepareHeadersForCollectionLastModified() {

		Date date1 = new Date(1000000L);
		Date date2 = new Date(2000000L);

		SampleWithLastModified sample1 = new SampleWithLastModified("1", date1);
		SampleWithLastModified sample2 = new SampleWithLastModified("2", date2);
		List<SampleWithLastModified> results = Arrays.asList(sample1, sample2);

		KeyValueMappingContext<?, ?> context = new KeyValueMappingContext<>();
		KeyValuePersistentEntity<?, ?> entityWithLastModified = context.getRequiredPersistentEntity(SampleWithLastModified.class);

		when(auditableBeanWrapperFactory.getBeanWrapperFor(sample1)).thenReturn(Optional.of(auditableBeanWrapper));
		when(auditableBeanWrapperFactory.getBeanWrapperFor(sample2)).thenReturn(Optional.of(auditableBeanWrapper));
		when(auditableBeanWrapper.getLastModifiedDate()).thenReturn(Optional.of(date1)).thenReturn(Optional.of(date2));

		HttpHeaders headers = preparer.prepareHeadersForCollection(results, entityWithLastModified, Pageable.unpaged());

		// Last-Modified should be the max of all dates
		assertThat(headers.getLastModified()).isEqualTo(date2.getTime());
	}

	@Test
	void prepareHeadersForCollectionNoAuditing() {

		SampleWithoutLastModified sample1 = new SampleWithoutLastModified("1", 1L);
		SampleWithoutLastModified sample2 = new SampleWithoutLastModified("2", 2L);
		List<SampleWithoutLastModified> results = Arrays.asList(sample1, sample2);

		KeyValueMappingContext<?, ?> context = new KeyValueMappingContext<>();
		KeyValuePersistentEntity<?, ?> entityWithoutLastModified = context.getRequiredPersistentEntity(SampleWithoutLastModified.class);

		when(auditableBeanWrapperFactory.getBeanWrapperFor(any())).thenReturn(Optional.empty());

		HttpHeaders headers = preparer.prepareHeadersForCollection(results, entityWithoutLastModified, Pageable.unpaged());

		// Should have ETag but no Last-Modified
		assertThat(headers.getETag()).isNotNull();
		assertThat(headers.getLastModified()).isEqualTo(-1L);
	}

	@Test
	void isCollectionStillValidWithMatchingTimestamp() {

		Date date = new Date(2000000L);
		SampleWithLastModified sample = new SampleWithLastModified("1", date);
		List<SampleWithLastModified> results = Collections.singletonList(sample);

		when(auditableBeanWrapperFactory.getBeanWrapperFor(sample)).thenReturn(Optional.of(auditableBeanWrapper));
		when(auditableBeanWrapper.getLastModifiedDate()).thenReturn(Optional.of(date));

		HttpHeaders headers = new HttpHeaders();
		headers.setIfModifiedSince(date.getTime());

		boolean result = preparer.isCollectionStillValid(results, headers);

		assertThat(result).isTrue();
	}

	static final class SampleWithVersion {
		@Id private final String id;
		@Version private final Long version;

		public SampleWithVersion(String id, Long version) {
			this.id = id;
			this.version = version;
		}

		public String getId() {
			return id;
		}

		public Long getVersion() {
			return version;
		}
	}

	static final class SampleWithoutVersion {
		@Id private final String id;

		public SampleWithoutVersion(String id) {
			this.id = id;
		}

		public String getId() {
			return id;
		}
	}

	static final class SampleWithLastModified {
		@Id private final String id;
		@LastModifiedDate private final Date lastModifiedDate;

		public SampleWithLastModified(String id, Date lastModifiedDate) {
			this.id = id;
			this.lastModifiedDate = lastModifiedDate;
		}

		public String getId() {
			return id;
		}

		public Date getLastModifiedDate() {
			return lastModifiedDate;
		}
	}

	static final class SampleWithoutLastModified {
		@Id private final String id;
		@Version private final Long version;

		public SampleWithoutLastModified(String id, Long version) {
			this.id = id;
			this.version = version;
		}

		public String getId() {
			return id;
		}

		public Long getVersion() {
			return version;
		}
	}
}
