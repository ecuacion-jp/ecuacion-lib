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
import java.math.BigInteger;
import org.jspecify.annotations.Nullable;

/**
 * Holds a range of numbers and decides where a value is relative to the range.
 *
 * <p>Used by {@code @NumberRangeWhen} and the condition value range ({@code @ConditionRange}).
 *     The bounds are read with {@code new BigDecimal(String)}, as with {@code @DecimalMin}.
 *     A {@code CharSequence} value is read with {@link BigDecimalStringUtil#parseOrNull(String)},
 *     which has limits of the length and the scale, since it's a value sent by end users.</p>
 */
public class NumberRange {

  private final @Nullable BigDecimal min;
  private final boolean minInclusive;
  private final @Nullable BigDecimal max;
  private final boolean maxInclusive;

  /**
   * Constructs a new instance.
   *
   * @param annotationName the annotation name shown in the exception message
   * @param min the lower bound, or an empty string for no lower bound
   * @param minInclusive whether the lower bound is inclusive
   * @param max the upper bound, or an empty string for no upper bound
   * @param maxInclusive whether the upper bound is inclusive
   * @throws IllegalArgumentException when neither bound is specified,
   *     or a bound cannot be read as a number
   */
  public NumberRange(String annotationName, String min, boolean minInclusive, String max,
      boolean maxInclusive) {
    if (min.isEmpty() && max.isEmpty()) {
      throw new IllegalArgumentException(
          "At least one of 'min' and 'max' must be specified in " + annotationName + ".");
    }

    this.min = parseBound(annotationName, "min", min);
    this.minInclusive = minInclusive;
    this.max = parseBound(annotationName, "max", max);
    this.maxInclusive = maxInclusive;
  }

  /**
   * Returns whether both bounds (those specified) can be read as numbers.
   *
   * @param min the lower bound, or an empty string
   * @param max the upper bound, or an empty string
   * @return {@code true} if they are numbers
   */
  public static boolean isNumberRange(String min, String max) {
    return (min.isEmpty() || readable(min)) && (max.isEmpty() || readable(max));
  }

  private static boolean readable(String value) {
    return tryParse(value) != null;
  }

  private static @Nullable BigDecimal tryParse(String value) {
    try {
      return new BigDecimal(value);

    } catch (NumberFormatException e) {
      return null;
    }
  }

  private static @Nullable BigDecimal parseBound(String annotationName, String attributeName,
      String value) {
    if (value.isEmpty()) {
      return null;
    }

    try {
      return new BigDecimal(value);

    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("'" + attributeName + "' of " + annotationName
          + " must be a number readable with new BigDecimal(String): " + value, e);
    }
  }

  /**
   * Returns whether the datatype is one of the numeric datatypes this class supports.
   *
   * @param value the value
   * @return {@code true} if it is supported
   */
  public static boolean isSupportedNumber(Object value) {
    return value instanceof BigDecimal || value instanceof BigInteger || value instanceof Long
        || value instanceof Integer || value instanceof Short || value instanceof Byte
        || value instanceof Double || value instanceof Float;
  }

  /**
   * Returns where the value is relative to the range.
   *
   * <p>{@code NaN} cannot be read. The infinities are out of the range on the side
   *     which has a bound, and within the range on the side which does not.</p>
   *
   * @param value the value, one of the supported numeric datatypes or {@code CharSequence}
   * @return {@code -1} if below the range, {@code 1} if above, {@code 0} if within,
   *     or {@code null} if it cannot be read as a number
   * @throws RuntimeException when the datatype is not supported
   */
  public @Nullable Integer position(Object value) {
    BigDecimal bd;

    if (value instanceof Double || value instanceof Float) {
      double d = ((Number) value).doubleValue();
      if (Double.isNaN(d)) {
        return null;
      }

      if (Double.isInfinite(d)) {
        return d > 0 ? (max == null ? 0 : 1) : (min == null ? 0 : -1);
      }

      bd = BigDecimal.valueOf(d);

    } else {
      bd = toBigDecimal(value);
      if (bd == null) {
        return null;
      }
    }

    if (min != null) {
      int cmp = bd.compareTo(min);
      if (cmp < 0 || (cmp == 0 && !minInclusive)) {
        return -1;
      }
    }

    if (max != null) {
      int cmp = bd.compareTo(max);
      if (cmp > 0 || (cmp == 0 && !maxInclusive)) {
        return 1;
      }
    }

    return 0;
  }

  private static @Nullable BigDecimal toBigDecimal(Object value) {
    if (value instanceof BigDecimal bd) {
      return bd;

    } else if (value instanceof BigInteger bi) {
      return new BigDecimal(bi);

    } else if (value instanceof Long || value instanceof Integer || value instanceof Short
        || value instanceof Byte) {
      return BigDecimal.valueOf(((Number) value).longValue());

    } else if (value instanceof CharSequence cs) {
      // Read in the same way as Hibernate Validator's DecimalMin / DecimalMax validators
      // for CharSequence: a value which cannot be read is invalid. Commas are not removed.
      // A value out of the limits of BigDecimalStringUtil is also regarded as unreadable.
      return BigDecimalStringUtil.parseOrNull(cs.toString());

    } else {
      throw new RuntimeException("The data type must be one of BigDecimal, BigInteger, Long, "
          + "Integer, Short, Byte, Double, Float and CharSequence: " + value.getClass());
    }
  }
}
