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

import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import org.springframework.core.ResolvableType;
import org.springframework.data.rest.webmvc.RestMediaTypes;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;

import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * {@link org.springframework.http.converter.HttpMessageConverter} to render {@link OpenApiDocument} instances as
 * {@code application/vnd.oai.openapi+json}.
 *
 * @author Spring Data REST
 */
public class OpenApiJacksonHttpMessageConverter extends JacksonJsonHttpMessageConverter {

	/**
	 * Creates a new {@link OpenApiJacksonHttpMessageConverter}.
	 */
	public OpenApiJacksonHttpMessageConverter() {

		super(JsonMapper.builder()
				.changeDefaultPropertyInclusion(it -> it.withValueInclusion(Include.NON_EMPTY))
				.enable(SerializationFeature.INDENT_OUTPUT)
				.build());

		setSupportedMediaTypes(Arrays.asList(RestMediaTypes.OPENAPI_JSON, MediaType.APPLICATION_JSON));
	}

	@Override
	public boolean canWrite(ResolvableType type, @Nullable Class<?> clazz, @Nullable MediaType mediaType) {

		return clazz != null && clazz.isAssignableFrom(OpenApiDocument.class)
				&& super.canWrite(type, clazz, mediaType);
	}

	@Override
	public boolean canRead(ResolvableType type, @Nullable MediaType mediaType) {
		return false;
	}
}
