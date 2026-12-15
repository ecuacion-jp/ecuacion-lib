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
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Year;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.chrono.JapaneseDate;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.stream.Stream;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the types supported by the comparison validators
 *     ({@code LessThan}, {@code LessThanOrEqualTo} and so on).
 *
 * <p>The supported types follow those of {@code @Min} / {@code @Max} and
 *     {@code @Future} / {@code @Past}.</p>
 */
@DisplayName("Comparison validators - supported types")
public class ComparisonValidatorTypesTest {

  private static final Validator validator =
      Validation.buildDefaultValidatorFactory().getValidator();

  @SuppressWarnings({"JavaUtilDate", "UnnecessaryStringBuilder"})
  static Stream<@NonNull Arguments> smallerAndLarger() {
    return Stream.of(
        Arguments.of(Instant.ofEpochSecond(1), Instant.ofEpochSecond(2)),
        Arguments.of(LocalTime.of(9, 0), LocalTime.of(17, 0)),
        Arguments.of(OffsetTime.of(9, 0, 0, 0, ZoneOffset.UTC),
            OffsetTime.of(17, 0, 0, 0, ZoneOffset.UTC)),
        Arguments.of(Year.of(2025), Year.of(2026)),
        Arguments.of(YearMonth.of(2026, 1), YearMonth.of(2026, 2)),
        Arguments.of(MonthDay.of(1, 1), MonthDay.of(12, 31)),
        Arguments.of(new Date(1000L), new Date(2000L)),
        Arguments.of(new GregorianCalendar(2026, 0, 1), new GregorianCalendar(2026, 0, 2)),
        Arguments.of(JapaneseDate.of(2026, 1, 1), JapaneseDate.of(2026, 1, 2)),
        Arguments.of(new StringBuilder("a"), new StringBuilder("b")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("smallerAndLarger")
  @DisplayName("smaller value passes @LessThan, larger value fails")
  void supportedTypes(Object smaller, Object larger) {
    assertThat(validator.validate(new Bean(smaller, larger))).isEmpty();
    assertThat(validator.validate(new Bean(larger, smaller))).hasSize(1);
  }

  @Test
  @DisplayName("values equal in order but not by equals() are equal (BigDecimal 1.0 and 1.00)")
  void bigDecimalScale() {
    BigDecimal one = new BigDecimal("1.0");
    BigDecimal oneWithScale2 = new BigDecimal("1.00");
    assertThat(validator.validate(new OrEqualBean(one, oneWithScale2))).isEmpty();
    assertThat(validator.validate(new Bean(one, oneWithScale2))).hasSize(1);
  }

  @Test
  @DisplayName("the same instant with different offsets is equal")
  void offsetDateTime() {
    OffsetDateTime utc = OffsetDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);
    OffsetDateTime jst = utc.withOffsetSameInstant(ZoneOffset.ofHours(9));
    assertThat(validator.validate(new OrEqualBean(jst, utc))).isEmpty();
    assertThat(validator.validate(new Bean(jst, utc))).hasSize(1);
  }

  @LessThan(propertyPath = "value", baselinePropertyPath = "baseline")
  private static record Bean(@Nullable Object value, @Nullable Object baseline) {}

  @LessThanOrEqualTo(propertyPath = "value", baselinePropertyPath = "baseline")
  private static record OrEqualBean(@Nullable Object value, @Nullable Object baseline) {}
}
