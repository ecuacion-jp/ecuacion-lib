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
package jp.ecuacion.lib.validation.business.messages;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertTrue;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.validation.constraints.Condition;
import jp.ecuacion.lib.validation.constraints.DateRangeWhen;
import jp.ecuacion.lib.validation.constraints.DigitsWhen;
import jp.ecuacion.lib.validation.constraints.FalseWhen;
import jp.ecuacion.lib.validation.constraints.NotEmptyWhen;
import jp.ecuacion.lib.validation.constraints.NotNullWhen;
import jp.ecuacion.lib.validation.constraints.NullWhen;
import jp.ecuacion.lib.validation.constraints.NumberRangeWhen;
import jp.ecuacion.lib.validation.constraints.PatternWhen;
import jp.ecuacion.lib.validation.constraints.TrueWhen;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValueState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests that the business-friendly messages, including the message parts of *When validators,
 *     are used when this module is added.
 */
@DisplayName("business-friendly messages")
public class BusinessMessagesTest {

  private Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @ParameterizedTest(name = "{1}")
  @MethodSource("beanAndExpectedMessages")
  @DisplayName("*When validators produce business-friendly messages")
  void whenValidatorMessageTest(Object bean, String expectedEn, String expectedJa) {
    assertThat(ExceptionUtil.getMessageList(validator.validate(bean), Locale.ENGLISH).get(0))
        .isEqualTo(expectedEn);
    assertThat(ExceptionUtil.getMessageList(validator.validate(bean), Locale.JAPANESE).get(0))
        .isEqualTo(expectedJa);
  }

  @SuppressWarnings("null")
  static Stream<Arguments> beanAndExpectedMessages() {
    return Stream.of(
        Arguments.of(new NotNullWhenBean(),
            "is required when 'notNullWhenBean.cond' is selected, and must not be entered otherwise",
            "「notNullWhenBean.cond」が選択されている場合は入力必須、それ以外の場合は入力不可です"),
        Arguments.of(new NullWhenBean(),
            "must not be entered when 'nullWhenBean.cond' is selected, and is required otherwise",
            "「nullWhenBean.cond」が選択されている場合は入力不可、それ以外の場合は入力必須です"),
        Arguments.of(new NotEmptyWhenConditionNullBean(),
            "is required when 'notEmptyWhenConditionNullBean.cond' is not provided",
            "「notEmptyWhenConditionNullBean.cond」が未入力の場合は入力必須です"),
        Arguments.of(new NotEmptyWhenMultipleConditionsBean(),
            "is required when 'notEmptyWhenMultipleConditionsBean.cond1' is blank"
            + " and 'notEmptyWhenMultipleConditionsBean.cond2' is selected",
            "「notEmptyWhenMultipleConditionsBean.cond1」が空欄で、かつ"
            + "「notEmptyWhenMultipleConditionsBean.cond2」が選択されている場合は入力必須です"),
        Arguments.of(new TrueWhenBean(),
            "must be selected when 'trueWhenBean.cond' is selected, and not selected otherwise",
            "「trueWhenBean.cond」が選択されている場合は選択し、それ以外の場合は選択しないようにしてください"),
        Arguments.of(new FalseWhenBean(),
            "must not be selected when 'falseWhenBean.cond' is not selected, and selected otherwise",
            "「falseWhenBean.cond」が選択されていない場合は選択しないようにし、"
            + "それ以外の場合は選択するようにしてください"),
        Arguments.of(new PatternWhenBean(),
            "must be in the correct format (digits only) when 'patternWhenBean.cond' is selected,"
            + " and must not be in that format otherwise",
            "「patternWhenBean.cond」が選択されている場合は適切な形式（digits only）で入力し、"
            + "それ以外の場合は指定の形式以外で入力してください"),
        Arguments.of(new NumberRangeWhenBean(),
            "must be at least 1 and at most 10 when 'numberRangeWhenBean.cond' is selected,"
            + " and must be outside that range otherwise",
            "「numberRangeWhenBean.cond」が選択されている場合は1以上10以下の数値を入力し、"
            + "それ以外の場合はその範囲外の数値を入力してください"),
        Arguments.of(new NumberRangeWhenExclusiveBean(),
            "must be greater than 0 when 'numberRangeWhenExclusiveBean.cond' is selected",
            "「numberRangeWhenExclusiveBean.cond」が選択されている場合は0より大きい数値を入力してください"),
        Arguments.of(new DateRangeWhenBean(),
            "must be on or after 2025-04-01 and today or earlier"
            + " when 'dateRangeWhenBean.cond' is selected",
            "「dateRangeWhenBean.cond」が選択されている場合は2025-04-01以降、今日以前の日付を入力してください"),
        Arguments.of(new DateRangeWhenFutureBean(),
            "must be after today when 'dateRangeWhenFutureBean.cond' is selected",
            "「dateRangeWhenFutureBean.cond」が選択されている場合は今日より後の日付を入力してください"),
        Arguments.of(new DigitsWhenBean(),
            "must have at most 3 integer digits and 2 fractional digits"
            + " when 'digitsWhenBean.cond' is selected",
            "「digitsWhenBean.cond」が選択されている場合は整数3桁以内、小数点以下2桁以内の数値を入力してください"),
        Arguments.of(new DigitsWhenOppositeBean(),
            "must have at most 3 integer digits and 2 fractional digits"
            + " when 'digitsWhenOppositeBean.cond' is selected,"
            + " and must be outside that range otherwise",
            "「digitsWhenOppositeBean.cond」が選択されている場合は整数3桁以内、小数点以下2桁以内の数値を入力し、"
            + "それ以外の場合はその範囲外の数値を入力してください"),
        Arguments.of(new AssertTrueBean(), "must be selected", "選択してください"));
  }

  @NotNullWhen(propertyPath = "field", conditionPropertyPath = "cond",
      conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class NotNullWhenBean {
    private String field = null;
    private boolean cond = true;
  }

  @NullWhen(propertyPath = "field", conditionPropertyPath = "cond",
      conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class NullWhenBean {
    private String field = "a";
    private boolean cond = true;
  }

  @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "cond",
      conditionValueState = ConditionValueState.NULL)
  @SuppressWarnings("unused")
  private static class NotEmptyWhenConditionNullBean {
    private String field = "";
    private String cond = null;
  }

  @NotEmptyWhen(propertyPath = "field", conditions = {
      @Condition(propertyPath = "cond1", valueState = ConditionValueState.EMPTY),
      @Condition(propertyPath = "cond2", valueBoolean = true)})
  @SuppressWarnings("unused")
  private static class NotEmptyWhenMultipleConditionsBean {
    private String field = "";
    private String cond1 = "";
    private boolean cond2 = true;
  }

  @TrueWhen(propertyPath = "field", conditionPropertyPath = "cond",
      conditionValueBoolean = true, oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class TrueWhenBean {
    private boolean field = false;
    private boolean cond = true;
  }

  @FalseWhen(propertyPath = "field", conditionPropertyPath = "cond",
      conditionValueBoolean = false, oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class FalseWhenBean {
    private boolean field = true;
    private boolean cond = false;
  }

  @PatternWhen(propertyPath = "field", regexp = "\\d+", description = "digits only",
      conditionPropertyPath = "cond", conditionValueBoolean = true,
      oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class PatternWhenBean {
    private String field = "abc";
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
      conditionPropertyPath = "cond", conditionValueBoolean = true,
      oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class NumberRangeWhenBean {
    private int field = 11;
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", min = "0", minInclusive = false,
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NumberRangeWhenExclusiveBean {
    private int field = 0;
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "2025-04-01", max = "now",
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class DateRangeWhenBean {
    private LocalDate field = LocalDate.of(2025, 3, 31);
    private boolean cond = true;
  }

  @DateRangeWhen(propertyPath = "field", min = "now", minInclusive = false,
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class DateRangeWhenFutureBean {
    private LocalDate field = LocalDate.of(2000, 1, 1);
    private boolean cond = true;
  }

  @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class DigitsWhenBean {
    private BigDecimal field = new BigDecimal("1234.5");
    private boolean cond = true;
  }

  @DigitsWhen(propertyPath = "field", integer = 3, fraction = 2,
      conditionPropertyPath = "cond", conditionValueBoolean = true,
      oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class DigitsWhenOppositeBean {
    private BigDecimal field = new BigDecimal("1234.5");
    private boolean cond = true;
  }

  @SuppressWarnings("unused")
  private static class AssertTrueBean {
    @AssertTrue
    private boolean field = false;
  }
}
