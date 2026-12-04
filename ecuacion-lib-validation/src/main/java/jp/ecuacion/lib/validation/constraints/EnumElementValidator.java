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
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code EnumElement}.
 */
public class EnumElementValidator implements ConstraintValidator<EnumElement, String> {

  // Put anything to avoid null error.
  private Class<?> enumClass = EnumElementValidator.class;

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable EnumElement annotation) {
    Objects.requireNonNull(annotation);
    enumClass = annotation.enumClass();
  }

  /**
   * Checks if an enum value exists.
   * 
   * <p>{@code Null} is valid following to the specification of Jakarta EE.<br>
   * An empty string ({@code ""}) is also valid.</p>
   */
  @Override
  public boolean isValid(@Nullable String value, @Nullable ConstraintValidatorContext context) {
    
    // true if value is null or an empty string ("")
    if (StringUtils.isEmpty(value)) {
      return true;
    }

    try {
      // Check if designated class is an enum class.
      if (!enumClass.isEnum()) {
        throw new RuntimeException(
            "A class is found. An enum is supposed to be found: " + enumClass.getCanonicalName());
      }

      // Check if designated enum class has hasEnumFromName method.
      Object[] objs = enumClass.getEnumConstants();
      for (Object obj : Objects.requireNonNull(objs)) {
        if (obj.toString().equals(value)) {
          return true;
        }
      }

      return false;

    } catch (Exception ex) {
      throw new RuntimeException(ex);
    }
  }
}
