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

import static org.assertj.core.api.Assertions.assertThat;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValueState;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests for the validation logic ({@code isValid}) of each {@code @XxxWhen} validator.
 *
 * <p>Each test uses {@code conditionValueBoolean = true} with {@code cond = true}
 *     so the condition is always satisfied, allowing us to focus on the target field
 *     validation logic only.</p>
 */
@DisplayName("When validators - isValid logic")
@SuppressWarnings("SameNameButDifferent")
public class WhenValidatorsIsValidTest {

  private static final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  // -------------------------------------------------------------------------
  // EmptyWhen: field must be empty (null or "")
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@EmptyWhen")
  class EmptyWhenTests {

    @Test
    @DisplayName("null field passes (empty)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty)")
    void emptyStringPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @Test
    @DisplayName("non-empty field fails")
    void nonEmptyFails() {
      assertThat(validator.validate(new Bean("a", true))).hasSize(1);
    }

    @Test
    @DisplayName("\"[null]\" is an ordinary string, not null, and fails")
    void sentinelStringFails() {
      assertThat(validator.validate(new Bean("[null]", true))).hasSize(1);
    }

    @Test
    @DisplayName("empty CharSequence other than String passes (empty)")
    void emptyCharSequencePasses() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder(), true))).isEmpty();
    }

    @Test
    @DisplayName("non-empty CharSequence other than String fails")
    void nonEmptyCharSequenceFails() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("a"), true)))
          .hasSize(1);
    }

    @EmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}

    @EmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record CharSequenceBean(@Nullable CharSequence field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NotEmptyWhen: field must not be empty (null or a CharSequence of length 0)
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotEmptyWhen")
  class NotEmptyWhenTests {

    @Test
    @DisplayName("null fails")
    void nullFails() {
      assertThat(validator.validate(new Bean(null, true))).hasSize(1);
    }

    @Test
    @DisplayName("empty string fails")
    void emptyStringFails() {
      assertThat(validator.validate(new Bean("", true))).hasSize(1);
    }

    @Test
    @DisplayName("non-empty string passes")
    void nonEmptyPasses() {
      assertThat(validator.validate(new Bean("a", true))).isEmpty();
    }

    @Test
    @DisplayName("empty CharSequence other than String fails, as with @NotEmpty")
    void emptyCharSequenceFails() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder(), true)))
          .hasSize(1);
    }

    @Test
    @DisplayName("non-empty CharSequence other than String passes")
    void nonEmptyCharSequencePasses() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("a"), true)))
          .isEmpty();
    }

    @Test
    @DisplayName("condition EMPTY: empty CharSequence other than String satisfies the condition")
    void conditionEmptyCharSequence() {
      assertThat(validator.validate(new ConditionEmptyBean(null, new StringBuilder())))
          .hasSize(1);
      assertThat(validator.validate(new ConditionEmptyBean(null, new StringBuilder("a"))))
          .isEmpty();
    }

    @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}

    @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueState = ConditionValueState.EMPTY)
    private static record ConditionEmptyBean(@Nullable String field, CharSequence cond) {}

    @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record CharSequenceBean(@Nullable CharSequence field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // TrueWhen: field must be true
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@TrueWhen")
  class TrueWhenTests {

    @Test
    @DisplayName("true passes")
    void truePasses() {
      assertThat(validator.validate(new Bean(true, true))).isEmpty();
    }

    @Test
    @DisplayName("false fails")
    void falseFails() {
      assertThat(validator.validate(new Bean(false, true))).hasSize(1);
    }

    @Test
    @DisplayName("null passes (null is always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @TrueWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable Boolean field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // FalseWhen: field must be false
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@FalseWhen")
  class FalseWhenTests {

    @Test
    @DisplayName("false passes")
    void falsePasses() {
      assertThat(validator.validate(new Bean(false, true))).isEmpty();
    }

    @Test
    @DisplayName("true fails")
    void trueFails() {
      assertThat(validator.validate(new Bean(true, true))).hasSize(1);
    }

    @Test
    @DisplayName("null passes (null is always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @FalseWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable Boolean field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NullWhen: field must be null
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NullWhen")
  class NullWhenTests {

    @Test
    @DisplayName("null passes")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("non-null field fails")
    void nonNullFails() {
      assertThat(validator.validate(new Bean("a", true))).hasSize(1);
    }

    @Test
    @DisplayName("empty string fails (empty string is not null)")
    void emptyStringFails() {
      assertThat(validator.validate(new Bean("", true))).hasSize(1);
    }

    @Test
    @DisplayName("\"[null]\" is an ordinary string, not null, and fails")
    void sentinelStringFails() {
      assertThat(validator.validate(new Bean("[null]", true))).hasSize(1);
    }

    @NullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NotNullWhen: field must not be null
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotNullWhen")
  class NotNullWhenTests {

    @Test
    @DisplayName("non-null field passes")
    void nonNullPasses() {
      assertThat(validator.validate(new Bean("a", true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty string is not null)")
    void emptyStringPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @Test
    @DisplayName("null fails")
    void nullFails() {
      assertThat(validator.validate(new Bean(null, true))).hasSize(1);
    }

    @Test
    @DisplayName("\"[null]\" is an ordinary string, not null, and passes")
    void sentinelStringPasses() {
      assertThat(validator.validate(new Bean("[null]", true))).isEmpty();
    }

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // StringWhen: field must be one of the specified strings
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@StringWhen")
  class StringWhenTests {

    @Test
    @DisplayName("field matching one of the specified strings passes")
    void matchingPasses() {
      assertThat(validator.validate(new Bean("expected", true))).isEmpty();
    }

    @Test
    @DisplayName("field not matching any specified string fails")
    void notMatchingFails() {
      assertThat(validator.validate(new Bean("other", true))).hasSize(1);
    }

    @Test
    @DisplayName("null field passes (empty values are always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty values are always valid)")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @StringWhen(propertyPath = "field", string = {"expected"},
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NotStringWhen: field must not be any of the specified strings
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotStringWhen")
  class NotStringWhenTests {

    @Test
    @DisplayName("field not matching any specified string passes")
    void notMatchingPasses() {
      assertThat(validator.validate(new Bean("other", true))).isEmpty();
    }

    @Test
    @DisplayName("field matching a specified string fails")
    void matchingFails() {
      assertThat(validator.validate(new Bean("forbidden", true))).hasSize(1);
    }

    @Test
    @DisplayName("null field passes (empty values are always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty values are always valid)")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @NotStringWhen(propertyPath = "field", string = {"forbidden"},
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // PatternWhen: field must match the pattern
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@PatternWhen")
  class PatternWhenTests {

    @Test
    @DisplayName("field matching the pattern passes")
    void matchingPasses() {
      assertThat(validator.validate(new Bean("123", true))).isEmpty();
    }

    @Test
    @DisplayName("field not matching the pattern fails")
    void notMatchingFails() {
      assertThat(validator.validate(new Bean("abc", true))).hasSize(1);
    }

    @Test
    @DisplayName("field matching only a part of the pattern fails (full match)")
    void partialMatchFails() {
      assertThat(validator.validate(new Bean("abc123", true))).hasSize(1);
    }

    @Test
    @DisplayName("null field passes (empty values are always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty values are always valid)")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @PatternWhen(propertyPath = "field", regexp = "\\d+",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NotPatternWhen: field must not match the pattern
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotPatternWhen")
  class NotPatternWhenTests {

    @Test
    @DisplayName("field not matching the pattern passes")
    void notMatchingPasses() {
      assertThat(validator.validate(new Bean("abc", true))).isEmpty();
    }

    @Test
    @DisplayName("field matching the pattern fails")
    void matchingFails() {
      assertThat(validator.validate(new Bean("123", true))).hasSize(1);
    }

    @Test
    @DisplayName("field matching only a part of the pattern passes (full match)")
    void partialMatchPasses() {
      assertThat(validator.validate(new Bean("abc123", true))).isEmpty();
    }

    @Test
    @DisplayName("null field passes (empty values are always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty values are always valid)")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", true))).isEmpty();
    }

    @NotPatternWhen(propertyPath = "field", regexp = "\\d+",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // ValueOfPropertyPathWhen: field must equal another field's value
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@ValueOfPropertyPathWhen")
  class ValueOfPropertyPathWhenTests {

    @Test
    @DisplayName("field equal to the reference field passes")
    void equalPasses() {
      assertThat(validator.validate(new Bean("abc", "abc", true))).isEmpty();
    }

    @Test
    @DisplayName("field not equal to the reference field fails")
    void notEqualFails() {
      assertThat(validator.validate(new Bean("abc", "xyz", true))).hasSize(1);
    }

    @Test
    @DisplayName("null field passes (empty values are always valid)")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, "abc", true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes (empty values are always valid)")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", "abc", true))).isEmpty();
    }

    @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "expected",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(
        @Nullable String field, @Nullable String expected, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // NotValueOfPropertyPathWhen: field must not equal another field's value
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotValueOfPropertyPathWhen")
  class NotValueOfPropertyPathWhenTests {

    @Test
    @DisplayName("field not equal to the reference field passes")
    void notEqualPasses() {
      assertThat(validator.validate(new Bean("abc", "xyz", true))).isEmpty();
    }

    @Test
    @DisplayName("field equal to the reference field fails")
    void equalFails() {
      assertThat(validator.validate(new Bean("abc", "abc", true))).hasSize(1);
    }

    @Test
    @DisplayName("null field passes even when the reference field is null")
    void nullPasses() {
      assertThat(validator.validate(new Bean(null, null, true))).isEmpty();
    }

    @Test
    @DisplayName("empty string passes even when the reference field is empty")
    void emptyPasses() {
      assertThat(validator.validate(new Bean("", "", true))).isEmpty();
    }

    @NotValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "forbidden",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(
        @Nullable String field, @Nullable String forbidden, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // Empty values with oppositeWhenConditionNotSatisfied
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("empty values with oppositeWhenConditionNotSatisfied")
  class EmptyValuesWithOpposite {

    @Test
    @DisplayName("empty values are valid also when the opposite is validated")
    void emptyValuesPass() {
      for (@Nullable String value : new @Nullable String[] {null, ""}) {
        assertThat(validator.validate(new StrBean(value, false))).isEmpty();
        assertThat(validator.validate(new NotStrBean(value, false))).isEmpty();
        assertThat(validator.validate(new PtnBean(value, false))).isEmpty();
        assertThat(validator.validate(new NotPtnBean(value, false))).isEmpty();
        assertThat(validator.validate(new VoppBean(value, value, false))).isEmpty();
        assertThat(validator.validate(new NotVoppBean(value, "abc", false))).isEmpty();
      }
    }

    @Test
    @DisplayName("non-empty values are validated as the opposite")
    void nonEmptyValuesAreValidatedAsOpposite() {
      assertThat(validator.validate(new StrBean("expected", false))).hasSize(1);
      assertThat(validator.validate(new NotStrBean("other", false))).hasSize(1);
      assertThat(validator.validate(new PtnBean("123", false))).hasSize(1);
      assertThat(validator.validate(new NotPtnBean("abc", false))).hasSize(1);
      assertThat(validator.validate(new VoppBean("abc", "abc", false))).hasSize(1);
      assertThat(validator.validate(new NotVoppBean("abc", "xyz", false))).hasSize(1);
    }

    @Test
    @DisplayName("null of @TrueWhen / @FalseWhen is valid also when the opposite is validated")
    void nullOfBooleanPasses() {
      assertThat(validator.validate(new TrueBean(null, false))).isEmpty();
      assertThat(validator.validate(new FalseBean(null, false))).isEmpty();
      // non-null values are validated as the opposite
      assertThat(validator.validate(new TrueBean(true, false))).hasSize(1);
      assertThat(validator.validate(new FalseBean(false, false))).hasSize(1);
    }

    @TrueWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record TrueBean(@Nullable Boolean field, boolean cond) {}

    @FalseWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record FalseBean(@Nullable Boolean field, boolean cond) {}

    @StringWhen(propertyPath = "field", string = {"expected"}, conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record StrBean(@Nullable String field, boolean cond) {}

    @NotStringWhen(propertyPath = "field", string = {"forbidden"}, conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record NotStrBean(@Nullable String field, boolean cond) {}

    @PatternWhen(propertyPath = "field", regexp = "\\d+", conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record PtnBean(@Nullable String field, boolean cond) {}

    @NotPatternWhen(propertyPath = "field", regexp = "\\d+", conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record NotPtnBean(@Nullable String field, boolean cond) {}

    @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "expected",
        conditionPropertyPath = "cond", conditionValueBoolean = true,
        oppositeWhenConditionNotSatisfied = true)
    private static record VoppBean(
        @Nullable String field, @Nullable String expected, boolean cond) {}

    @NotValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "forbidden",
        conditionPropertyPath = "cond", conditionValueBoolean = true,
        oppositeWhenConditionNotSatisfied = true)
    private static record NotVoppBean(
        @Nullable String field, @Nullable String forbidden, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // CharSequence support of the validators checking a string value
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("CharSequence other than String is supported, as with @Pattern")
  class CharSequenceTests {

    private static final StringBuilder DIGITS = new StringBuilder("123");
    private static final StringBuilder LETTERS = new StringBuilder("abc");

    @Test
    @DisplayName("@PatternWhen / @NotPatternWhen")
    void pattern() {
      assertThat(validator.validate(new PatternBean(DIGITS, true))).isEmpty();
      assertThat(validator.validate(new PatternBean(LETTERS, true))).hasSize(1);
      assertThat(validator.validate(new NotPatternBean(LETTERS, true))).isEmpty();
      assertThat(validator.validate(new NotPatternBean(DIGITS, true))).hasSize(1);
    }

    @Test
    @DisplayName("@StringWhen / @NotStringWhen")
    void string() {
      assertThat(validator.validate(new StringBean(DIGITS, true))).isEmpty();
      assertThat(validator.validate(new StringBean(LETTERS, true))).hasSize(1);
      assertThat(validator.validate(new NotStringBean(LETTERS, true))).isEmpty();
      assertThat(validator.validate(new NotStringBean(DIGITS, true))).hasSize(1);
    }

    @PatternWhen(propertyPath = "field", regexp = "\\d+", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record PatternBean(@Nullable CharSequence field, boolean cond) {}

    @NotPatternWhen(propertyPath = "field", regexp = "\\d+", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record NotPatternBean(@Nullable CharSequence field, boolean cond) {}

    @StringWhen(propertyPath = "field", string = {"123"}, conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record StringBean(@Nullable CharSequence field, boolean cond) {}

    @Test
    @DisplayName("condition field of conditionValueString / conditionValuePatternRegexp")
    void conditionField() {
      assertThat(validator.validate(new CondStringBean(null, DIGITS))).hasSize(1);
      assertThat(validator.validate(new CondStringBean(null, LETTERS))).isEmpty();
      assertThat(validator.validate(new CondPatternBean(null, DIGITS))).hasSize(1);
      assertThat(validator.validate(new CondPatternBean(null, LETTERS))).isEmpty();
    }

    @NotStringWhen(propertyPath = "field", string = {"123"}, conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record NotStringBean(@Nullable CharSequence field, boolean cond) {}

    @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueString = "123")
    private static record CondStringBean(@Nullable String field, CharSequence cond) {}

    @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValuePatternRegexp = "\\d+")
    private static record CondPatternBean(@Nullable String field, CharSequence cond) {}
  }
}
