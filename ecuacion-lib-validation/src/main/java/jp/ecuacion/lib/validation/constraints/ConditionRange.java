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

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Specifies a range of the condition value of {@code When} validators
 *     ({@code conditionValueRange} and {@link Condition#valueRange()}).
 *
 * <p>The condition is satisfied when the value of {@code conditionPropertyPath} is within
 *     the range (or out of the range with {@code conditionOperator = NOT_EQUAL_TO}).
 *     Specify {@code min}, {@code max} or both. Each bound is inclusive by default.</p>
 *
 * <p>Whether the range is of numbers or of dates is decided by the datatype of
 *     {@code conditionPropertyPath}.</p>
 *
 * <ul>
 * <li>Numbers ({@code BigDecimal}, {@code BigInteger}, {@code Long}, {@code Integer},
 *     {@code Short}, {@code Byte}, {@code Double}, {@code Float}): the bounds are read with
 *     {@code new BigDecimal(String)} (like {@code "18"} or {@code "-1.5"}).</li>
 * <li>Dates and times ({@code LocalDate}, {@code LocalDateTime}, {@code LocalTime},
 *     {@code OffsetDateTime}, {@code ZonedDateTime}, {@code Instant}): the bounds are read
 *     in the ISO 8601 format of the datatype (like {@code "2025-04-01"} for
 *     {@code LocalDate}, {@code "2025-04-01T09:00:00+09:00"} for {@code OffsetDateTime}).
 *     </li>
 * <li>{@code CharSequence} (like {@code String}): the value is read as a number when the bounds
 *     are numbers, and otherwise as a {@code LocalDate} or a {@code LocalDateTime}
 *     in the ISO 8601 format, in the same format as the bounds.
 *     A number out of the limits of the length and the scale (see {@link BigDecimalString})
 *     cannot be read, and is not within the range.</li>
 * </ul>
 *
 * <p>For dates and times, {@code "now"} can also be specified as a bound, with an amount
 *     added in the ISO 8601 format (like {@code "now+P1D"} or {@code "now-P18Y"}), in the same
 *     way as {@link DateRangeWhen#min()}. The current date and time is obtained from
 *     the {@code ClockProvider} of Jakarta Validation. A {@code CharSequence} value is read
 *     as a {@code LocalDate} for {@code "now"}. In the message, such a bound is shown as
 *     the date and time it means.</p>
 *
 * <p>{@code null} and a value which cannot be read (like {@code ""}) are not within the range,
 *     in the same way as {@code conditionValuePatternRegexp} does not match {@code null}.
 *     So with {@code NOT_EQUAL_TO}, the condition is satisfied when the value is {@code null}.
 *     To skip the validation when the value is empty, add the condition
 *     {@code conditionValueState = NOT_EMPTY} to {@code conditions}.</p>
 */
@Target({})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ConditionRange {

  /**
   * Specifies the lower bound of the range.
   *
   * <p>An empty string (default) means no lower bound.
   *     At least one of {@code min} and {@code max} must be specified.</p>
   *
   * @return the lower bound
   */
  String min() default "";

  /**
   * Specifies whether the lower bound is inclusive.
   *
   * @return {@code true} (default) if the value can be equal to {@code min}
   */
  boolean minInclusive() default true;

  /**
   * Specifies the upper bound of the range.
   *
   * <p>An empty string (default) means no upper bound.
   *     At least one of {@code min} and {@code max} must be specified.</p>
   *
   * @return the upper bound
   */
  String max() default "";

  /**
   * Specifies whether the upper bound is inclusive.
   *
   * @return {@code true} (default) if the value can be equal to {@code max}
   */
  boolean maxInclusive() default true;
}
