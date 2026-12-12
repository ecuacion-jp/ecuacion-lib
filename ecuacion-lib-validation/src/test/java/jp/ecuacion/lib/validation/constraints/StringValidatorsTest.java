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
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import java.util.Locale;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests for string-format validators. */
@DisplayName("String type validators")
@SuppressWarnings("SameNameButDifferent")
public class StringValidatorsTest {

  private static final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  // -------------------------------------------------------------------------
  // BooleanString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@BooleanString")
  class BooleanStringTests {

    @Test
    @DisplayName("null and empty string are valid")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("recognized boolean strings are valid (case-insensitive)")
    void validValues() {
      for (String v : new String[] {
          "true", "True", "TRUE", "t", "T",
          "on", "ON", "yes", "YES", "y", "Y", "○",
          "false", "False", "FALSE", "f", "F",
          "off", "OFF", "no", "NO", "n", "N", "×"}) {
        assertThat(validator.validate(new Bean(v))).as("value: %s", v).isEmpty();
      }
    }

    @Test
    @DisplayName("unrecognized strings are invalid")
    void invalid() {
      assertThat(validator.validate(new Bean("abc"))).hasSize(1);
      assertThat(validator.validate(new Bean("1"))).hasSize(1);
    }

    private static record Bean(@BooleanString @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // IntegerString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@IntegerString")
  class IntegerStringTests {

    @Test
    @DisplayName("null and empty string are valid")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("integer strings including comma-separated are valid")
    void valid() {
      assertThat(validator.validate(new Bean("123"))).isEmpty();
      assertThat(validator.validate(new Bean("-456"))).isEmpty();
      assertThat(validator.validate(new Bean("1,234"))).isEmpty();
    }

    @Test
    @DisplayName("non-integer strings are invalid")
    void invalid() {
      assertThat(validator.validate(new Bean("1.5"))).hasSize(1);
      assertThat(validator.validate(new Bean("abc"))).hasSize(1);
    }

    private static record Bean(@IntegerString @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // LongString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@LongString")
  class LongStringTests {

    @Test
    @DisplayName("null and empty string are valid")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("long strings including values exceeding Integer range are valid")
    void valid() {
      assertThat(validator.validate(new Bean("123"))).isEmpty();
      // Integer.MAX_VALUE + 1 exceeds int range but fits in long
      assertThat(validator.validate(new Bean("2147483648"))).isEmpty();
      assertThat(validator.validate(new Bean("9,999,999,999"))).isEmpty();
    }

    @Test
    @DisplayName("non-long strings are invalid")
    void invalid() {
      assertThat(validator.validate(new Bean("1.5"))).hasSize(1);
      assertThat(validator.validate(new Bean("abc"))).hasSize(1);
    }

    private static record Bean(@LongString @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // BigDecimalString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@BigDecimalString")
  class BigDecimalStringTests {

    @Test
    @DisplayName("null and empty string are valid")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("number strings including fractions and comma-separated are valid")
    void valid() {
      for (String v : new String[] {"123", "-456", "1.5", "-0.5", "+1", "1,234.5",
          "99999999999999999999999999999", "1E3"}) {
        assertThat(validator.validate(new Bean(v))).as("value: %s", v).isEmpty();
      }
    }

    @Test
    @DisplayName("non-number strings are invalid")
    void invalid() {
      for (String v : new String[] {"abc", "1.2.3", "1e", " ", "1 000", "--1"}) {
        assertThat(validator.validate(new Bean(v))).as("value: %s", v).hasSize(1);
      }
    }

    @Test
    @DisplayName("a too long string or a too large scale is invalid")
    void limits() {
      // up to 1000 characters after commas are removed
      assertThat(validator.validate(new Bean("9".repeat(1000)))).isEmpty();
      assertThat(validator.validate(new Bean("9".repeat(1000) + ",,,"))).isEmpty();
      assertThat(validator.validate(new Bean("9".repeat(1001)))).hasSize(1);
      // the absolute value of the scale is up to 1000
      assertThat(validator.validate(new Bean("1E1000"))).isEmpty();
      assertThat(validator.validate(new Bean("1E-1000"))).isEmpty();
      assertThat(validator.validate(new Bean("1E1001"))).hasSize(1);
      assertThat(validator.validate(new Bean("1E-1001"))).hasSize(1);
      assertThat(validator.validate(new Bean("1E999999999"))).hasSize(1);
    }

    @Test
    @DisplayName("message says it must be a number")
    void message() {
      assertThat(ExceptionUtil.getMessageList(validator.validate(new Bean("abc")),
          Locale.ENGLISH, false)).containsExactly("must be a number");
    }

    private static record Bean(@BigDecimalString @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // DateString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@DateString")
  class DateStringTests {

    @Test
    @DisplayName("null and empty string are valid")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("dates in the default format (yyyy-MM-dd) are valid")
    void valid() {
      for (String v : new String[] {"2026-01-01", "2026-12-31", "2024-02-29", "0001-01-01"}) {
        assertThat(validator.validate(new Bean(v))).as("value: %s", v).isEmpty();
      }
    }

    @Test
    @DisplayName("strings in another format or dates which do not exist are invalid")
    void invalid() {
      for (String v : new String[] {"abc", "2026/01/01", "2026-1-1", "20260101", "2026-02-29",
          "2026-02-30", "2026-04-31", "2026-13-01", "2026-00-10", " 2026-01-01"}) {
        assertThat(validator.validate(new Bean(v))).as("value: %s", v).hasSize(1);
      }
    }

    @Test
    @DisplayName("format is applied, with both yyyy and uuuu")
    void format() {
      assertThat(validator.validate(new SlashBean("2026/1/5"))).isEmpty();
      assertThat(validator.validate(new SlashBean("2026/02/30"))).hasSize(1);
      assertThat(validator.validate(new SlashBean("2026-01-05"))).hasSize(1);
      assertThat(validator.validate(new UuuuBean("20260105"))).isEmpty();
      assertThat(validator.validate(new UuuuBean("20260230"))).hasSize(1);
    }

    @Test
    @DisplayName("invalid format throws an exception")
    void invalidFormat() {
      assertThatThrownBy(() -> validator.validate(new InvalidFormatBean("2026-01-01")))
          .isInstanceOf(ValidationException.class)
          .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("message contains the format")
    void message() {
      assertThat(ExceptionUtil.getMessageList(validator.validate(new SlashBean("abc")),
          Locale.ENGLISH, false)).containsExactly("must be a date in the format yyyy/M/d");
      assertThat(ExceptionUtil.getMessageList(validator.validate(new SlashBean("abc")),
          Locale.JAPANESE, false)).containsExactly("yyyy/M/d形式の日付にしてください");
    }

    private static record Bean(@DateString @Nullable String value) {}

    private static record SlashBean(@DateString(format = "yyyy/M/d") @Nullable String value) {}

    private static record UuuuBean(@DateString(format = "uuuuMMdd") @Nullable String value) {}

    private static record InvalidFormatBean(@DateString(format = "yyyy-MM-dd{") String value) {}
  }

  // -------------------------------------------------------------------------
  // SizeString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("@SizeString")
  class SizeStringTests {

    @Test
    @DisplayName("null and empty string are valid regardless of size constraints")
    void nullAndEmpty() {
      assertThat(validator.validate(new Bean(null))).isEmpty();
      assertThat(validator.validate(new Bean(""))).isEmpty();
    }

    @Test
    @DisplayName("strings within min-max range are valid")
    void withinRange() {
      assertThat(validator.validate(new Bean("ab"))).isEmpty();   // exactly min
      assertThat(validator.validate(new Bean("abc"))).isEmpty();  // in between
      assertThat(validator.validate(new Bean("abcd"))).isEmpty(); // exactly max
    }

    @Test
    @DisplayName("strings outside min-max range are invalid")
    void outsideRange() {
      assertThat(validator.validate(new Bean("a"))).hasSize(1);     // below min
      assertThat(validator.validate(new Bean("abcde"))).hasSize(1); // above max
    }

    @Test
    @DisplayName("CharSequence other than String is supported, as with @Size")
    @SuppressWarnings("UnnecessaryStringBuilder")
    void charSequence() {
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("abc")))).isEmpty();
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder("a")))).hasSize(1);
      assertThat(validator.validate(new CharSequenceBean(new StringBuilder()))).isEmpty();
    }

    private static record Bean(@SizeString(min = 2, max = 4) @Nullable String value) {}

    private static record CharSequenceBean(
        @SizeString(min = 2, max = 4) @Nullable CharSequence value) {}
  }
}
