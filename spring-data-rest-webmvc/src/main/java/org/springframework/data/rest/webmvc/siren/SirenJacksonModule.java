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

import tools.jackson.core.Version;
import tools.jackson.databind.module.SimpleModule;

/**
 * Jackson module for Siren hypermedia model types.
 * <p>
 * The Siren model classes ({@link SirenModel}, {@link SirenSubEntity}, etc.) use
 * {@code @JsonPropertyOrder} and {@code @JsonInclude} annotations for serialization control.
 * This module serves as an extension point for future custom serializers/deserializers.
 */
public class SirenJacksonModule extends SimpleModule {

	private static final Version VERSION = new Version(1, 0, 0, null,
			"org.springframework.data.rest", "siren-module");

	public SirenJacksonModule() {
		super("siren-hypermedia-module", VERSION);
	}
}
