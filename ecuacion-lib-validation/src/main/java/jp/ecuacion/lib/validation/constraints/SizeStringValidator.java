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
 * Provides the validation logic for {@code SizeString}.
 */
public class SizeStringValidator implements ConstraintValidator<SizeString, CharSequence> {

  private int min;
  private int max;
  
  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable SizeString annotation) {
    Objects.requireNonNull(annotation);
    min = annotation.min();
    max = annotation.max();
  }

  /**
   * Checks if a string is allowable size.
   * 
   * <p>a string is valid if the value is null or it's size is within min and max.</p>
   * 
   * <p>An empty string ({@code ""}) is also valid.<br>
   *     An empty string is allowed because it's supposed to be used for fields in record, 
   *     which accepts values from external.
   *     HTML (and maybe others) cannot tell difference
   *     between an empty string ("") and null for number values.
   *     Otherwise we also want the information whether the empty value is submitted
   *     (= an empty string ("")) or not (= null).</p>
   */
  @Override
  public boolean isValid(@Nullable CharSequence value,
      @Nullable ConstraintValidatorContext context) {

    // true if value is null or an empty string ("")
    if (StringUtils.isEmpty(value)) {
      return true;
    }

    Objects.requireNonNull(value);

    return value.length() >= min && value.length() <= max;
  }
}
