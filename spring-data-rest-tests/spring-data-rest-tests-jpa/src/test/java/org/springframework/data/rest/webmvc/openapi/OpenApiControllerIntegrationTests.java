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

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.rest.tests.AbstractControllerIntegrationTests;
import org.springframework.data.rest.tests.TestMvcClient;
import org.springframework.data.rest.webmvc.RestMediaTypes;
import org.springframework.data.rest.webmvc.jpa.JpaRepositoryConfig;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.client.LinkDiscoverers;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Integration tests for {@link OpenApiController}.
 *
 * @author Spring Data REST
 */
@WebAppConfiguration
@ContextConfiguration(classes = { JpaRepositoryConfig.class })
class OpenApiControllerIntegrationTests extends AbstractControllerIntegrationTests {

	@Autowired WebApplicationContext context;
	@Autowired LinkDiscoverers discoverers;

	TestMvcClient client;

	@BeforeEach
	void setUp() {

		MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
		this.client = new TestMvcClient(mvc, this.discoverers);
	}

	@Test
	void exposesOpenApiDocumentForAcceptHeader() throws Exception {

		Link peopleLink = getPersonProfileLink();

		client.follow(peopleLink, RestMediaTypes.OPENAPI_JSON) //
				.andExpect(status().isOk()) //
				.andExpect(content().contentTypeCompatibleWith(RestMediaTypes.OPENAPI_JSON)) //
				.andExpect(jsonPath("$.openapi", startsWith("3.0"))) //
				.andExpect(jsonPath("$.paths['/people'].get").exists()) //
				.andExpect(jsonPath("$.paths['/people'].post").exists()) //
				.andExpect(jsonPath("$.paths['/people/{id}'].get").exists()) //
				.andExpect(jsonPath("$.paths['/people/{id}'].put").exists()) //
				.andExpect(jsonPath("$.paths['/people/{id}'].patch").exists()) //
				.andExpect(jsonPath("$.paths['/people/{id}'].delete").exists()) //
				.andExpect(jsonPath("$.paths['/people/{id}/siblings']").exists()) //
				.andExpect(jsonPath("$.paths['/people/search/firstname']").exists()) //
				.andExpect(jsonPath("$.components.schemas.person.properties").exists());
	}

	@Test
	void exposesOpenApiDocumentForFormatQueryParameter() throws Exception {

		Link peopleLink = getPersonProfileLink();

		client.follow(peopleLink.expand().getHref() + "?format=openapi", MediaType.ALL) //
				.andExpect(status().isOk()) //
				.andExpect(content().contentTypeCompatibleWith(RestMediaTypes.OPENAPI_JSON)) //
				.andExpect(jsonPath("$.openapi", startsWith("3.0"))) //
				.andExpect(jsonPath("$.paths['/people']").exists()) //
				.andExpect(jsonPath("$.components.schemas.person.properties").exists());
	}

	@Test // Bean Validation constraints translated into OpenAPI keywords
	void translatesBeanValidationConstraintsIntoSchemaKeywords() throws Exception {

		Link peopleLink = getPersonProfileLink();

		client.follow(peopleLink, RestMediaTypes.OPENAPI_JSON) //
				.andExpect(status().isOk()) //
				// @NotNull on Person#setLastName(...) renders the property as required
				.andExpect(jsonPath("$.components.schemas.person.required", hasItem("lastName")));
	}

	@Test // OpenAPI support must not change the default ALPS representation
	void stillServesAlpsAsDefault() throws Exception {

		Link peopleLink = getPersonProfileLink();

		client.follow(peopleLink) //
				.andExpect(status().isOk()) //
				.andExpect(jsonPath("$.alps.version").value("1.0"));
	}

	@Test // OpenAPI support must not change the JSON Schema representation
	void stillServesJsonSchemaForSchemaAcceptHeader() throws Exception {

		Link peopleLink = getPersonProfileLink();

		client.follow(peopleLink, RestMediaTypes.SCHEMA_JSON) //
				.andExpect(status().isOk()) //
				.andExpect(jsonPath("$['$schema']").exists());
	}

	private Link getPersonProfileLink() throws Exception {

		Link profileLink = client.discoverUnique("profile");
		return client.discoverUnique(profileLink, "people", MediaType.ALL);
	}
}
