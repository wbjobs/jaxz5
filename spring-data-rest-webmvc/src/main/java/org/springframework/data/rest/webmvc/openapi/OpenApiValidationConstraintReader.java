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

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.introspect.AnnotatedMember;
import tools.jackson.databind.introspect.BeanPropertyDefinition;

import java.lang.annotation.Annotation;
import java.math.BigDecimal;
import java.util.ArrayList;

import org.jspecify.annotations.Nullable;

import org.springframework.data.rest.webmvc.openapi.OpenApiDocument.Schema;

/**
 * Translates JSR-303 / Jakarta Bean Validation constraint annotations into OpenAPI {@link Schema} keywords. This class
 * references {@code jakarta.validation.constraints.*} directly, hence it must only ever be loaded and invoked when the
 * Bean Validation API is present on the class path (the dependency is declared {@code optional}). The owning
 * {@link PersistentEntityToOpenApiConverter} guards instantiation through
 * {@link org.springframework.util.ClassUtils#isPresent(String, ClassLoader)}.
 * <p>
 * Constraints are looked up across the property's field, getter and setter, because Spring Data REST fixtures frequently
 * place validation annotations on accessors rather than the field (Jackson's primary member may therefore lack them).
 *
 * @author Spring Data REST
 */
class OpenApiValidationConstraintReader {

	/**
	 * Applies all recognized validation constraints found for the given property to the OpenAPI schema.
	 *
	 * @param definition the Jackson property definition to read annotations from, must not be {@literal null}.
	 * @param propertySchema the schema describing the property itself, must not be {@literal null}.
	 * @param ownerSchema the schema of the object owning the property (holds the {@code required} array), must not be
	 *          {@literal null}.
	 * @param propertyName the rendered name of the property, must not be {@literal null}.
	 */
	void apply(BeanPropertyDefinition definition, Schema propertySchema, Schema ownerSchema, String propertyName) {

		boolean collection = "array".equals(propertySchema.type);

		if (has(definition, NotNull.class) || has(definition, NotBlank.class) || has(definition, NotEmpty.class)) {
			addRequired(ownerSchema, propertyName);
		}

		Size size = find(definition, Size.class);
		if (size != null) {
			if (collection) {
				if (size.min() > 0) {
					propertySchema.minItems = size.min();
				}
				if (size.max() < Integer.MAX_VALUE) {
					propertySchema.maxItems = size.max();
				}
			} else {
				if (size.min() > 0) {
					propertySchema.minLength = size.min();
				}
				if (size.max() < Integer.MAX_VALUE) {
					propertySchema.maxLength = size.max();
				}
			}
		}

		Min min = find(definition, Min.class);
		if (min != null) {
			propertySchema.minimum = BigDecimal.valueOf(min.value());
		}

		Max max = find(definition, Max.class);
		if (max != null) {
			propertySchema.maximum = BigDecimal.valueOf(max.value());
		}

		DecimalMin decimalMin = find(definition, DecimalMin.class);
		if (decimalMin != null) {
			propertySchema.minimum = new BigDecimal(decimalMin.value());
		}

		DecimalMax decimalMax = find(definition, DecimalMax.class);
		if (decimalMax != null) {
			propertySchema.maximum = new BigDecimal(decimalMax.value());
		}

		Pattern pattern = find(definition, Pattern.class);
		if (pattern != null) {
			propertySchema.pattern = pattern.regexp();
		}

		if (has(definition, Email.class) && propertySchema.format == null) {
			propertySchema.format = "email";
		}
	}

	private static void addRequired(Schema ownerSchema, String propertyName) {

		if (ownerSchema.required == null) {
			ownerSchema.required = new ArrayList<>();
		}

		if (!ownerSchema.required.contains(propertyName)) {
			ownerSchema.required.add(propertyName);
		}
	}

	private static boolean has(BeanPropertyDefinition definition, Class<? extends Annotation> type) {
		return find(definition, type) != null;
	}

	private static <A extends Annotation> @Nullable A find(BeanPropertyDefinition definition, Class<A> type) {

		AnnotatedMember[] members = { definition.getField(), definition.getGetter(), definition.getSetter() };

		for (AnnotatedMember member : members) {

			if (member == null) {
				continue;
			}

			A annotation = member.getAnnotation(type);

			if (annotation != null) {
				return annotation;
			}
		}

		return null;
	}
}
