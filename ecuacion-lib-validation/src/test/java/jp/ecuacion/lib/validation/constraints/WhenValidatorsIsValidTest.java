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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import jp.ecuacion.lib.validation.constraints.enums.ConditionOperator;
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
    @SuppressWarnings("UnnecessaryStringBuilder")
    void emptyCharSequencePasses() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder(), true))).isEmpty();
    }

    @Test
    @DisplayName("non-empty CharSequence other than String fails")
    @SuppressWarnings("UnnecessaryStringBuilder")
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
    @SuppressWarnings("UnnecessaryStringBuilder")
    void emptyCharSequenceFails() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder(), true)))
          .hasSize(1);
    }

    @Test
    @DisplayName("non-empty CharSequence other than String passes")
    @SuppressWarnings("UnnecessaryStringBuilder")
    void nonEmptyCharSequencePasses() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("a"), true)))
          .isEmpty();
    }

    @Test
    @DisplayName("condition EMPTY: empty CharSequence other than String satisfies the condition")
    @SuppressWarnings("UnnecessaryStringBuilder")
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
  // NotBlankWhen: field must not be blank (null, empty or whitespace only)
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NotBlankWhen")
  class NotBlankWhenTests {

    @Test
    @DisplayName("null, empty string and whitespace only fail, as with @NotBlank")
    void blankFails() {
      assertThat(validator.validate(new Bean(null, true))).hasSize(1);
      assertThat(validator.validate(new Bean("", true))).hasSize(1);
      assertThat(validator.validate(new Bean(" \t", true))).hasSize(1);
    }

    @Test
    @DisplayName("non-blank string passes, including the one with surrounding spaces")
    void nonBlankPasses() {
      assertThat(validator.validate(new Bean(" a ", true))).isEmpty();
    }

    @Test
    @DisplayName("CharSequence other than String is supported")
    @SuppressWarnings("UnnecessaryStringBuilder")
    void charSequence() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder(" "), true)))
          .hasSize(1);
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("a"), true)))
          .isEmpty();
    }

    @Test
    @DisplayName("oppositeWhenConditionNotSatisfied: must be blank when the condition is not met")
    void opposite() {
      assertThat(validator.validate(new OppositeBean(" ", false))).isEmpty();
      assertThat(validator.validate(new OppositeBean("a", false))).hasSize(1);
    }

    @NotBlankWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record Bean(@Nullable String field, boolean cond) {}

    @NotBlankWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record CharSequenceBean(@Nullable CharSequence field, boolean cond) {}

    @NotBlankWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
    private static record OppositeBean(@Nullable String field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // @NumberRangeWhen
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@NumberRangeWhen")
  class NumberRangeWhenTests {

    @Test
    @DisplayName("inclusive bounds (default): the bounds themselves pass")
    void inclusive() {
      assertThat(validator.validate(new Bean(0, true))).hasSize(1);
      assertThat(validator.validate(new Bean(1, true))).isEmpty();
      assertThat(validator.validate(new Bean(10, true))).isEmpty();
      assertThat(validator.validate(new Bean(11, true))).hasSize(1);
    }

    @Test
    @DisplayName("exclusive bounds: the bounds themselves fail")
    void exclusive() {
      assertThat(validator.validate(new ExclusiveBean(new BigDecimal("1"), true))).hasSize(1);
      assertThat(validator.validate(new ExclusiveBean(new BigDecimal("1.01"), true))).isEmpty();
      assertThat(validator.validate(new ExclusiveBean(new BigDecimal("9.99"), true))).isEmpty();
      assertThat(validator.validate(new ExclusiveBean(new BigDecimal("10"), true))).hasSize(1);
    }

    @Test
    @DisplayName("only min or only max")
    void oneSide() {
      assertThat(validator.validate(new MinOnlyBean(Long.MAX_VALUE, true))).isEmpty();
      assertThat(validator.validate(new MinOnlyBean(-1L, true))).hasSize(1);
      assertThat(validator.validate(new MaxOnlyBean(-1.5d, true))).isEmpty();
      assertThat(validator.validate(new MaxOnlyBean(0.5d, true))).hasSize(1);
    }

    @Test
    @DisplayName("the condition not satisfied: not validated")
    void conditionNotSatisfied() {
      assertThat(validator.validate(new Bean(11, false))).isEmpty();
    }

    @Test
    @DisplayName("empty values are always valid")
    void empty() {
      assertThat(validator.validate(new Bean(null, true))).isEmpty();
      assertThat(validator.validate(new StringBean("", true))).isEmpty();
      assertThat(validator.validate(new OppositeBean(null, false))).isEmpty();
    }

    @Test
    @DisplayName("CharSequence is read as a number, and an unreadable value fails")
    void charSequence() {
      assertThat(validator.validate(new StringBean("5.5", true))).isEmpty();
      assertThat(validator.validate(new StringBean("10.1", true))).hasSize(1);
      assertThat(validator.validate(new StringBean("abc", true))).hasSize(1);
      // commas are not removed, as with @DecimalMin
      assertThat(validator.validate(new StringBean("1,000", true))).hasSize(1);
      // a value out of the limits of the length and the scale cannot be read
      assertThat(validator.validate(new StringBean("0".repeat(999) + "5", true))).isEmpty();
      assertThat(validator.validate(new StringBean("0".repeat(1000) + "5", true))).hasSize(1);
      assertThat(validator.validate(new StringBean("5E-1001", true))).hasSize(1);
      assertThat(validator.validate(new OppositeBean("1E999999999", false))).hasSize(1);
    }

    @Test
    @DisplayName("other numeric types: BigInteger, Short, Byte, Float")
    void otherTypes() {
      assertThat(validator.validate(new NumberBean(BigInteger.valueOf(5), true))).isEmpty();
      assertThat(validator.validate(new NumberBean(BigInteger.valueOf(11), true))).hasSize(1);
      assertThat(validator.validate(new NumberBean((short) 5, true))).isEmpty();
      assertThat(validator.validate(new NumberBean((byte) 0, true))).hasSize(1);
      assertThat(validator.validate(new NumberBean(5.5f, true))).isEmpty();
    }

    @Test
    @DisplayName("NaN fails, and the infinities are out of the bounded side")
    void nanAndInfinity() {
      assertThat(validator.validate(new MaxOnlyBean(Double.NaN, true))).hasSize(1);
      assertThat(validator.validate(new MaxOnlyBean(Double.NEGATIVE_INFINITY, true))).isEmpty();
      assertThat(validator.validate(new MaxOnlyBean(Double.POSITIVE_INFINITY, true))).hasSize(1);
    }

    @Test
    @DisplayName("oppositeWhenConditionNotSatisfied: must be out of the range")
    void opposite() {
      assertThat(validator.validate(new OppositeBean("0", false))).isEmpty();
      assertThat(validator.validate(new OppositeBean("11", false))).isEmpty();
      assertThat(validator.validate(new OppositeBean("5", false))).hasSize(1);
      // an unreadable value is not regarded as out of the range
      assertThat(validator.validate(new OppositeBean("abc", false))).hasSize(1);
    }

    @Test
    @DisplayName("unsupported datatype throws an exception")
    void unsupportedType() {
      assertThatThrownBy(() -> validator.validate(new NumberBean(new AtomicInteger(1), true)))
          .hasRootCauseMessage("The data type of propertyPath must be one of BigDecimal, "
              + "BigInteger, Long, Integer, Short, Byte, Double, Float and CharSequence.");
    }

    @Test
    @DisplayName("neither min nor max, or a bound unreadable as a number, throws an exception")
    void misconfiguration() {
      assertThatThrownBy(() -> validator.validate(new NoBoundBean(1, true)))
          .hasRootCauseMessage(
              "At least one of 'min' and 'max' must be specified in @NumberRangeWhen.");
      assertThatThrownBy(() -> validator.validate(new InvalidBoundBean(1, true)))
          .hasStackTraceContaining("'min' of @NumberRangeWhen must be a number");
    }

    @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(@Nullable Integer field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "1", minInclusive = false, max = "10",
        maxInclusive = false, conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record ExclusiveBean(BigDecimal field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "0", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record MinOnlyBean(Long field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", max = "-1.5", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record MaxOnlyBean(Double field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record StringBean(String field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record NumberBean(Number field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
        conditionPropertyPath = "cond", conditionValueBoolean = true,
        oppositeWhenConditionNotSatisfied = true)
    private static record OppositeBean(@Nullable String field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record NoBoundBean(int field, boolean cond) {}

    @NumberRangeWhen(propertyPath = "field", min = "one", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record InvalidBoundBean(int field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // @DigitsWhen
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@DigitsWhen")
  class DigitsWhenTests {

    @Test
    @DisplayName("the numbers of integer and fraction digits, as with @Digits")
    void digits() {
      assertThat(validator.validate(new Bean(new BigDecimal("123.45"), true))).isEmpty();
      assertThat(validator.validate(new Bean(new BigDecimal("1234.5"), true))).hasSize(1);
      assertThat(validator.validate(new Bean(new BigDecimal("12.345"), true))).hasSize(1);
      // trailing zeros of the fraction part are not counted
      assertThat(validator.validate(new Bean(new BigDecimal("1.5000"), true))).isEmpty();
      assertThat(validator.validate(new Bean(new BigDecimal("12345"), false))).isEmpty();
    }

    @Test
    @DisplayName("other Number types and CharSequence")
    void otherTypes() {
      assertThat(validator.validate(new NumberBean(999, true))).isEmpty();
      assertThat(validator.validate(new NumberBean(1000L, true))).hasSize(1);
      assertThat(validator.validate(new NumberBean(1.25d, true))).isEmpty();
      assertThat(validator.validate(new NumberBean(1.255d, true))).hasSize(1);
      assertThat(validator.validate(new NumberBean(Double.NaN, true))).hasSize(1);
      assertThat(validator.validate(new StringBean("123.45", true))).isEmpty();
      assertThat(validator.validate(new StringBean("abc", true))).hasSize(1);
      assertThat(validator.validate(new StringBean("", true))).isEmpty();
      // a value out of the limits of the length and the scale cannot be read
      assertThat(validator.validate(new StringBean("0".repeat(1000) + "1", true))).hasSize(1);
      assertThat(validator.validate(new OppositeBean("1E999999999", false))).hasSize(1);
      assertThatThrownBy(() -> validator.validate(new ObjectBean(LocalDate.of(2025, 4, 1), true)))
          .hasStackTraceContaining("The data type of propertyPath must be Number or CharSequence.");
    }

    @Test
    @DisplayName("oppositeWhenConditionNotSatisfied: must exceed the limits")
    void opposite() {
      assertThat(validator.validate(new OppositeBean("1234", false))).isEmpty();
      assertThat(validator.validate(new OppositeBean("1.234", false))).isEmpty();
      assertThat(validator.validate(new OppositeBean("123.45", false))).hasSize(1);
      // an unreadable value is not regarded as exceeding the limits
      assertThat(validator.validate(new OppositeBean("abc", false))).hasSize(1);
    }

    @Test
    @DisplayName("negative integer or fraction throws an exception")
    void misconfiguration() {
      assertThatThrownBy(() -> validator.validate(new NegativeBean(1, true)))
          .hasStackTraceContaining("'integer' and 'fraction' of @DigitsWhen cannot be negative.");
    }

    @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record Bean(BigDecimal field, boolean cond) {}

    @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record NumberBean(Number field, boolean cond) {}

    @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record StringBean(String field, boolean cond) {}

    @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record ObjectBean(Object field, boolean cond) {}

    @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true,
        oppositeWhenConditionNotSatisfied = true)
    private static record OppositeBean(String field, boolean cond) {}

    @DigitsWhen(propertyPath = "field", integer = -1, fraction = 2,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record NegativeBean(int field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // @DateRangeWhen
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@DateRangeWhen")
  class DateRangeWhenTests {

    // 2025-04-01T10:00:00+09:00
    private static final Clock CLOCK =
        Clock.fixed(Instant.parse("2025-04-01T01:00:00Z"), ZoneId.of("Asia/Tokyo"));
    private static final Validator fixedValidator = Validation.byDefaultProvider().configure()
        .clockProvider(() -> CLOCK).buildValidatorFactory().getValidator();

    @Test
    @DisplayName("dates written directly: inclusive by default")
    void literal() {
      assertThat(fixedValidator.validate(new LiteralBean(LocalDate.of(2025, 3, 31), true)))
          .hasSize(1);
      assertThat(fixedValidator.validate(new LiteralBean(LocalDate.of(2025, 4, 1), true)))
          .isEmpty();
      assertThat(fixedValidator.validate(new LiteralBean(LocalDate.of(2026, 3, 31), true)))
          .isEmpty();
      assertThat(fixedValidator.validate(new LiteralBean(LocalDate.of(2026, 4, 1), true)))
          .hasSize(1);
      assertThat(fixedValidator.validate(new LiteralBean(LocalDate.of(2026, 4, 1), false)))
          .isEmpty();
    }

    @Test
    @DisplayName("\"now\" of LocalDate is today, obtained from ClockProvider")
    void nowLocalDate() {
      // min = "now", minInclusive = false: the same as @Future
      assertThat(fixedValidator.validate(new FutureBean(LocalDate.of(2025, 4, 1), true)))
          .hasSize(1);
      assertThat(fixedValidator.validate(new FutureBean(LocalDate.of(2025, 4, 2), true)))
          .isEmpty();
    }

    @Test
    @DisplayName("\"now\" of the other datatypes is the current date and time")
    void nowDateTime() {
      assertThat(fixedValidator.validate(
          new PastOrPresentBean(LocalDateTime.of(2025, 4, 1, 10, 0), true))).isEmpty();
      assertThat(fixedValidator.validate(
          new PastOrPresentBean(LocalDateTime.of(2025, 4, 1, 10, 1), true))).hasSize(1);
      assertThat(fixedValidator.validate(new PastOrPresentBean(
          OffsetDateTime.of(2025, 4, 1, 1, 0, 0, 0, ZoneOffset.UTC), true))).isEmpty();
      assertThat(fixedValidator.validate(new PastOrPresentBean(
          Instant.parse("2025-04-01T01:00:01Z"), true))).hasSize(1);
      assertThat(fixedValidator.validate(
          new PastOrPresentBean(LocalTime.of(10, 1), true))).hasSize(1);
    }

    @Test
    @DisplayName("an amount can be added to \"now\"")
    void nowWithAmount() {
      // tomorrow or later
      assertThat(fixedValidator.validate(new TomorrowBean(LocalDate.of(2025, 4, 1), true)))
          .hasSize(1);
      assertThat(fixedValidator.validate(new TomorrowBean(LocalDate.of(2025, 4, 2), true)))
          .isEmpty();
      // 18 years old or older
      assertThat(fixedValidator.validate(new AdultBean(LocalDate.of(2007, 4, 1), true)))
          .isEmpty();
      assertThat(fixedValidator.validate(new AdultBean(LocalDate.of(2007, 4, 2), true)))
          .hasSize(1);
      // an hour later or later
      assertThat(fixedValidator.validate(
          new HourLaterBean(LocalDateTime.of(2025, 4, 1, 10, 59), true))).hasSize(1);
      assertThat(fixedValidator.validate(
          new HourLaterBean(LocalDateTime.of(2025, 4, 1, 11, 0), true))).isEmpty();
      assertThat(fixedValidator.validate(
          new HourLaterBean(Instant.parse("2025-04-01T02:00:00Z"), true))).isEmpty();
    }

    @Test
    @DisplayName("an amount which cannot be added or read throws an exception")
    void invalidAmount() {
      assertThatThrownBy(() -> fixedValidator.validate(
          new HourLaterBean(LocalDate.of(2025, 4, 1), true)))
          .hasStackTraceContaining("Only a date-based amount");
      assertThatThrownBy(() -> fixedValidator.validate(
          new BadAmountBean(LocalDate.of(2025, 4, 1), true)))
          .hasStackTraceContaining("The amount added to 'now' must be in the ISO 8601 format");
    }

    @Test
    @DisplayName("CharSequence is read with format, and an unreadable value fails")
    void charSequence() {
      assertThat(fixedValidator.validate(new FormatBean("2025/04/01", true))).isEmpty();
      assertThat(fixedValidator.validate(new FormatBean("2026/04/01", true))).hasSize(1);
      assertThat(fixedValidator.validate(new FormatBean("2025-04-01", true))).hasSize(1);
      assertThat(fixedValidator.validate(new FormatBean("2025/02/30", true))).hasSize(1);
      assertThat(fixedValidator.validate(new FormatBean("", true))).isEmpty();
      assertThat(fixedValidator.validate(new DateTimeFormatBean("2025-04-01 10:00", true)))
          .isEmpty();
      assertThat(fixedValidator.validate(new DateTimeFormatBean("2025-04-01 10:01", true)))
          .hasSize(1);
    }

    @Test
    @DisplayName("oppositeWhenConditionNotSatisfied: must be out of the range")
    void opposite() {
      assertThat(fixedValidator.validate(new OppositeBean("2025/04/01", false))).hasSize(1);
      assertThat(fixedValidator.validate(new OppositeBean("2025/03/31", false))).isEmpty();
      // an unreadable value is not regarded as out of the range
      assertThat(fixedValidator.validate(new OppositeBean("abc", false))).hasSize(1);
    }

    @Test
    @DisplayName("misconfigurations and unsupported datatypes throw an exception")
    void misconfiguration() {
      assertThatThrownBy(
          () -> fixedValidator.validate(new NoBoundBean(LocalDate.of(2025, 4, 1), true)))
          .hasStackTraceContaining(
              "At least one of 'min' and 'max' must be specified in @DateRangeWhen.");
      assertThatThrownBy(
          () -> fixedValidator.validate(new BadBoundBean(LocalDate.of(2025, 4, 1), true)))
          .hasStackTraceContaining("'min' of @DateRangeWhen cannot be read");
      assertThatThrownBy(() -> fixedValidator.validate(new PastOrPresentBean(1, true)))
          .hasStackTraceContaining("The data type must be one of LocalDate");
    }

    @DateRangeWhen(propertyPath = "field", min = "2025-04-01", max = "2026-04-01",
        maxInclusive = false, conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record LiteralBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now", minInclusive = false,
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record FutureBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", max = "now", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record PastOrPresentBean(Object field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now+P1D", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record TomorrowBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", max = "now-P18Y", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record AdultBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now+PT1H", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record HourLaterBean(Object field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now+1D", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record BadAmountBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now", max = "2025-12-31", format = "yyyy/MM/dd",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record FormatBean(String field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", max = "now", format = "yyyy-MM-dd HH:mm",
        conditionPropertyPath = "cond", conditionValueBoolean = true)
    private static record DateTimeFormatBean(String field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "now", format = "yyyy/MM/dd",
        conditionPropertyPath = "cond", conditionValueBoolean = true,
        oppositeWhenConditionNotSatisfied = true)
    private static record OppositeBean(String field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record NoBoundBean(LocalDate field, boolean cond) {}

    @DateRangeWhen(propertyPath = "field", min = "2025/04/01", conditionPropertyPath = "cond",
        conditionValueBoolean = true)
    private static record BadBoundBean(LocalDate field, boolean cond) {}
  }

  // -------------------------------------------------------------------------
  // conditionValueRange (@ConditionRange)
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("conditionValueRange")
  class ConditionRangeTests {

    @Test
    @DisplayName("numbers: within the range (inclusive by default) satisfies the condition")
    void number() {
      assertThat(validator.validate(new NumberBean(null, 17))).isEmpty();
      assertThat(validator.validate(new NumberBean(null, 18))).hasSize(1);
      assertThat(validator.validate(new NumberBean(null, 64))).hasSize(1);
      assertThat(validator.validate(new NumberBean(null, 65))).isEmpty();
      // null is not within the range
      assertThat(validator.validate(new NumberBean(null, null))).isEmpty();
    }

    @Test
    @DisplayName("NOT_EQUAL_TO: out of the range (and null) satisfies the condition")
    void notEqualTo() {
      assertThat(validator.validate(new NotEqualToBean(null, 17))).hasSize(1);
      assertThat(validator.validate(new NotEqualToBean(null, 18))).isEmpty();
      assertThat(validator.validate(new NotEqualToBean(null, null))).hasSize(1);
    }

    @Test
    @DisplayName("dates: LocalDate, OffsetDateTime (compared as instants) and Instant")
    void date() {
      assertThat(validator.validate(new DateBean(null, LocalDate.of(2025, 3, 31))))
          .isEmpty();
      assertThat(validator.validate(new DateBean(null, LocalDate.of(2025, 4, 1))))
          .isEmpty();
      assertThat(validator.validate(new DateBean(null, LocalDate.of(2025, 4, 2))))
          .hasSize(1);
      // 2025-04-01T00:00+09:00 is 2025-03-31T15:00Z, so it is not after the bound
      assertThat(validator.validate(new OffsetDateTimeBean(null,
          OffsetDateTime.of(2025, 4, 1, 9, 0, 0, 0, ZoneOffset.ofHours(9))))).isEmpty();
      assertThat(validator.validate(new OffsetDateTimeBean(null,
          OffsetDateTime.of(2025, 4, 1, 9, 0, 1, 0, ZoneOffset.ofHours(9))))).hasSize(1);
      assertThat(validator.validate(new InstantBean(null, Instant.parse("2025-01-01T00:00:00Z"))))
          .hasSize(1);
    }

    @Test
    @DisplayName("CharSequence: read as a number or a date by the bounds")
    void charSequence() {
      assertThat(validator.validate(new StringNumberBean(null, "18"))).hasSize(1);
      assertThat(validator.validate(new StringNumberBean(null, "17.9"))).isEmpty();
      assertThat(validator.validate(new StringNumberBean(null, "abc"))).isEmpty();
      // a number out of the limits of the length and the scale is not within the range
      assertThat(validator.validate(new StringNumberBean(null, "1E999999999"))).isEmpty();
      assertThat(validator.validate(new StringNumberBean(null, "9".repeat(1001)))).isEmpty();
      assertThat(validator.validate(new StringNumberBean(null, ""))).isEmpty();
      assertThat(validator.validate(new StringDateBean(null, "2025-04-02"))).hasSize(1);
      assertThat(validator.validate(new StringDateBean(null, "2025-04-01"))).isEmpty();
      assertThat(validator.validate(new StringDateBean(null, "2025/04/02"))).isEmpty();
    }

    @Test
    @DisplayName("\"now\" with an amount, obtained from ClockProvider")
    void now() {
      // 2025-04-01T10:00:00+09:00
      Clock clock =
          Clock.fixed(Instant.parse("2025-04-01T01:00:00Z"), ZoneId.of("Asia/Tokyo"));
      Validator fixedValidator = Validation.byDefaultProvider().configure()
          .clockProvider(() -> clock).buildValidatorFactory().getValidator();

      // 18 years old or older
      assertThat(fixedValidator.validate(new AdultBean(null, LocalDate.of(2007, 4, 1))))
          .hasSize(1);
      assertThat(fixedValidator.validate(new AdultBean(null, LocalDate.of(2007, 4, 2))))
          .isEmpty();
      // within an hour from now
      assertThat(fixedValidator.validate(
          new WithinAnHourBean(null, LocalDateTime.of(2025, 4, 1, 11, 0)))).hasSize(1);
      assertThat(fixedValidator.validate(
          new WithinAnHourBean(null, LocalDateTime.of(2025, 4, 1, 11, 1)))).isEmpty();
      // CharSequence is read as a LocalDate for "now"
      assertThat(fixedValidator.validate(new StringNowBean(null, "2025-04-01"))).hasSize(1);
      assertThat(fixedValidator.validate(new StringNowBean(null, "2025-03-31"))).isEmpty();
    }

    @Test
    @DisplayName("@Condition#valueRange")
    void conditions() {
      assertThat(validator.validate(new ConditionsBean(null, 18))).hasSize(1);
      assertThat(validator.validate(new ConditionsBean(null, 17))).isEmpty();
    }

    @Test
    @DisplayName("misconfigurations throw an exception")
    void misconfiguration() {
      assertThatThrownBy(() -> validator.validate(new TwoRangesBean(null, 1)))
          .hasStackTraceContaining("'conditionValueRange' cannot have two or more values.");
      assertThatThrownBy(() -> validator.validate(new NoBoundBean(null, 1)))
          .hasStackTraceContaining(
              "At least one of 'min' and 'max' must be specified in @ConditionRange.");
      assertThatThrownBy(() -> validator.validate(new DateBoundsForNumberBean(null, 1)))
          .hasStackTraceContaining("The bounds of @ConditionRange must be numbers");
      assertThatThrownBy(() -> validator.validate(new DateBean2(null, LocalDate.of(2025, 4, 1))))
          .hasStackTraceContaining("'min' of @ConditionRange cannot be read");
    }

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "18", max = "65", maxInclusive = false))
    private static record NumberBean(@Nullable String field, @Nullable Integer cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionOperator = ConditionOperator.NOT_EQUAL_TO,
        conditionValueRange = @ConditionRange(min = "18"))
    private static record NotEqualToBean(@Nullable String field, @Nullable Integer cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "2025-04-01", minInclusive = false))
    private static record DateBean(@Nullable String field, LocalDate cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "2025-04-01T00:00:00Z",
            minInclusive = false))
    private static record OffsetDateTimeBean(@Nullable String field, OffsetDateTime cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(max = "2025-04-01T00:00:00Z"))
    private static record InstantBean(@Nullable String field, Instant cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "18"))
    private static record StringNumberBean(@Nullable String field, String cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "2025-04-01", minInclusive = false))
    private static record StringDateBean(@Nullable String field, String cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(max = "now-P18Y"))
    private static record AdultBean(@Nullable String field, LocalDate cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "now", max = "now+PT1H"))
    private static record WithinAnHourBean(@Nullable String field, LocalDateTime cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "now"))
    private static record StringNowBean(@Nullable String field, String cond) {}

    @NotNullWhen(propertyPath = "field", conditions = {
        @Condition(propertyPath = "cond", valueRange = @ConditionRange(min = "18"))})
    private static record ConditionsBean(@Nullable String field, int cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = {@ConditionRange(min = "1"), @ConditionRange(max = "2")})
    private static record TwoRangesBean(@Nullable String field, int cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange)
    private static record NoBoundBean(@Nullable String field, int cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "2025-04-01"))
    private static record DateBoundsForNumberBean(@Nullable String field, int cond) {}

    @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
        conditionValueRange = @ConditionRange(min = "18"))
    private static record DateBean2(@Nullable String field, LocalDate cond) {}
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
