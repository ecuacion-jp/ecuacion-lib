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
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the parameter {@code range} of the message of {@code @NumberRangeWhen}:
 *     the combinations of the bounds, inclusive or exclusive, in English and Japanese.
 */
@DisplayName("@NumberRangeWhen - message")
public class NumberRangeWhenMessageTest {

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
        Arguments.of("both bounds, inclusive", new BothInclusiveBean(),
            "must be greater than or equal to 1 and less than or equal to 10"
                + " when 'bothInclusiveBean.cond' is true",
            "「bothInclusiveBean.cond」がtrueの場合は1以上10以下の値にしてください"),
        Arguments.of("both bounds, exclusive", new BothExclusiveBean(),
            "must be greater than 1 and less than 10 when 'bothExclusiveBean.cond' is true",
            "「bothExclusiveBean.cond」がtrueの場合は1より大きく10より小さな値にしてください"),
        Arguments.of("min only, exclusive", new MinExclusiveBean(),
            "must be greater than 0 when 'minExclusiveBean.cond' is true",
            "「minExclusiveBean.cond」がtrueの場合は0より大きな値にしてください"),
        Arguments.of("max only, inclusive", new MaxInclusiveBean(),
            "must be less than or equal to 100.5 when 'maxInclusiveBean.cond' is true",
            "「maxInclusiveBean.cond」がtrueの場合は100.5以下の値にしてください"),
        Arguments.of("opposite", new OppositeBean(),
            "must be greater than or equal to 1 and less than or equal to 10"
                + " when 'oppositeBean.cond' is true, and outside that range otherwise",
            "「oppositeBean.cond」がtrueの場合は1以上10以下の値にし、"
                + "それ以外の場合はその範囲外の値にしてください"));
  }

  @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class BothInclusiveBean {
    private int field = 11;
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", min = "1", minInclusive = false, max = "10",
      maxInclusive = false, conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class BothExclusiveBean {
    private int field = 10;
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", min = "0", minInclusive = false,
      conditionPropertyPath = "cond", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class MinExclusiveBean {
    private int field = 0;
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", max = "100.5", conditionPropertyPath = "cond",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class MaxInclusiveBean {
    private int field = 101;
    private boolean cond = true;
  }

  @NumberRangeWhen(propertyPath = "field", min = "1", max = "10",
      conditionPropertyPath = "cond", conditionValueBoolean = true,
      oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class OppositeBean {
    private int field = 11;
    private boolean cond = true;
  }
}
