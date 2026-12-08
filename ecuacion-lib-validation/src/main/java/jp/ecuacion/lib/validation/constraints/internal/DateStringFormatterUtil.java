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
package jp.ecuacion.lib.validation.constraints.internal;

import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;

/**
 * Creates {@code DateTimeFormatter} to parse a date string strictly.
 *
 * <p>It's shared by {@code DateStringValidator} and the comparison validators
 *     with {@code typeConversionFromString = DATE}, so that they accept the same strings.</p>
 */
public class DateStringFormatterUtil {

  /**
   * Prevents other classes from instantiating it.
   */
  private DateStringFormatterUtil() {}

  /**
   * Returns a {@code DateTimeFormatter} of {@code format} with {@code ResolverStyle.STRICT}.
   *
   * <p>{@code ResolverStyle.STRICT} rejects a date which does not exist
   *     (like {@code 2026-02-30}), which {@code ResolverStyle.SMART}
   *     (the default of {@code DateTimeFormatter.ofPattern}) resolves to the last day
   *     of the month.
   *     Since {@code STRICT} needs the era to resolve {@code yyyy} (year-of-era),
   *     the era defaults to CE so that {@code yyyy} can be used as well as {@code uuuu}.</p>
   *
   * @param format the pattern of {@code DateTimeFormatter}
   * @return DateTimeFormatter
   * @throws IllegalArgumentException when {@code format} is invalid
   */
  public static DateTimeFormatter createStrictFormatter(String format) {
    return new DateTimeFormatterBuilder().appendPattern(format)
        .parseDefaulting(ChronoField.ERA, 1).toFormatter()
        .withResolverStyle(ResolverStyle.STRICT);
  }
}
