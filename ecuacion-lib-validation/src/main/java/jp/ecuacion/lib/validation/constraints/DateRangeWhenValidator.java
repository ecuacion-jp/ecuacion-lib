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
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import jp.ecuacion.lib.validation.constraints.internal.DateRange;
import jp.ecuacion.lib.validation.constraints.internal.DateStringFormatterUtil;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidator;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code DateRangeWhen}.
 *
 * <p>The current date and time for {@code "now"} is obtained from the {@code ClockProvider}
 *     of the {@code ConstraintValidatorContext}, or from the system clock when the context
 *     is not available.</p>
 */
public class DateRangeWhenValidator extends ValidateWhenValidator<DateRangeWhen, Object> {

  // Created once in initialize(): the bounds and the format are annotation (developer) input
  // and immutable after initialize(), so sharing them across threads is safe.
  // Put anything to avoid null error. Replaced in initialize().
  private DateRange range = new DateRange("", "now", true, "", true, true);
  private DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable DateRangeWhen annotation) {
    Objects.requireNonNull(annotation);
    super.initialize(annotation.message(), annotation.propertyPath(),
        annotation.conditionPropertyPath(), annotation.conditionOperator(),
        annotation.conditionValueString(), annotation.conditionValuePatternRegexp(),
        annotation.conditionValuePropertyPath(), annotation.conditionValueBoolean(),
        annotation.conditionValueState(), annotation.conditionValueRange(),
        annotation.conditions(), annotation.oppositeWhenConditionNotSatisfied());

    range = new DateRange("@DateRangeWhen", annotation.min(), annotation.minInclusive(),
        annotation.max(), annotation.maxInclusive(), true);
    formatter = DateStringFormatterUtil.createStrictFormatter(annotation.format());
  }

  @Override
  protected boolean isValid(Object valueOfField) {
    return isValidWithContext(valueOfField, null);
  }

  /**
   * Checks if the value is within the range.
   *
   * <p>A {@code CharSequence} value which cannot be read is invalid.</p>
   */
  @Override
  protected boolean isValidWithContext(Object valueOfField,
      @Nullable ConstraintValidatorContext context) {
    Integer position = range.position(valueOfField, clock(context), formatter);
    return position != null && position == 0;
  }

  @Override
  protected boolean isValidWhenConditionNotSatisfied(Object valueOfField) {
    return isValidWhenConditionNotSatisfiedWithContext(valueOfField, null);
  }

  /**
   * Checks if the value is out of the range.
   *
   * <p>A {@code CharSequence} value which cannot be read is invalid here too,
   *     not regarded as out of the range.</p>
   */
  @Override
  protected boolean isValidWhenConditionNotSatisfiedWithContext(Object valueOfField,
      @Nullable ConstraintValidatorContext context) {
    Integer position = range.position(valueOfField, clock(context), formatter);
    return position != null && position != 0;
  }

  private static Clock clock(@Nullable ConstraintValidatorContext context) {
    return context == null ? Clock.system(ZoneId.systemDefault())
        : context.getClockProvider().getClock();
  }

  @Override
  protected boolean emptyValueIsAlwaysValid() {
    return true;
  }
}
