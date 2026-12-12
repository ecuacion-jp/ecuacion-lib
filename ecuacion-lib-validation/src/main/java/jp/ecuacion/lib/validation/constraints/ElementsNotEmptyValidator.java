/*
 * Copyright © 2012 ecuacion.jp (info@ecuacion.jp)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package jp.ecuacion.lib.validation.constraints;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code ElementsNotEmpty}.
 */
public class ElementsNotEmptyValidator implements ConstraintValidator<ElementsNotEmpty, Object> {

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable ElementsNotEmpty constraintAnnotation) {}

  /**
   * Checks if an array, a {@code Collection} or a {@code Map} has at least one element.
   *
   * <p>{@code null} and an array / {@code Collection} / {@code Map} of size {@code 0}
   *     are invalid.</p>
   */
  @Override
  public boolean isValid(@Nullable Object value, @Nullable ConstraintValidatorContext context) {
    if (value == null) {
      return false;
    }

    // Covers arrays of primitives (like int[]) as well as arrays of objects.
    if (value.getClass().isArray()) {
      return Array.getLength(value) > 0;
    }

    if (value instanceof Collection<?> collection) {
      return !collection.isEmpty();
    }

    if (value instanceof Map<?, ?> map) {
      return !map.isEmpty();
    }

    throw new IllegalArgumentException(
        "@ElementsNotEmpty can only be used on an array, a Collection or a Map. Actual type: "
            + value.getClass());
  }
}
