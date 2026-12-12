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

import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;
import jp.ecuacion.lib.core.jakartavalidation.constraints.MultiplePropertyPathsValidator;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code AssertTrueWithPropertyPath}.
 */
public class AssertTrueWithPropertyPathValidator
    extends MultiplePropertyPathsValidator<AssertTrueWithPropertyPath, Object> {

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable AssertTrueWithPropertyPath annotation) {
    Objects.requireNonNull(annotation);
    super.initialize(annotation.message(), annotation.propertyPath());
  }

  /**
   * Checks if the return value of the method is not {@code false}.
   *
   * <p>{@code null} is valid, as with {@code jakarta.validation.constraints.AssertTrue}.</p>
   */
  @Override
  protected boolean internalIsValid(Object value, @Nullable ConstraintValidatorContext context) {
    Boolean bl = (Boolean) value;
    return !Boolean.FALSE.equals(bl);
  }
}
