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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidator;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for {@code NotPatternWhen}.
 */
public class NotPatternWhenValidator extends ValidateWhenValidator<NotPatternWhen, Object> {

  // Compiled once in initialize() rather than per isValid() call: the regexp is annotation
  // (developer) input and immutable after initialize(), so sharing it across threads is safe.
  // Put anything to avoid null error. Replaced in initialize().
  private Pattern pattern = Pattern.compile("");

  /**
   * Initializes an instance.
   *
   * <p>{@code @Nullable} on the parameter is for Eclipse null analysis compatibility;
   *     see package {@link jp.ecuacion.lib.validation.constraints} for details.</p>
   */
  @Override
  public void initialize(@Nullable NotPatternWhen annotation) {
    Objects.requireNonNull(annotation);
    super.initialize(annotation.message(), annotation.propertyPath(),
        annotation.conditionPropertyPath(), annotation.conditionOperator(),
        annotation.conditionValueString(), annotation.conditionValuePatternRegexp(),
        annotation.conditionValuePropertyPath(), annotation.conditionValueBoolean(),
        annotation.conditionValueState(), annotation.conditionValueRange(),
        annotation.conditions(), annotation.oppositeWhenConditionNotSatisfied());

    this.pattern = Pattern.compile(annotation.regexp());
  }

  @Override
  protected boolean isValid(@Nullable Object valueOfField) {
    if (!(valueOfField instanceof CharSequence s)) {
      throw new RuntimeException("The data type of propertyPath must be CharSequence.");
    }

    Matcher m = pattern.matcher(s);

    // full match, in the same way as @Pattern and @PatternWithDescription
    return !m.matches();
  }

  @Override
  protected boolean emptyValueIsAlwaysValid() {
    return true;
  }

}
