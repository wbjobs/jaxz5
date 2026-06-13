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
package org.springframework.data.rest.core.config;

import org.springframework.util.StringUtils;

/**
 * Configuration options for the sparse field projection feature.
 * <p>
 * Sparse fields allow clients to specify which fields to return via a query parameter
 * (e.g., {@code ?fields=name,age,email}). Only the specified fields are serialized;
 * unspecified fields are omitted from the response.
 *
 * @author Spring Data REST Contributors
 * @since 5.1
 */
public class SparseFieldConfiguration {

	private static final String DEFAULT_PARAMETER_NAME = "fields";

	private String parameterName = DEFAULT_PARAMETER_NAME;
	private boolean enabled = true;

	/**
	 * Returns the query parameter name used to accept sparse field specifications.
	 *
	 * @return the parameter name, defaults to {@literal fields}.
	 */
	public String getParameterName() {
		return parameterName;
	}

	/**
	 * Configures the request parameter name for sparse field selection.
	 *
	 * @param parameterName the parameter name to use, defaults to {@literal fields} if blank.
	 */
	public void setParameterName(String parameterName) {
		this.parameterName = StringUtils.hasText(parameterName) ? parameterName : DEFAULT_PARAMETER_NAME;
	}

	/**
	 * Returns whether sparse field filtering is enabled.
	 *
	 * @return {@literal true} if enabled, {@literal false} otherwise.
	 */
	public boolean isEnabled() {
		return enabled;
	}

	/**
	 * Enables or disables sparse field filtering. When disabled, the {@code ?fields} parameter is ignored.
	 *
	 * @param enabled whether to enable sparse field filtering.
	 */
	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}
}
