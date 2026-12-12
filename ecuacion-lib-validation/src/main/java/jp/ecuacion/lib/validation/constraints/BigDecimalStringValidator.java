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

import jp.ecuacion.lib.validation.constraints.internal.AbstractNumberStringValidator;
import jp.ecuacion.lib.validation.constraints.internal.BigDecimalStringUtil;

/**
 * Provides the validation logic for {@code BigDecimalString}.
 *
 * <p>A string is valid if the value is an empty string ("")
 *     or {@code new BigDecimal(String)} does not throw an exception.
 *     So the formats {@code BigDecimal} accepts (like {@code 1.5}, {@code -0.5}, {@code +1}
 *     and {@code 1E3}) are valid.
 *     But a string longer than {@value BigDecimalStringUtil#MAX_LENGTH} characters
 *     (after commas are removed), or a number the absolute value of whose scale is larger
 *     than {@value BigDecimalStringUtil#MAX_ABS_SCALE} (like {@code 1E999999999}), is invalid
 *     (see {@link BigDecimalStringUtil}).</p>
 *
 * <p>Comma-separated values are acceptable. This validator removes commas before checking.
 *     This does not check the positions of the commas are correct.</p>
 *
 * <p>Valid strings are: "{@code 123}", "{@code 1,234.5}", "{@code -0.5}"</p>
 *
 * <p>{@code null} and an empty string ({@code ""}) are valid in the same way as
 *     {@link IntegerStringValidator}.</p>
 */
public class BigDecimalStringValidator extends AbstractNumberStringValidator<BigDecimalString> {

  @Override
  protected void parseNumber(String value) {
    if (BigDecimalStringUtil.parseOrNull(value) == null) {
      throw new NumberFormatException("Cannot be read as a number within the limits.");
    }
  }
}
