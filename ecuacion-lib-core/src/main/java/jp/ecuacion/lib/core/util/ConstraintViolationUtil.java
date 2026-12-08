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
package jp.ecuacion.lib.core.util;

import jakarta.validation.ConstraintViolation;
import jp.ecuacion.lib.core.jakartavalidation.internal.BeanRootedConstraintViolation;

/**
 * Provides utility methods for {@link ConstraintViolation}.
 */
public final class ConstraintViolationUtil {

  private ConstraintViolationUtil() {}

  /**
   * Converts a violation of method or constructor validation
   *     ({@code jakarta.validation.executable.ExecutableValidator},
   *     used by method validation like Spring's {@code @Validated})
   *     to the form of a violation of bean validation.
   *
   * <p>The root bean of a violation of method validation is the object the method belongs to,
   *     and its property path starts with the method and the parameter (or the return value),
   *     like {@code register.form.checkIn}. ecuacion-lib resolves the items of a violation
   *     from its root bean and property path, so such a violation is converted as follows.
   *     {@link ExceptionUtil} converts violations by this method,
   *     so you don't need to call it before passing violations to {@link ExceptionUtil}.</p>
   *
   * <ul>
   * <li>A violation in a bean of a parameter or the return value (validated by {@code @Valid}):
   *     the bean (or the element of a container like {@code List<@Valid Form>})
   *     is the root bean, and the property path is relative to it (like {@code checkIn}).</li>
   * <li>A violation of a constraint placed at a parameter itself
   *     (like {@code @NotBlank String note}): the object the method belongs to
   *     is the root bean, and the property path is the name of the parameter
   *     (like {@code note}), so the {@code itemNameKey} is like {@code bookingService.note}.
   *     The name of the parameter is like {@code arg1} unless the class is compiled
   *     with {@code -parameters}.</li>
   * <li>The others (like a constraint placed at the return value itself,
   *     a cross-parameter constraint, an element of a container of values
   *     like {@code List<@NotBlank String>} or a parameter of a constructor)
   *     : the property path is empty, that is, the violation is not linked to any item.</li>
   * </ul>
   *
   * @param cv the violation
   * @return the converted violation, or {@code cv} itself when it's not a violation of
   *     method or constructor validation
   */
  public static ConstraintViolation<?> toBeanViolation(ConstraintViolation<?> cv) {
    return BeanRootedConstraintViolation.of(cv);
  }
}
