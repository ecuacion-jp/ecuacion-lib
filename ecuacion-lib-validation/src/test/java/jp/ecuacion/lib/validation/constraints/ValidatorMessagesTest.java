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
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.annotation.ItemNameKeyClass;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests the default English message with item names of each validator.
 *
 * <p>The message with item names contains the item names, the parameters of the validator
 *     (like {@code {min}} or {@code {format}}) and the input value, so one message per validator
 *     covers most of the message. The other forms (without item names, other languages)
 *     are covered by {@code AllLanguagesMessagesTest} and {@code MessagePropertiesFilesTest}.
 *     The parts of messages (like the conditions of the When validators) are tested
 *     in {@code ValidateWhenValidatorMessageTest} and {@code ComparisonValidatorMessageTest}.
 *     </p>
 */
@DisplayName("Validators - default English message with item names")
public class ValidatorMessagesTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-validation-test");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("validatorsAndMessages")
  @DisplayName("message of each validator")
  void message(String validatorName, Object bean, String expected) {
    List<@NonNull String> messages =
        ExceptionUtil.getMessageList(validator.validate(bean), Locale.ENGLISH, true);
    assertThat(messages).containsExactly(expected);
  }

  static Stream<@NonNull Arguments> validatorsAndMessages() {
    final String when = " when 'condition' is true.";
    return Stream.of(
        // single field
        Arguments.of("@SizeString", new SizeStringBean("a"),
            "'value' must have a size between 2 and 3. (input: a)"),
        Arguments.of("@BooleanString", new BooleanStringBean("x"),
            "'value' must be a boolean value (\"true\", \"false\", \"on\", "
                + "\"off\", \"yes\", \"no\", \"t\", \"f\", \"y\", \"n\", \"\u25CB\", "
                + "\"\u00D7\"). (input: x)"),
        Arguments.of("@IntegerString", new IntegerStringBean("x"),
            "'value' must be an integer within a reasonable range. (input: x)"),
        Arguments.of("@LongString", new LongStringBean("x"),
            "'value' must be an integer within a reasonable range. (input: x)"),
        Arguments.of("@BigDecimalString", new BigDecimalStringBean("x"),
            "'value' must be a number. (input: x)"),
        Arguments.of("@DateString", new DateStringBean("x"),
            "'value' must be a date in the format yyyy-MM-dd. (input: x)"),
        Arguments.of("@EnumElement", new EnumElementBean("X"),
            "'value' must be one of the allowed values. (input: X)"),
        Arguments.of("@PatternWithDescription", new PatternWithDescriptionBean("a"),
            "'value' must match \"[0-9]+\". (input: a)"),
        Arguments.of("@ElementsNotEmpty", new ElementsNotEmptyBean(List.of()),
            "'values' must not be empty."),
        Arguments.of("@FileExists", new FileExistsBean("no-such-path"),
            "'value' must be a path to an existing regular file. (input: no-such-path)"),
        Arguments.of("@DirExists", new DirExistsBean("no-such-path"),
            "'value' must be a path to an existing directory. (input: no-such-path)"),
        Arguments.of("@PathExists", new PathExistsBean("no-such-path"),
            "'value' must be a path to an existing file or directory. (input: no-such-path)"),
        Arguments.of("@FileExtension", new FileExtensionBean("a.txt"),
            "'value' must have the file extension \".csv\". (input: a.txt)"),
        // multiple fields
        Arguments.of("@AnyNull", new AnyNullBean("a", "b"),
            "At least one of 'value', 'value 2' must be null."),
        Arguments.of("@AnyNotNull", new AnyNotNullBean(null, null),
            "At least one of 'value', 'value 2' must not be null."),
        Arguments.of("@AllOrNoneNull", new AllOrNoneNullBean("a", null),
            "Either all or none of 'value', 'value 2' must be null."),
        Arguments.of("@AnyEmpty", new AnyEmptyBean("a", "b"),
            "At least one of 'value', 'value 2' must be empty."),
        Arguments.of("@AnyNotEmpty", new AnyNotEmptyBean("", ""),
            "At least one of 'value', 'value 2' must not be empty."),
        Arguments.of("@AllOrNoneEmpty", new AllOrNoneEmptyBean("a", ""),
            "Either all or none of 'value', 'value 2' must be empty."),
        // comparison
        Arguments.of("@GreaterThan", new GreaterThanBean(1, 2),
            "'start' must be greater than the value of 'end'."),
        Arguments.of("@GreaterThanOrEqualTo", new GreaterThanOrEqualToBean(1, 2),
            "'start' must be greater than or equal to the value of 'end'."),
        Arguments.of("@LessThan", new LessThanBean(2, 1),
            "'start' must be less than the value of 'end'."),
        Arguments.of("@LessThanOrEqualTo", new LessThanOrEqualToBean(2, 1),
            "'start' must be less than or equal to the value of 'end'."),
        // When
        Arguments.of("@NullWhen", new NullWhenBean("a", true),
            "'value' must be null" + when),
        Arguments.of("@NotNullWhen", new NotNullWhenBean(null, true),
            "'value' must not be null" + when),
        Arguments.of("@EmptyWhen", new EmptyWhenBean("a", true),
            "'value' must be empty" + when),
        Arguments.of("@NotEmptyWhen", new NotEmptyWhenBean("", true),
            "'value' must not be empty" + when),
        Arguments.of("@NotBlankWhen", new NotBlankWhenBean(" ", true),
            "'value' must not be blank" + when),
        Arguments.of("@NumberRangeWhen", new NumberRangeWhenBean(11, true),
            "'value' must be greater than or equal to 1 and less than or equal to 10" + when),
        Arguments.of("@DateRangeWhen", new DateRangeWhenBean(LocalDate.of(2026, 4, 1), true),
            "'value' must be on or after 2025-04-01 and before 2026-04-01" + when),
        Arguments.of("@DigitsWhen", new DigitsWhenBean(new BigDecimal("1234.5"), true),
            "'value' has a numeric value out of bounds (<3 digits>.<2 digits> expected)"
                + when),
        Arguments.of("@TrueWhen", new TrueWhenBean(false, true),
            "'flag' must be true" + when),
        Arguments.of("@FalseWhen", new FalseWhenBean(true, true),
            "'flag' must be false" + when),
        Arguments.of("@StringWhen", new StringWhenBean("a", true),
            "'value' must be 'x'" + when),
        Arguments.of("@NotStringWhen", new NotStringWhenBean("x", true),
            "'value' must be other than 'x'" + when),
        Arguments.of("@PatternWhen", new PatternWhenBean("a", true),
            "'value' must match \"[0-9]+\"" + when),
        Arguments.of("@NotPatternWhen", new NotPatternWhenBean("1", true),
            "'value' must not match the pattern \"[0-9]+\"" + when),
        Arguments.of("@ValueOfPropertyPathWhen", new ValueOfPropertyPathWhenBean("a", "b", true),
            "'value' must be 'b'" + when),
        Arguments.of("@NotValueOfPropertyPathWhen",
            new NotValueOfPropertyPathWhenBean("a", "a", true),
            "'value' must be other than 'a'" + when));
  }

  private enum SampleEnum {
    A, B
  }

  // single field

  @ItemNameKeyClass("msg")
  private record SizeStringBean(@SizeString(min = 2, max = 3) String value) {}

  @ItemNameKeyClass("msg")
  private record BooleanStringBean(@BooleanString String value) {}

  @ItemNameKeyClass("msg")
  private record IntegerStringBean(@IntegerString String value) {}

  @ItemNameKeyClass("msg")
  private record LongStringBean(@LongString String value) {}

  @ItemNameKeyClass("msg")
  private record BigDecimalStringBean(@BigDecimalString String value) {}

  @ItemNameKeyClass("msg")
  private record DateStringBean(@DateString String value) {}

  @ItemNameKeyClass("msg")
  private record EnumElementBean(@EnumElement(enumClass = SampleEnum.class) String value) {}

  @ItemNameKeyClass("msg")
  private record PatternWithDescriptionBean(
      @PatternWithDescription(regexp = "[0-9]+") String value) {}

  @ItemNameKeyClass("msg")
  private record ElementsNotEmptyBean(@ElementsNotEmpty List<String> values) {}

  @ItemNameKeyClass("msg")
  private record FileExistsBean(@FileExists String value) {}

  @ItemNameKeyClass("msg")
  private record DirExistsBean(@DirExists String value) {}

  @ItemNameKeyClass("msg")
  private record PathExistsBean(@PathExists String value) {}

  @ItemNameKeyClass("msg")
  private record FileExtensionBean(@FileExtension("csv") String value) {}

  // multiple fields

  @ItemNameKeyClass("msg")
  @AnyNull(propertyPath = {"value", "value2"})
  private record AnyNullBean(@Nullable String value, @Nullable String value2) {}

  @ItemNameKeyClass("msg")
  @AnyNotNull(propertyPath = {"value", "value2"})
  private record AnyNotNullBean(@Nullable String value, @Nullable String value2) {}

  @ItemNameKeyClass("msg")
  @AllOrNoneNull(propertyPath = {"value", "value2"})
  private record AllOrNoneNullBean(@Nullable String value, @Nullable String value2) {}

  @ItemNameKeyClass("msg")
  @AnyEmpty(propertyPath = {"value", "value2"})
  private record AnyEmptyBean(String value, String value2) {}

  @ItemNameKeyClass("msg")
  @AnyNotEmpty(propertyPath = {"value", "value2"})
  private record AnyNotEmptyBean(String value, String value2) {}

  @ItemNameKeyClass("msg")
  @AllOrNoneEmpty(propertyPath = {"value", "value2"})
  private record AllOrNoneEmptyBean(String value, String value2) {}

  // comparison

  @ItemNameKeyClass("msg")
  @GreaterThan(propertyPath = "start", baselinePropertyPath = "end")
  private record GreaterThanBean(int start, int end) {}

  @ItemNameKeyClass("msg")
  @GreaterThanOrEqualTo(propertyPath = "start", baselinePropertyPath = "end")
  private record GreaterThanOrEqualToBean(int start, int end) {}

  @ItemNameKeyClass("msg")
  @LessThan(propertyPath = "start", baselinePropertyPath = "end")
  private record LessThanBean(int start, int end) {}

  @ItemNameKeyClass("msg")
  @LessThanOrEqualTo(propertyPath = "start", baselinePropertyPath = "end")
  private record LessThanOrEqualToBean(int start, int end) {}

  // When

  @ItemNameKeyClass("msg")
  @NullWhen(propertyPath = "value", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record NullWhenBean(@Nullable String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotNullWhen(propertyPath = "value", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record NotNullWhenBean(@Nullable String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @EmptyWhen(propertyPath = "value", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record EmptyWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record NotEmptyWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotBlankWhen(propertyPath = "value", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record NotBlankWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NumberRangeWhen(propertyPath = "value", min = "1", max = "10",
      conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record NumberRangeWhenBean(int value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @DateRangeWhen(propertyPath = "value", min = "2025-04-01", max = "2026-04-01",
      maxInclusive = false, conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record DateRangeWhenBean(LocalDate value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @DigitsWhen(propertyPath = "value", integer = 3, fraction = 2,
      conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record DigitsWhenBean(BigDecimal value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @TrueWhen(propertyPath = "flag", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record TrueWhenBean(boolean flag, boolean condition) {}

  @ItemNameKeyClass("msg")
  @FalseWhen(propertyPath = "flag", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record FalseWhenBean(boolean flag, boolean condition) {}

  @ItemNameKeyClass("msg")
  @StringWhen(propertyPath = "value", string = "x", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record StringWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotStringWhen(propertyPath = "value", string = "x", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record NotStringWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @PatternWhen(propertyPath = "value", regexp = "[0-9]+", conditionPropertyPath = "condition",
      conditionValueBoolean = true)
  private record PatternWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotPatternWhen(propertyPath = "value", regexp = "[0-9]+",
      conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record NotPatternWhenBean(String value, boolean condition) {}

  @ItemNameKeyClass("msg")
  @ValueOfPropertyPathWhen(propertyPath = "value", valuePropertyPath = "value2",
      conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record ValueOfPropertyPathWhenBean(String value, String value2, boolean condition) {}

  @ItemNameKeyClass("msg")
  @NotValueOfPropertyPathWhen(propertyPath = "value", valuePropertyPath = "value2",
      conditionPropertyPath = "condition", conditionValueBoolean = true)
  private record NotValueOfPropertyPathWhenBean(String value, String value2,
      boolean condition) {}
}
