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

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import jp.ecuacion.lib.core.annotation.PropertyPathAttribute;
import jp.ecuacion.lib.validation.constraints.AssertTrueWithMethodName.AssertTrueWithMethodNameList;

/**
 * Is valid when the return value of the method specified by {@code methodName} is {@code true}.
 *
 * <p>It is the class-level counterpart of {@link AssertTrueWithPropertyPath}, which is put on
 *     the method itself. Usually {@link AssertTrueWithPropertyPath} is enough. Use this one
 *     when {@code ConstraintViolation#getPropertyPath()} must not have the method name as
 *     its prefix, like when a {@code ConstraintViolation} is created for each field
 *     with {@code CreateMultipleConstraintViolationsConstraintValidatorFactory}.</p>
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(AssertTrueWithMethodNameList.class)
@Documented
@Constraint(validatedBy = {AssertTrueWithMethodNameValidator.class})
public @interface AssertTrueWithMethodName {

  /**
   * Is the array of propertyPath to which the constraint violation is associated
   *     when the validation fails.
   */
  @PropertyPathAttribute
  String[] propertyPath();

  /**
   * Specifies the method name you want to execute with string
   *     (like "isTestMethod") for {@code public boolean isTestMethod()}.
   *
   * <p>The return value of the specified method must be {@code boolean}.<br>
   *     The method can not have any arguments.</p>
   */
  String methodName();

  /**
   * Returns message. Required.
   */
  String message();

  /**
   * Returns groups.
   */
  Class<?>[] groups() default {};

  /**
   * Returns payload.
   */
  Class<? extends Payload>[] payload() default {};

  /**
   * Defines several {@link AssertTrueWithMethodName} annotations on the same element.
   */
  @Target({ElementType.TYPE})
  @Retention(RetentionPolicy.RUNTIME)
  @Documented
  public @interface AssertTrueWithMethodNameList {

    /**
     * Returns an array of {@link AssertTrueWithMethodName}.
     */
    AssertTrueWithMethodName[] value();
  }
}
