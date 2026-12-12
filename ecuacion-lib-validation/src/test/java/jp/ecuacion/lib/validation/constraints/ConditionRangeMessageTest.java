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
import java.time.ZoneId;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.validation.constraints.enums.ConditionOperator;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the description of the condition value range ({@code @ConditionRange})
 *     in the message, in English and Japanese.
 */
@DisplayName("conditionValueRange - message")
public class ConditionRangeMessageTest {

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
        Arguments.of("numbers, both bounds", new NumberBean(),
            "must not be null when 'numberBean.age' is greater than or equal to 18"
                + " and less than 65",
            "「numberBean.age」が18以上65未満の場合はnull以外にしてください"),
        Arguments.of("numbers, NOT_EQUAL_TO", new NotEqualToBean(),
            "must not be null when 'notEqualToBean.age' is not greater than 17",
            "「notEqualToBean.age」が17超以外の場合はnull以外にしてください"),
        Arguments.of("dates, both bounds", new DateBean(),
            "must not be null when 'dateBean.date' is on or after 2025-04-01"
                + " and before 2026-04-01",
            "「dateBean.date」が2025-04-01以降、2026-04-01より前の場合はnull以外にしてください"),
        Arguments.of("now with an amount is shown as the date it means", new NowBean(),
            "must not be null when 'nowBean.date' is on or before "
                + LocalDate.now(ZoneId.systemDefault()).minusYears(18),
            "「nowBean.date」が" + LocalDate.now(ZoneId.systemDefault()).minusYears(18)
                + "以前の場合はnull以外にしてください"),
        Arguments.of("multiple conditions", new ConditionsBean(),
            "must not be null when 'conditionsBean.age' is less than or equal to 12"
                + " and 'conditionsBean.date' is after 2025-04-01",
            "「conditionsBean.age」が12以下で、かつ「conditionsBean.date」が2025-04-01より後の場合は"
                + "null以外にしてください"));
  }

  @NotNullWhen(propertyPath = "field", conditionPropertyPath = "age",
      conditionValueRange = @ConditionRange(min = "18", max = "65", maxInclusive = false))
  @SuppressWarnings("unused")
  private static class NumberBean {
    private @Nullable String field = null;
    private int age = 20;
  }

  @NotNullWhen(propertyPath = "field", conditionPropertyPath = "age",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValueRange = @ConditionRange(min = "17", minInclusive = false))
  @SuppressWarnings("unused")
  private static class NotEqualToBean {
    private @Nullable String field = null;
    private int age = 10;
  }

  @NotNullWhen(propertyPath = "field", conditionPropertyPath = "date",
      conditionValueRange = @ConditionRange(min = "2025-04-01", max = "2026-04-01",
          maxInclusive = false))
  @SuppressWarnings("unused")
  private static class DateBean {
    private @Nullable String field = null;
    private LocalDate date = LocalDate.of(2025, 5, 1);
  }

  @NotNullWhen(propertyPath = "field", conditionPropertyPath = "date",
      conditionValueRange = @ConditionRange(max = "now-P18Y"))
  @SuppressWarnings("unused")
  private static class NowBean {
    private @Nullable String field = null;
    private LocalDate date = LocalDate.of(2000, 1, 1);
  }

  @NotNullWhen(propertyPath = "field", conditions = {
      @Condition(propertyPath = "age", valueRange = @ConditionRange(max = "12")),
      @Condition(propertyPath = "date",
          valueRange = @ConditionRange(min = "2025-04-01", minInclusive = false))})
  @SuppressWarnings("unused")
  private static class ConditionsBean {
    private @Nullable String field = null;
    private int age = 10;
    private LocalDate date = LocalDate.of(2025, 5, 1);
  }
}
