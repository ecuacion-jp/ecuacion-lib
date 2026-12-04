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
import java.util.Locale;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code BooleanString}.
 */
public class BooleanStringValidator implements ConstraintValidator<BooleanString, String> {

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable BooleanString constraintAnnotation) {}

  /**
   * Checks if a string is convertible to {@code Boolean}.
   * 
   * <p>Valid strings are as follows. <br>
   * (case-insensitive, the specification follows to 
   * "apache-commons-lang:BooleanUtils.toBoolean(String)", but "○" and "×" are added.))</p>
   * 
   * <ul>
   * <li>treated as {@code true} : 
   *     {@code true}, {@code t}, {@code on}, {@code yes}, {@code y}, {@code ○}</li>
   * <li>treated as {@code false}: 
   *     {@code false}, {@code f}, {@code off}, {@code no}, {@code n}, {@code ×}</li>
   * </ul>
   * 
   * <p>{@code null} is valid following to the specification of Jakarta EE.<br>
   * An empty string ({@code ""}) is also valid.</p>
   */
  @Override
  public boolean isValid(@Nullable String value, @Nullable ConstraintValidatorContext context) {

    // true if value is null or an empty string ("")
    if (StringUtils.isEmpty(value)) {
      return true;
    }

    Objects.requireNonNull(value);

    String[] allowedLowerCaseStrings =
        new String[] {"true", "false", "on", "off", "yes", "no", "t", "f", "y", "n", "○", "×"};

    for (String keyword : allowedLowerCaseStrings) {
      if (keyword.equals(value.toLowerCase(Locale.ROOT))) {
        return true;
      }
    }

    return false;
  }
}
