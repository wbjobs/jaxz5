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

import static org.springframework.web.bind.annotation.RequestMethod.*;

import java.util.Collections;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.webmvc.openapi.OpenApiDocument;
import org.springframework.data.rest.webmvc.openapi.PersistentEntityToOpenApiConverter;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller to expose an OpenAPI 3.0 schema via {@code /profile/{repository}}.
 *
 * @author Spring Data REST
 * @see <a href="https://spec.openapis.org/oas/v3.0.3">OpenAPI Specification 3.0.3</a>
 */
@BasePathAwareController
class OpenApiSchemaController {

	private final PersistentEntityToOpenApiConverter openApiConverter;
	private final RepositoryRestConfiguration configuration;

	/**
	 * Creates a new {@link OpenApiSchemaController} using the given {@link PersistentEntityToOpenApiConverter}.
	 *
	 * @param openApiConverter must not be {@literal null}.
	 * @param configuration must not be {@literal null}.
	 */
	@Autowired
	public OpenApiSchemaController(PersistentEntityToOpenApiConverter openApiConverter,
			RepositoryRestConfiguration configuration) {

		Assert.notNull(openApiConverter, "PersistentEntityToOpenApiConverter must not be null");
		Assert.notNull(configuration, "RepositoryRestConfiguration must not be null");

		this.openApiConverter = openApiConverter;
		this.configuration = configuration;
	}

	/**
	 * Exposes the allowed HTTP methods for the OpenAPI resources.
	 *
	 * @return
	 */
	@RequestMapping(value = ProfileController.RESOURCE_PROFILE_MAPPING, method = OPTIONS,
			produces = RestMediaTypes.OPENAPI_JSON_VALUE)
	HttpEntity<?> openApiOptions() {

		verifyOpenApiEnabled();

		HttpHeaders headers = new HttpHeaders();
		headers.setAllow(Collections.singleton(HttpMethod.GET));

		return new ResponseEntity<>(headers, HttpStatus.OK);
	}

	/**
	 * Exposes an OpenAPI 3.0 document for the repository, selected via the {@code Accept} header.
	 *
	 * @param resourceInformation will never be {@literal null}.
	 * @return
	 */
	@RequestMapping(value = ProfileController.RESOURCE_PROFILE_MAPPING, method = GET,
			produces = RestMediaTypes.OPENAPI_JSON_VALUE)
	public HttpEntity<OpenApiDocument> openApi(RootResourceInformation resourceInformation) {

		verifyOpenApiEnabled();

		OpenApiDocument document = openApiConverter.convert(resourceInformation);
		return new ResponseEntity<>(document, HttpStatus.OK);
	}

	/**
	 * Exposes an OpenAPI 3.0 document for the repository, selected via the {@code ?format=openapi} query parameter.
	 *
	 * @param resourceInformation will never be {@literal null}.
	 * @return
	 */
	@RequestMapping(value = ProfileController.RESOURCE_PROFILE_MAPPING, method = GET,
			params = "format=openapi",
			produces = RestMediaTypes.OPENAPI_JSON_VALUE)
	public HttpEntity<OpenApiDocument> openApiByParam(RootResourceInformation resourceInformation) {

		verifyOpenApiEnabled();

		OpenApiDocument document = openApiConverter.convert(resourceInformation);
		return new ResponseEntity<>(document, HttpStatus.OK);
	}

	private void verifyOpenApiEnabled() {

		if (!configuration.getMetadataConfiguration().openApiEnabled()) {
			throw new ResourceNotFoundException();
		}
	}
}
