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
package jp.ecuacion.lib.core.util;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Negative;
import jakarta.validation.constraints.NegativeOrZero;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.annotation.ItemNameKeyClass;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the default English message with item names of each Jakarta Validation standard
 *     constraint, which ecuacion-lib-core defines in {@code ValidationMessagesWithItemNames}.
 *
 * <p>The message with item names contains the item name, the parameters of the constraint
 *     and the input value, so one message per constraint covers most of the message.
 *     The other forms and languages are covered by {@code MessagePropertiesFilesTest}
 *     and the tests of the messages of all languages.</p>
 */
@DisplayName("Jakarta Validation standard constraints - default English message with item names")
public class ConstraintMessagesTest {

  private static final LocalDate PAST = LocalDate.of(2000, 1, 1);
  private static final LocalDate FUTURE = LocalDate.of(2999, 1, 1);

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-core-test");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("constraintsAndMessages")
  @DisplayName("message of each constraint")
  void message(String constraintName, Object bean, String expected) {
    List<@NonNull String> messages =
        ExceptionUtil.getMessageList(validator.validate(bean), Locale.ENGLISH, true);
    assertThat(messages).containsExactly(expected);
  }

  static Stream<@NonNull Arguments> constraintsAndMessages() {
    return Stream.of(
        Arguments.of("@AssertFalse", new AssertFalseBean(true),
            "'value' must be false. (input: true)"),
        Arguments.of("@AssertTrue", new AssertTrueBean(false),
            "'value' must be true. (input: false)"),
        Arguments.of("@DecimalMax", new DecimalMaxBean(new BigDecimal("10.6")),
            "'value' must be less than or equal to 10.5. (input: 10.6)"),
        Arguments.of("@DecimalMin", new DecimalMinBean(new BigDecimal("10.4")),
            "'value' must be greater than 10.5. (input: 10.4)"),
        Arguments.of("@Digits", new DigitsBean(new BigDecimal("123.456")),
            "'value' has a numeric value out of bounds (<2 digits>.<1 digits> expected). "
                + "(input: 123.456)"),
        Arguments.of("@Email", new EmailBean("abc"),
            "'value' must be a well-formed email address. (input: abc)"),
        Arguments.of("@Future", new FutureBean(PAST),
            "'value' must be a future date. (input: 2000-01-01)"),
        Arguments.of("@FutureOrPresent", new FutureOrPresentBean(PAST),
            "'value' must be a date in the present or in the future. (input: 2000-01-01)"),
        Arguments.of("@Max", new MaxBean(11),
            "'value' must be less than or equal to 10. (input: 11)"),
        Arguments.of("@Min", new MinBean(9),
            "'value' must be greater than or equal to 10. (input: 9)"),
        Arguments.of("@Negative", new NegativeBean(1),
            "'value' must be less than 0. (input: 1)"),
        Arguments.of("@NegativeOrZero", new NegativeOrZeroBean(1),
            "'value' must be less than or equal to 0. (input: 1)"),
        Arguments.of("@NotBlank", new NotBlankBean(" "),
            "'value' must not be blank."),
        Arguments.of("@NotEmpty", new NotEmptyBean(""),
            "'value' must not be empty."),
        Arguments.of("@NotNull", new NotNullBean(null),
            "'value' must not be null."),
        Arguments.of("@Null", new NullBean("a"),
            "'value' must be null. (input: a)"),
        Arguments.of("@Past", new PastBean(FUTURE),
            "'value' must be a past date. (input: 2999-01-01)"),
        Arguments.of("@PastOrPresent", new PastOrPresentBean(FUTURE),
            "'value' must be a date in the past or in the present. (input: 2999-01-01)"),
        Arguments.of("@Pattern", new PatternBean("a"),
            "'value' must match \"[0-9]+\". (input: a)"),
        Arguments.of("@Positive", new PositiveBean(-1),
            "'value' must be greater than 0. (input: -1)"),
        Arguments.of("@PositiveOrZero", new PositiveOrZeroBean(-1),
            "'value' must be greater than or equal to 0. (input: -1)"),
        Arguments.of("@Size", new SizeBean("a"),
            "'value' must have a size between 2 and 3. (input: a)"));
  }

  @ItemNameKeyClass("msg")
  private record AssertFalseBean(@AssertFalse boolean value) {}

  @ItemNameKeyClass("msg")
  private record AssertTrueBean(@AssertTrue boolean value) {}

  @ItemNameKeyClass("msg")
  private record DecimalMaxBean(@DecimalMax("10.5") BigDecimal value) {}

  @ItemNameKeyClass("msg")
  private record DecimalMinBean(@DecimalMin(value = "10.5", inclusive = false) BigDecimal value) {}

  @ItemNameKeyClass("msg")
  private record DigitsBean(@Digits(integer = 2, fraction = 1) BigDecimal value) {}

  @ItemNameKeyClass("msg")
  private record EmailBean(@Email String value) {}

  @ItemNameKeyClass("msg")
  private record FutureBean(@Future LocalDate value) {}

  @ItemNameKeyClass("msg")
  private record FutureOrPresentBean(@FutureOrPresent LocalDate value) {}

  @ItemNameKeyClass("msg")
  private record MaxBean(@Max(10) int value) {}

  @ItemNameKeyClass("msg")
  private record MinBean(@Min(10) int value) {}

  @ItemNameKeyClass("msg")
  private record NegativeBean(@Negative int value) {}

  @ItemNameKeyClass("msg")
  private record NegativeOrZeroBean(@NegativeOrZero int value) {}

  @ItemNameKeyClass("msg")
  private record NotBlankBean(@NotBlank String value) {}

  @ItemNameKeyClass("msg")
  private record NotEmptyBean(@NotEmpty String value) {}

  @ItemNameKeyClass("msg")
  @SuppressWarnings("MultipleNullnessAnnotations")
  private record NotNullBean(@NotNull @Nullable String value) {}

  @ItemNameKeyClass("msg")
  private record NullBean(@Null String value) {}

  @ItemNameKeyClass("msg")
  private record PastBean(@Past LocalDate value) {}

  @ItemNameKeyClass("msg")
  private record PastOrPresentBean(@PastOrPresent LocalDate value) {}

  @ItemNameKeyClass("msg")
  private record PatternBean(@Pattern(regexp = "[0-9]+") String value) {}

  @ItemNameKeyClass("msg")
  private record PositiveBean(@Positive int value) {}

  @ItemNameKeyClass("msg")
  private record PositiveOrZeroBean(@PositiveOrZero int value) {}

  @ItemNameKeyClass("msg")
  private record SizeBean(@Size(min = 2, max = 3) String value) {}
}
