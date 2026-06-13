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

import static org.springframework.web.bind.annotation.RequestMethod.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.webmvc.BasePathAwareController;
import org.springframework.data.rest.webmvc.ProfileController;
import org.springframework.data.rest.webmvc.RestMediaTypes;
import org.springframework.data.rest.webmvc.RootResourceInformation;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Controller exposing an <a href="https://spec.openapis.org/oas/v3.0.1">OpenAPI 3.0</a> document describing an
 * individual repository resource via {@code /profile/{repository}}. The representation can be requested either through
 * content negotiation ({@code Accept: application/vnd.oai.openapi+json}) or via the {@code ?format=openapi} query
 * parameter, leaving the existing ALPS (default) and JSON Schema representations untouched.
 *
 * @author Spring Data REST
 * @see <a href="https://www.openapis.org/">https://www.openapis.org/</a>
 */
@BasePathAwareController
public class OpenApiController {

	private final PersistentEntityToOpenApiConverter converter;

	/**
	 * Creates a new {@link OpenApiController} using the given {@link PersistentEntityToOpenApiConverter}.
	 *
	 * @param converter must not be {@literal null}.
	 */
	@Autowired
	public OpenApiController(PersistentEntityToOpenApiConverter converter) {

		Assert.notNull(converter, "PersistentEntityToOpenApiConverter must not be null");

		this.converter = converter;
	}

	/**
	 * Exposes an OpenAPI document for the referenced repository, selected through content negotiation.
	 *
	 * @param information will never be {@literal null}.
	 * @return
	 */
	@RequestMapping(value = ProfileController.RESOURCE_PROFILE_MAPPING, method = GET,
			produces = RestMediaTypes.OPENAPI_JSON_VALUE)
	public ResponseEntity<OpenApiDocument> openApiByAccept(RootResourceInformation information) {
		return ResponseEntity.ok(converter.convert(information.getDomainType()));
	}

	/**
	 * Exposes an OpenAPI document for the referenced repository, selected through the {@code ?format=openapi} query
	 * parameter regardless of the {@code Accept} header.
	 *
	 * @param information will never be {@literal null}.
	 * @return
	 */
	@RequestMapping(value = ProfileController.RESOURCE_PROFILE_MAPPING, method = GET, params = "format=openapi")
	public ResponseEntity<OpenApiDocument> openApiByQueryParameter(RootResourceInformation information) {

		return ResponseEntity.ok() //
				.contentType(RestMediaTypes.OPENAPI_JSON) //
				.body(converter.convert(information.getDomainType()));
	}
}
