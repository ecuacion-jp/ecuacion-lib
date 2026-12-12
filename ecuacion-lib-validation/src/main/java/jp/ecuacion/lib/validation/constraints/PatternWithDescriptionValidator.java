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
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

/**
 * Checks if a string matches specified regular expression.
 */
public class PatternWithDescriptionValidator
    implements ConstraintValidator<PatternWithDescription, CharSequence> {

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
  public void initialize(@Nullable PatternWithDescription annotation) {
    Objects.requireNonNull(annotation);
    pattern = Pattern.compile(annotation.regexp());
  }

  /**
   * Checks if a string matches specified standard expression.
   * 
   * <p>{@code null} is valid following to the specification of Jakarta EE.<br>
   * An empty string ({@code ""}) is also valid.<br>
   * A whitespace-only string like {@code " "} is not treated as an empty string,
   * so it is invalid if it doesn't match the standard expression.</p>
   */
  @Override
  public boolean isValid(@Nullable CharSequence value,
      @Nullable ConstraintValidatorContext context) {

    // true if value is null or an empty string ("")
    if (StringUtils.isEmpty(value)) {
      return true;
    }

    Objects.requireNonNull(value);
    Matcher m = pattern.matcher(value);
    return m.matches();
  }
}
