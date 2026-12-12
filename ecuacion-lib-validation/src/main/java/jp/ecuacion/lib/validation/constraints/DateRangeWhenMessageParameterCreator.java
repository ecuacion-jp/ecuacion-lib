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

import jakarta.validation.ConstraintViolation;
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.core.util.PropertyPathUtil;
import jp.ecuacion.lib.validation.constraints.internal.DateRange;
import jp.ecuacion.lib.validation.constraints.internal.DateStringFormatterUtil;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidatorMessageParameterCreator;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Is a kind of ValidatorMessageParameterCreator.
 *
 * <p>In addition to the parameters for the condition, it creates {@code range},
 *     which describes the range like "on or after 2025-04-01 and before 2026-04-01".
 *     It is built from the message parts {@code min.inclusive}, {@code min.exclusive},
 *     {@code max.inclusive}, {@code max.exclusive} and {@code range}, and for {@code "now"},
 *     {@code min.now.inclusive} and the like, which use the words of {@code @Future},
 *     {@code @FutureOrPresent}, {@code @Past} and {@code @PastOrPresent}.
 *     When both bounds are specified, the {@code .conjunctive} form of the {@code min} part
 *     is used, since some languages (like Japanese) need a different form
 *     before the {@code max} part.</p>
 *
 * <p>A bound with an amount (like {@code "now+P1D"}) is shown as the date and time
 *     it means, and a date-time is shown with a space instead of {@code T}
 *     (see {@link DateRange#displayString}). The date and time is obtained from the system
 *     clock, not from {@code ClockProvider}, since it is not available here.</p>
 */
public class DateRangeWhenMessageParameterCreator
    extends ValidateWhenValidatorMessageParameterCreator {

  private static final String RANGE = "range";

  @Override
  public Map<@NonNull String, @Nullable Object> create(ConstraintViolation<?> cv,
      Map<@NonNull String, @Nullable Object> paramMap) {
    Map<@NonNull String, @Nullable Object> result = super.create(cv, paramMap);

    String prefix = paramMap.get("annotation") + ".messagePart.";
    String min = (String) Objects.requireNonNull(paramMap.get("min"));
    String max = (String) Objects.requireNonNull(paramMap.get("max"));
    boolean minInclusive = Boolean.TRUE.equals(paramMap.get("minInclusive"));
    boolean maxInclusive = Boolean.TRUE.equals(paramMap.get("maxInclusive"));

    // The datatype of the validated field decides how a bound with an amount is shown.
    String[] propertyPaths = (String[]) Objects.requireNonNull(paramMap.get("propertyPath"));
    Object value = PropertyPathUtil.getValue(cv.getLeafBean(), propertyPaths[0]);
    DateTimeFormatter formatter = DateStringFormatterUtil
        .createStrictFormatter((String) Objects.requireNonNull(paramMap.get("format")));
    Clock clock = Clock.system(ZoneId.systemDefault());

    Arg minArg = Arg.message(prefix + "min." + now(min) + inclusiveOrExclusive(minInclusive)
        + (max.isEmpty() ? "" : ".conjunctive"), display(min, value, clock, formatter));
    Arg maxArg = Arg.message(prefix + "max." + now(max) + inclusiveOrExclusive(maxInclusive),
        display(max, value, clock, formatter));

    result.put(RANGE, min.isEmpty() ? maxArg
        : max.isEmpty() ? minArg : Arg.message(prefix + RANGE, minArg, maxArg));

    return result;
  }

  private static String display(String bound, @Nullable Object value, Clock clock,
      DateTimeFormatter formatter) {
    return bound.isEmpty() || DateRange.NOW.equals(bound) ? bound
        : DateRange.displayString(bound, value, clock, formatter);
  }

  private static String now(String bound) {
    return DateRange.NOW.equals(bound) ? "now." : "";
  }

  private static String inclusiveOrExclusive(boolean inclusive) {
    return inclusive ? "inclusive" : "exclusive";
  }
}
