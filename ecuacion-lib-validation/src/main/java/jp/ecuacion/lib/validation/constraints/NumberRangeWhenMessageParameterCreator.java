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
import java.util.Map;
import java.util.Objects;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidatorMessageParameterCreator;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Is a kind of ValidatorMessageParameterCreator.
 *
 * <p>In addition to the parameters for the condition, it creates {@code range},
 *     which describes the range like "greater than or equal to 1 and less than 10".
 *     It is built from the message parts {@code min.inclusive}, {@code min.exclusive},
 *     {@code max.inclusive}, {@code max.exclusive} and {@code range}.
 *     When both bounds are specified, the {@code .conjunctive} form of the {@code min} part
 *     is used, since some languages (like Japanese) need a different form
 *     before the {@code max} part.</p>
 */
public class NumberRangeWhenMessageParameterCreator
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

    Arg minArg = Arg.message(prefix + "min." + inclusiveOrExclusive(minInclusive)
        + (max.isEmpty() ? "" : ".conjunctive"), min);
    Arg maxArg = Arg.message(prefix + "max." + inclusiveOrExclusive(maxInclusive), max);

    result.put(RANGE, min.isEmpty() ? maxArg
        : max.isEmpty() ? minArg : Arg.message(prefix + RANGE, minArg, maxArg));

    return result;
  }

  private static String inclusiveOrExclusive(boolean inclusive) {
    return inclusive ? "inclusive" : "exclusive";
  }
}
