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

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.CONSTRUCTOR;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Checks if a string is convertible to {@code BigDecimal}.
 *
 * <p>Use this for a number which may have a fractional part (like {@code 1,234.5}).
 *     For an integer use {@link IntegerString} or {@link LongString}.</p>
 *
 * <p>A string is valid when {@code new BigDecimal(String)} can read it after commas are
 *     removed, within the following limits. They prevent a value sent by end users from
 *     taking a long time to be read, or to be converted by the application after the
 *     validation.</p>
 *
 * <ul>
 * <li>The length (after commas are removed) is up to
 *     {@value jp.ecuacion.lib.validation.constraints.internal.BigDecimalStringUtil#MAX_LENGTH} characters.</li>
 * <li>The absolute value of the scale is up to
 *     {@value jp.ecuacion.lib.validation.constraints.internal.BigDecimalStringUtil#MAX_ABS_SCALE}. Exponential notation is accepted
 *     (like {@code 1E3}), but {@code 1E999999999} is invalid.</li>
 * </ul>
 *
 * <p>The same limits apply to the other validators which read a string as a number
 *     ({@code typeConversionFromString = NUMBER} of the comparison validators,
 *     {@link NumberRangeWhen}, {@link DigitsWhen} and {@link ConditionRange}).</p>
 * 
 * @see BigDecimalStringValidator
 */
@Target({METHOD, FIELD, ANNOTATION_TYPE, CONSTRUCTOR, PARAMETER})
@Retention(RUNTIME)
@Documented
@Constraint(validatedBy = {BigDecimalStringValidator.class})
public @interface BigDecimalString {

  /** 
   * Returns message ID.
   * 
   * @return message ID
   */
  String message() default "{jp.ecuacion.lib.validation.constraints.BigDecimalString.message}";

  /** 
   * Returns groups.
   * 
   * @return groups
   */
  Class<?>[] groups() default {};

  /** 
   * Returns payload.
   * 
   * @return payload
   */
  Class<? extends Payload>[] payload() default {};
}
