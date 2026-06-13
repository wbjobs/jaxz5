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

import static org.assertj.core.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link SparseFields}.
 *
 * @author Spring Data REST
 */
class SparseFieldsUnitTests {

	@Test
	void unrestrictedIncludesEveryField() {

		SparseFields fields = SparseFields.unrestricted();

		assertThat(fields.isUnrestricted()).isTrue();
		assertThat(fields.includes("anything")).isTrue();
		assertThat(fields.includes("somethingElse")).isTrue();
	}

	@Test
	void restrictsToGivenFieldNames() {

		SparseFields fields = SparseFields.of(Arrays.asList("name", "age"));

		assertThat(fields.isUnrestricted()).isFalse();
		assertThat(fields.includes("name")).isTrue();
		assertThat(fields.includes("age")).isTrue();
		assertThat(fields.includes("email")).isFalse();
	}

	@Test
	void ofEmptyCollectionIsUnrestricted() {
		assertThat(SparseFields.of(Collections.emptyList()).isUnrestricted()).isTrue();
	}

	@Test
	void ofBlankNamesOnlyIsUnrestricted() {
		assertThat(SparseFields.of(Arrays.asList("", " ", "\t")).isUnrestricted()).isTrue();
	}

	@Test
	void parseNullIsUnrestricted() {
		assertThat(SparseFields.parse(null).isUnrestricted()).isTrue();
	}

	@Test
	void parseBlankIsUnrestricted() {

		assertThat(SparseFields.parse("").isUnrestricted()).isTrue();
		assertThat(SparseFields.parse("   ").isUnrestricted()).isTrue();
	}

	@Test
	void parseSplitsTrimsAndDropsBlankTokens() {

		SparseFields fields = SparseFields.parse("name, age ,  , email");

		assertThat(fields.isUnrestricted()).isFalse();
		assertThat(fields.includes("name")).isTrue();
		assertThat(fields.includes("age")).isTrue();
		assertThat(fields.includes("email")).isTrue();
		assertThat(fields.includes("phone")).isFalse();
	}

	@Test
	void unknownFieldNamesAreSimplyNotIncluded() {

		SparseFields fields = SparseFields.of(Collections.singletonList("name"));

		assertThat(fields.includes("name")).isTrue();
		assertThat(fields.includes("doesNotExist")).isFalse();
	}

	@Test
	void equalsAndHashCode() {

		assertThat(SparseFields.of(Arrays.asList("name", "age")))
				.isEqualTo(SparseFields.of(Arrays.asList("name", "age")))
				.hasSameHashCodeAs(SparseFields.of(Arrays.asList("name", "age")));

		assertThat(SparseFields.unrestricted()).isEqualTo(SparseFields.unrestricted());
		assertThat(SparseFields.of(Arrays.asList("name", "age"))).isNotEqualTo(SparseFields.of(Collections.singletonList("name")));
		assertThat(SparseFields.of(Collections.singletonList("name"))).isNotEqualTo(SparseFields.unrestricted());
	}
}
