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

import java.util.Objects;
import jp.ecuacion.lib.validation.constraints.internal.NumberRange;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidator;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code NumberRangeWhen}.
 */
public class NumberRangeWhenValidator extends ValidateWhenValidator<NumberRangeWhen, Object> {

  // Created once in initialize(): min and max are annotation (developer) input and immutable
  // after initialize(), so sharing them across threads is safe.
  // Put anything to avoid null error. Replaced in initialize().
  private NumberRange range = new NumberRange("", "0", true, "", true);

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable NumberRangeWhen annotation) {
    Objects.requireNonNull(annotation);
    super.initialize(annotation.message(), annotation.propertyPath(),
        annotation.conditionPropertyPath(), annotation.conditionOperator(),
        annotation.conditionValueString(), annotation.conditionValuePatternRegexp(),
        annotation.conditionValuePropertyPath(), annotation.conditionValueBoolean(),
        annotation.conditionValueState(), annotation.conditionValueRange(),
        annotation.conditions(), annotation.oppositeWhenConditionNotSatisfied());

    range = new NumberRange("@NumberRangeWhen", annotation.min(), annotation.minInclusive(),
        annotation.max(), annotation.maxInclusive());
  }

  /**
   * Checks if the value is within the range.
   *
   * <p>A value which cannot be read as a number is invalid.</p>
   */
  @Override
  protected boolean isValid(Object valueOfField) {
    Integer position = position(valueOfField);
    return position != null && position == 0;
  }

  /**
   * Checks if the value is out of the range.
   *
   * <p>A value which cannot be read as a number is invalid here too,
   *     not regarded as out of the range.</p>
   */
  @Override
  protected boolean isValidWhenConditionNotSatisfied(Object valueOfField) {
    Integer position = position(valueOfField);
    return position != null && position != 0;
  }

  private @Nullable Integer position(Object valueOfField) {
    if (!NumberRange.isSupportedNumber(valueOfField)
        && !(valueOfField instanceof CharSequence)) {
      throw new RuntimeException("The data type of propertyPath must be one of BigDecimal, "
          + "BigInteger, Long, Integer, Short, Byte, Double, Float and CharSequence.");
    }

    return range.position(valueOfField);
  }

  @Override
  protected boolean emptyValueIsAlwaysValid() {
    return true;
  }
}
