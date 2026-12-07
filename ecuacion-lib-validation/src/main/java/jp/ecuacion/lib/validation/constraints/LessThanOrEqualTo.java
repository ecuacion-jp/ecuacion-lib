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
import jp.ecuacion.lib.validation.constraints.LessThanOrEqualTo.LessThanOrEqualToList;
import jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString;

/**
 * Is valid when the value of {@code propertyPath} is 
 *     less than or equal to the value of {@code baselinePropertyPath}.
 * 
 * <p>It returns valid when the value of {@code propertyPath} 
 *     or {@code baselinePropertyPath} is {@code null} or an empty string.</p>
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(LessThanOrEqualToList.class)
@Documented
@Constraint(validatedBy = {LessThanOrEqualToValidator.class})
public @interface LessThanOrEqualTo {

  /** Is the propertyPath being compared. */
  @PropertyPathAttribute
  String[] propertyPath();

  /** Is the propertyPath of the baseline for comparison. */
  @PropertyPathAttribute
  String baselinePropertyPath();

  /** 
   * Offers conversion to designated type from string value before comparing values.
   * 
   * <p>Default value is {@code NONE}, which means no conversions executed.</p>
   *
   * <p>When a value cannot be converted (like {@code "abc"} for {@code NUMBER}),
   *     the values are not compared, and a violation with the message of
   *     {@link BigDecimalString} ({@code NUMBER}) or {@link DateString} ({@code DATE})
   *     is created for the property whose value cannot be converted.
   *     The strings accepted are the same as those validators,
   *     so they don't have to be specified together.
   *     (You can specify {@link IntegerString} in addition to restrict the values to integers.
   *     In that case both messages are shown for a value which is not a number.)</p>
   */
  TypeConversionFromString typeConversionFromString() default TypeConversionFromString.NONE;

  /**
   * Stores DateTimeFormatter format for type conversion from string to Date.
   * It's referred only when typeConversionFromString == DATE.
   * 
   * <p>The date is parsed strictly in the same way as {@link DateString#format()},
   *     so a date which does not exist (like {@code 2026-02-30}) cannot be converted.</p>
   *
   * <p>Default value is "yyyy-MM-dd".</p>
   */
  String typeConversionDateFormat() default "yyyy-MM-dd";

  /** 
   * Returns message ID.
   * 
   * @return message ID
   */
  String message() default "{jp.ecuacion.lib.validation.constraints.LessThanOrEqualTo.message}";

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

  /**
   * Defines several {@link LessThanOrEqualTo} annotations on the same element.
   */
  @Target({ElementType.TYPE})
  @Retention(RetentionPolicy.RUNTIME)
  @Documented
  public @interface LessThanOrEqualToList {

    /**
     * Returns an array of {@link LessThanOrEqualTo}.
     */
    LessThanOrEqualTo[] value();
  }
}
