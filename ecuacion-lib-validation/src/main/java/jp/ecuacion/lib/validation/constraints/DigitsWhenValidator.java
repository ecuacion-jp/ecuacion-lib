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

import java.math.BigDecimal;
import java.util.Objects;
import jp.ecuacion.lib.validation.constraints.internal.BigDecimalStringUtil;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidator;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code DigitsWhen}.
 *
 * <p>The value is checked in the same way as Hibernate Validator's {@code @Digits}
 *     validators.</p>
 */
public class DigitsWhenValidator extends ValidateWhenValidator<DigitsWhen, Object> {

  private int maxIntegerLength;
  private int maxFractionLength;

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable DigitsWhen annotation) {
    Objects.requireNonNull(annotation);
    super.initialize(annotation.message(), annotation.propertyPath(),
        annotation.conditionPropertyPath(), annotation.conditionOperator(),
        annotation.conditionValueString(), annotation.conditionValuePatternRegexp(),
        annotation.conditionValuePropertyPath(), annotation.conditionValueBoolean(),
        annotation.conditionValueState(), annotation.conditionValueRange(),
        annotation.conditions(), annotation.oppositeWhenConditionNotSatisfied());

    if (annotation.integer() < 0 || annotation.fraction() < 0) {
      throw new IllegalArgumentException(
          "'integer' and 'fraction' of @DigitsWhen cannot be negative.");
    }

    maxIntegerLength = annotation.integer();
    maxFractionLength = annotation.fraction();
  }

  /**
   * Checks if the numbers of the integer digits and the fraction digits are within the limits.
   *
   * <p>A value which cannot be read as a number is invalid.</p>
   */
  @Override
  protected boolean isValid(Object valueOfField) {
    Boolean within = isWithinDigits(valueOfField);
    return within != null && within;
  }

  /**
   * Checks if the numbers of the digits exceed the limits.
   *
   * <p>A value which cannot be read as a number is invalid here too,
   *     not regarded as exceeding the limits.</p>
   */
  @Override
  protected boolean isValidWhenConditionNotSatisfied(Object valueOfField) {
    Boolean within = isWithinDigits(valueOfField);
    return within != null && !within;
  }

  /**
   * Returns whether the numbers of the digits are within the limits,
   *     or {@code null} if the value cannot be read as a number.
   */
  private @Nullable Boolean isWithinDigits(Object valueOfField) {
    BigDecimal bd;
    if (valueOfField instanceof BigDecimal b) {
      bd = b;

    } else if (valueOfField instanceof CharSequence cs) {
      // A value sent by end users: read with the limits of the length and the scale.
      BigDecimal parsed = BigDecimalStringUtil.parseOrNull(cs.toString());
      if (parsed == null) {
        return null;
      }

      bd = parsed;

    } else if (valueOfField instanceof Number) {
      try {
        bd = new BigDecimal(valueOfField.toString());

      } catch (NumberFormatException e) {
        // like NaN or infinity of Double / Float
        return null;
      }

    } else {
      throw new RuntimeException(
          "The data type of propertyPath must be Number or CharSequence.");
    }

    bd = bd.stripTrailingZeros();
    int integerLength = bd.precision() - bd.scale();
    int fractionLength = bd.scale() < 0 ? 0 : bd.scale();

    return integerLength <= maxIntegerLength && fractionLength <= maxFractionLength;
  }

  @Override
  protected boolean emptyValueIsAlwaysValid() {
    return true;
  }
}
