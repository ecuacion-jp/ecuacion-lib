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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the parameter {@code range} of the message of {@code @DateRangeWhen}:
 *     dates written directly and {@code "now"}, in English and Japanese.
 *
 * <p>The ranges from {@code "now"} to one side use the words of {@code @Future},
 *     {@code @FutureOrPresent}, {@code @Past} and {@code @PastOrPresent}.</p>
 */
@DisplayName("@DateRangeWhen - message")
public class DateRangeWhenMessageTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @ParameterizedTest(name = "{0}")
  @MethodSource("beansAndMessages")
  void message(String name, Object bean, String expectedEn, String expectedJa) {
    assertThat(ExceptionUtil.getMessageList(validator.validate(bean), Locale.ENGLISH).get(0))
        .isEqualTo(expectedEn);
    assertThat(ExceptionUtil.getMessageList(validator.validate(bean), Locale.JAPANESE).get(0))
        .isEqualTo(expectedJa);
  }

  static Stream<@NonNull Arguments> beansAndMessages() {
    return Stream.of(
        Arguments.of("dates written directly, both bounds", new LiteralBean(),
            "must be on or after 2025-04-01 and before 2026-04-01"
                + " when 'literalBean.cond' is true",
            "「literalBean.cond」がtrueの場合は2025-04-01以降、2026-04-01より前の日付にしてください"),
        Arguments.of("now, the same as @Future", new FutureBean(),
            "must be a future date when 'futureBean.cond' is true",
            "「futureBean.cond」がtrueの場合は未来の日付にしてください"),
        Arguments.of("now, the same as @PastOrPresent", new PastOrPresentBean(),
            "must be a date in the past or in the present when 'pastOrPresentBean.cond' is true",
            "「pastOrPresentBean.cond」がtrueの場合は現在もしくは過去の日付にしてください"),
        Arguments.of("a date written directly and now", new BirthDateBean(),
            "must be on or after 1900-01-01 and a date in the past or in the present"
                + " when 'birthDateBean.cond' is true",
            "「birthDateBean.cond」がtrueの場合は1900-01-01以降、現在もしくは過去の日付にしてください"),
        Arguments.of("now with an amount is shown as the date it means", new AdultBean(),
            "must be on or before " + LocalDate.now(ZoneId.systemDefault()).minusYears(18)
                + " when 'adultBean.cond' is true",
            "「adultBean.cond」がtrueの場合は" + LocalDate.now(ZoneId.systemDefault()).minusYears(18)
                + "以前の日付にしてください"),
        Arguments.of("a date-time is shown without T", new DateTimeBean(),
            "must be on or after 2025-04-01 09:00:00 when 'dateTimeBean.cond' is true",
            "「dateTimeBean.cond」がtrueの場合は2025-04-01 09:00:00以降の日付にしてください"),
        Arguments.of("opposite", new OppositeBean(),
            "must be on or after 2025-04-01 when 'oppositeBean.cond' is true,"
                + " and outside that range otherwise",
            "「oppositeBean.cond」がtrueの場合は2025-04-01以降の日付にし、"
                + "それ以外の場合はその範囲外の日付にしてください"));
  }

  @DateRangeWhen(propertyPath = "field", min = "2025-04-01", max = "2026-04-01",
      maxInclusive = false, conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class LiteralBean {
    private LocalDate field = LocalDate.of(2026, 4, 1);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "now", minInclusive = false,
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class FutureBean {
    private LocalDate field = LocalDate.of(2000, 1, 1);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", max = "now", conditionPropertyPath = "cond",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class PastOrPresentBean {
    private LocalDate field = LocalDate.of(9999, 1, 1);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "1900-01-01", max = "now",
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class BirthDateBean {
    private LocalDate field = LocalDate.of(1899, 12, 31);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", max = "now-P18Y", conditionPropertyPath = "cond",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class AdultBean {
    private LocalDate field = LocalDate.of(9999, 1, 1);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "2025-04-01T09:00:00",
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class DateTimeBean {
    private LocalDateTime field = LocalDateTime.of(2025, 4, 1, 8, 59);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "2025-04-01", conditionPropertyPath = "cond",
      conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class OppositeBean {
    private LocalDate field = LocalDate.of(2025, 3, 31);
    private boolean cond = true;
  }
}
