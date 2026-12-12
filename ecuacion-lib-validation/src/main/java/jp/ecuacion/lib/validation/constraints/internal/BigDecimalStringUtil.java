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

import java.math.BigDecimal;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Reads a string validated as a number into {@code BigDecimal} with limits of its size.
 *
 * <p>It's shared by the validators which read a string as a number
 *     ({@code BigDecimalString}, the comparison validators with
 *     {@code typeConversionFromString = NUMBER}, {@code NumberRangeWhen},
 *     {@code DigitsWhen} and {@code conditionValueRange} of the When validators),
 *     so that they accept the same strings.</p>
 *
 * <p>The string is a value sent by end users. {@code new BigDecimal(String)} takes time
 *     in proportion to the square of the number of digits
 *     (about 2 seconds for 400,000 digits), so a long string is not read.
 *     A string with a large exponent (like {@code 1E999999999}) is short and is read quickly,
 *     but the value would make the application run out of memory or time
 *     when it's converted after the validation
 *     (like {@code toPlainString()}, {@code setScale(2)} or {@code toBigInteger()}),
 *     so a value with a large scale is not accepted either.</p>
 */
public class BigDecimalStringUtil {

  /**
   * Is the maximum length of a string read as a number.
   *
   * <p>It's the same as the default of {@code maxNumberLength} of Jackson.</p>
   */
  public static final int MAX_LENGTH = 1000;

  /**
   * Is the maximum absolute value of the scale of a number.
   *
   * <p>A number in exponential notation is accepted, as with {@code new BigDecimal(String)}
   *     and {@code DecimalMin}, but only when the absolute value of its scale
   *     ({@code -3} for {@code 1E3}, {@code 3} for {@code 1E-3}) is up to this value.</p>
   */
  public static final int MAX_ABS_SCALE = 1000;

  /**
   * Prevents other classes from instantiating it.
   */
  private BigDecimalStringUtil() {}

  /**
   * Returns {@code value} read as {@code BigDecimal},
   *     or {@code null} when it cannot be read as a number.
   *
   * <p>It's read with {@code new BigDecimal(String)}, and is regarded as unreadable
   *     also when it's longer than {@link #MAX_LENGTH} characters,
   *     or the absolute value of its scale is larger than {@link #MAX_ABS_SCALE}.
   *     Commas are not removed here: remove them before calling it if they are allowed.</p>
   *
   * @param value the string to read
   * @return the number, or {@code null} when it cannot be read
   */
  public static @Nullable BigDecimal parseOrNull(String value) {
    Objects.requireNonNull(value);

    // Checked before parsing, since parsing a long string itself takes time.
    if (value.length() > MAX_LENGTH) {
      return null;
    }

    BigDecimal rtn;
    try {
      rtn = new BigDecimal(value);

    } catch (NumberFormatException ex) {
      return null;
    }

    return Math.abs((long) rtn.scale()) > MAX_ABS_SCALE ? null : rtn;
  }
}
