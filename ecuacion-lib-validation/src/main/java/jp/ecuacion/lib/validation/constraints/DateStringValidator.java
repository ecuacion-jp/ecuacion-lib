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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import jp.ecuacion.lib.validation.constraints.internal.DateStringFormatterUtil;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code DateString}.
 *
 * <p>A string is valid if the value is an empty string ("")
 *     or it can be parsed to {@code LocalDate} with {@link DateString#format()}.
 *     The date is parsed strictly, so a date which does not exist
 *     (like {@code 2026-02-30} or {@code 2026-13-01}) is invalid.</p>
 *
 * <p>{@code null} and an empty string ({@code ""}) are valid in the same way as
 *     {@link IntegerStringValidator}.</p>
 */
public class DateStringValidator implements ConstraintValidator<DateString, String> {

  // Put anything to avoid null error. It's replaced in initialize.
  private DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;

  /**
   * Initializes an instance.
   *
   * <p>An invalid format throws {@code IllegalArgumentException}.</p>
   */
  @Override
  public void initialize(@Nullable DateString annotation) {
    formatter = DateStringFormatterUtil.createStrictFormatter(
        Objects.requireNonNull(annotation).format());
  }

  /**
   * Checks if a string is convertible to {@code LocalDate}.
   */
  @Override
  public boolean isValid(@Nullable String value, @Nullable ConstraintValidatorContext context) {
    // true if value is null or an empty string ("")
    if (StringUtils.isEmpty(value)) {
      return true;
    }

    try {
      LocalDate.parse(Objects.requireNonNull(value), formatter);
      return true;

    } catch (DateTimeParseException ex) {
      return false;
    }
  }
}
