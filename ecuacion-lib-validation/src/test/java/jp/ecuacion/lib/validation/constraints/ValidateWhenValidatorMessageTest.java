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
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import jp.ecuacion.lib.core.annotation.ItemNameKeyClass;
import jp.ecuacion.lib.core.item.Item;
import jp.ecuacion.lib.core.item.ItemContainer;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ValidatorMessageParameterCreator;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum;
import jp.ecuacion.lib.validation.constant.EclibValidationConstants;
import jp.ecuacion.lib.validation.constraints.enums.ConditionOperator;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValueState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests messages for all {@code ValidateWhen} validators.
 *
 * <p>This class covers two concerns:</p>
 * <ul>
 *   <li>Basic wiring: each of the 9 validators produces a non-empty message.</li>
 *   <li>Message parameter creator: all {@code ConditionValue} × {@code ConditionOperator}
 *       × displayString combinations produce the expected message text.
 *       {@code @NotEmptyWhen} is used as the representative validator.</li>
 * </ul>
 */
@DisplayName("ValidateWhen validators - message content")
@SuppressWarnings("ArrayRecordComponent")
public class ValidateWhenValidatorMessageTest {

  private Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-validation-test");
  }

  private String getMessage(Object object) {
    return ExceptionUtil.getMessageList(validator.validate(object), Locale.ENGLISH).get(0);
  }

  // -------------------------------------------------------------------------
  // Each validator produces the expected message (basic wiring check)
  // -------------------------------------------------------------------------

  @ParameterizedTest(name = "{1}")
  @MethodSource("validatorBeanAndExpectedMessage")
  @DisplayName("each validator produces the expected message")
  void messageTest(Object bean, String expectedMessage) {
    assertThat(ExceptionUtil.getMessageList(validator.validate(bean), Locale.ENGLISH).get(0))
        .isEqualTo(expectedMessage);
  }

  @SuppressWarnings("null")
  static Stream<Arguments> validatorBeanAndExpectedMessage() {
    return Stream.of(
        Arguments.of(new EmptyWhenTest(),
            "needs to be empty when 'condition field' is selected"),
        Arguments.of(new NotEmptyWhenTest(),
            "needs to be not empty when 'condition field' is selected"),
        Arguments.of(new TrueWhenTest(),
            "needs to be true when 'condition field' is selected"),
        Arguments.of(new FalseWhenTest(),
            "needs to be false when 'condition field' is selected"),
        Arguments.of(new StringWhenTest(),
            "needs to be 'expected' when 'condition field' is selected"),
        Arguments.of(new NotStringWhenTest(),
            "needs to be other than 'forbidden' when 'condition field' is selected"),
        Arguments.of(new PatternWhenTest(),
            "needs to match the pattern \"\\d+\" when 'condition field' is selected"),
        Arguments.of(new NotPatternWhenTest(),
            "needs to not match the pattern \"\\d+\" when 'condition field' is selected"),
        Arguments.of(new ValueOfPropertyPathWhenTest(),
            "needs to be 'xyz' when 'condition field' is selected")
    );
  }

  // -------------------------------------------------------------------------
  // description of @PatternWhen / @NotPatternWhen (the regexp of the validated value)
  // -------------------------------------------------------------------------

  @ParameterizedTest(name = "{1}")
  @MethodSource("patternDescriptionAndExpectedMessage")
  @DisplayName("description of @PatternWhen / @NotPatternWhen is shown in the message")
  void patternDescriptionTest(Object bean, String expectedMessage) {
    assertThat(getMessage(bean)).isEqualTo(expectedMessage);
  }

  static Stream<@NonNull Arguments> patternDescriptionAndExpectedMessage() {
    String postfix = " when 'condition field' is selected";
    return Stream.of(
        // description is empty: the regexp itself is shown
        Arguments.of(new PatternWhenTest(), "needs to match the pattern \"\\d+\"" + postfix),
        Arguments.of(new NotPatternWhenTest(),
            "needs to not match the pattern \"\\d+\"" + postfix),
        // description exists in ValidationMessagesPatternDescriptions: the value is shown
        Arguments.of(new PatternWhenWithResolvedDescTest(),
            "needs to match the pattern \"alphanumeric, \".\", \"-\" and \"_\"\"" + postfix),
        // description does not exist in the properties file: the string itself is shown
        Arguments.of(new PatternWhenWithDescTest(),
            "needs to match the pattern \"digits only\"" + postfix),
        Arguments.of(new NotPatternWhenWithDescTest(),
            "needs to not match the pattern \"digits only\"" + postfix));
  }

  @Test
  @DisplayName("description of @PatternWhen is shown in the message with item names")
  void patternDescriptionWithItemNameTest() {
    assertThat(ExceptionUtil
        .getMessageList(validator.validate(new PatternWhenWithDescTest()), Locale.ENGLISH, true)
        .get(0)).isEqualTo("'field' needs to match the pattern \"digits only\""
            + " when 'condition field' is selected.");
  }

  @Test
  @DisplayName("braces in the regexp are displayed as they are")
  void bracesInRegexpTest() {
    assertThat(getMessage(new PatternWhenWithBracesTest()))
        .isEqualTo("needs to match the pattern \"\\d{3}\" when 'condition field' is selected");
    assertThat(ExceptionUtil
        .getMessageList(validator.validate(new PatternWhenWithBracesTest()), Locale.ENGLISH, true)
        .get(0)).isEqualTo("'field' needs to match the pattern \"\\d{3}\""
            + " when 'condition field' is selected.");
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("patternWhenMessageParameterCreators")
  @DisplayName("description is resolved from ValidationMessagesPatternDescriptions")
  void patternDescriptionIsResolvedFromPatternDescriptions(Object bean,
      ValidatorMessageParameterCreator creator) {
    var cv = validator.validate(bean).iterator().next();
    var params =
        creator.create(cv, new HashMap<>(cv.getConstraintDescriptor().getAttributes()));

    assertThat(params.get("description")).isInstanceOfSatisfying(Arg.class, arg -> {
      assertThat(arg.getFileKinds()).containsExactly(
          PropertiesFileUtilFileKindEnum.VALIDATION_MESSAGES_PATTERN_DESCRIPTIONS);
      assertThat(arg.getArgValue()).isEqualTo("digits only");
    });
  }

  static Stream<@NonNull Arguments> patternWhenMessageParameterCreators() {
    return Stream.of(
        Arguments.of(new PatternWhenWithDescTest(), new PatternWhenMessageParameterCreator()),
        Arguments.of(new NotPatternWhenWithDescTest(),
            new NotPatternWhenMessageParameterCreator()));
  }

  // -------------------------------------------------------------------------
  // All ConditionValue × ConditionOperator × displayString combinations
  // (ValidateWhenValidatorMessageParameterCreator behavior, using @NotEmptyWhen)
  // -------------------------------------------------------------------------

  @ParameterizedTest(name = "{1}")
  @MethodSource("conditionValueAndOperatorCombinations")
  @DisplayName("message content matches expected for each ConditionValue and ConditionOperator")
  public void conditionValueAndOperatorTest(Object bean, String expectedMessage) {
    assertThat(getMessage(bean)).isEqualTo(expectedMessage);
  }

  @SuppressWarnings("null")
  static Stream<Arguments> conditionValueAndOperatorCombinations() {
    String p1 = "needs to be not empty when ";
    String p2 = p1 + "'condition value' ";
    return Stream.of(
        // EMPTY / NOT_EMPTY with EQUAL_TO / NOT_EQUAL_TO
        Arguments.of(new EmptyEqualToBean(null, null), p2 + "is empty"),
        Arguments.of(new NotEmptyEqualToBean(null, "a"), p2 + "is not empty"),
        Arguments.of(new EmptyNotEqualToBean(null, "a"), p2 + "is not empty"),
        Arguments.of(new NotEmptyNotEqualToBean(null, null), p2 + "is empty"),
        // TRUE / FALSE with EQUAL_TO / NOT_EQUAL_TO
        Arguments.of(new TrueEqualToBean(null, true), p2 + "is selected"),
        Arguments.of(new TrueNotEqualToBean(null, false), p2 + "is not selected"),
        Arguments.of(new FalseEqualToBean(null, false), p2 + "is not selected"),
        Arguments.of(new FalseNotEqualToBean(null, true), p2 + "is selected"),
        // conditionValue inferred from conditionValueBoolean / conditionValueState: the
        // message parameter creator must resolve the same way ValidateWhenValidator does,
        // since ConstraintViolation attributes carry the raw (unresolved) annotation value.
        Arguments.of(new InferredTrueBean(null, true), p2 + "is selected"),
        Arguments.of(new InferredStateEmptyBean(null, null), p2 + "is empty"),
        // STRING, EQUAL_TO: no displayString
        Arguments.of(new StringEqualToSinBean(null, "test"), p2 + "is 'test'"),
        Arguments.of(new StringEqualToMulBean(null, "test1"), p2 + "is one of 'test1', 'test2'"),
        // VALIDATOR_PARAMETER_NULL means null, which is shown as an empty string
        // in the same way as a null value of conditionValuePropertyPath.
        Arguments.of(new StringEqualToMulWithNullBean(null, "test1"),
            p2 + "is one of '', 'test1'"),
        // STRING, EQUAL_TO: displayString not in properties file
        Arguments.of(new StringEqualToWithDisplayStringSinBean(null, "test", "some value"),
            p2 + "is 'some value'"),
        Arguments.of(
            new StringEqualToWithDisplayStringMulBean(null, "test1",
                new String[]{"some value 1", "some value 2"}),
            p2 + "is one of 'some value 1', 'some value 2'"),
        // STRING, EQUAL_TO: displayString resolved from properties file
        Arguments.of(
            new StringEqualToWithDisplayStringSinBean(null, "test", "value.from.enum_names"),
            p2 + "is 'some value'"),
        Arguments.of(
            new StringEqualToWithDisplayStringMulBean(null, "test1",
                new String[]{"value.from.item_names.1", "value.from.item_names.2"}),
            p2 + "is one of 'some value 1', 'some value 2'"),
        // STRING, NOT_EQUAL_TO: no displayString
        Arguments.of(new StringNotEqualToSinBean(null, "a"), p2 + "is not 'test'"),
        Arguments.of(new StringNotEqualToMulBean(null, "a"),
            p2 + "is not one of 'test1', 'test2'"),
        // STRING, NOT_EQUAL_TO: displayString not in properties file
        Arguments.of(new StringNotEqualToWithDisplayStringSinBean(null, "a", "some value"),
            p2 + "is not 'some value'"),
        Arguments.of(
            new StringNotEqualToWithDisplayStringMulBean(null, "a",
                new String[]{"some value 1", "some value 2"}),
            p2 + "is not one of 'some value 1', 'some value 2'"),
        // STRING, NOT_EQUAL_TO: displayString resolved from properties file
        Arguments.of(
            new StringNotEqualToWithDisplayStringSinBean(null, "a", "value.from.enum_names"),
            p2 + "is not 'some value'"),
        Arguments.of(
            new StringNotEqualToWithDisplayStringMulBean(null, "a",
                new String[]{"value.from.item_names.1", "value.from.item_names.2"}),
            p2 + "is not one of 'some value 1', 'some value 2'"),
        // PATTERN, EQUAL_TO
        Arguments.of(new PatternEqualToBean(null, "test"),
            p2 + "matches the pattern: .*test.*"),
        Arguments.of(new PatternEqualToWithDescNonResolvedBean(null, "test"),
            p2 + "matches the pattern: notExistBean.test"),
        Arguments.of(new PatternEqualToWithDescResolvedBean(null, "test"),
            p2 + "matches the pattern: alphanumeric, \".\", \"-\" and \"_\""),
        // a key of item_names is not resolved: description is not an item name
        Arguments.of(new PatternEqualToWithItemNameKeyDescBean(null, "test"),
            p2 + "matches the pattern: bean.test"),
        // PATTERN, NOT_EQUAL_TO
        Arguments.of(new PatternNotEqualToBean(null, "a"),
            p2 + "does not match the pattern: .*test.*"),
        Arguments.of(new PatternNotEqualToWithDescNonResolvedBean(null, "a"),
            p2 + "does not match the pattern: notExistBean.test"),
        Arguments.of(new PatternNotEqualToWithDescResolvedBean(null, "a"),
            p2 + "does not match the pattern: alphanumeric, \".\", \"-\" and \"_\""),
        // VALUE_OF_PROPERTY_PATH, EQUAL_TO: no displayString
        Arguments.of(new PropertyPathEqualToSinBean(null, "abc", "abc"), p2 + "is 'abc'"),
        // VALUE_OF_PROPERTY_PATH: the item name is shown when the item is set to hideValue()
        Arguments.of(new PropertyPathEqualToHiddenBean(null, "abc", "abc"),
            p2 + "is the same value as 'equal value'"),
        Arguments.of(new PropertyPathNotEqualToHiddenBean(null, "abc", "xyz"),
            p2 + "is not the same value as 'equal value'"),
        Arguments.of(new PropertyPathEqualToMulBean(null, "abc", new String[]{"abc", "def"}),
            p2 + "is one of 'abc', 'def'"),
        // VALUE_OF_PROPERTY_PATH, EQUAL_TO: displayString not in properties file
        Arguments.of(
            new PropertyPathEqualToWithDisplayStringSinBean(null, "abc", "abc", "some value"),
            p2 + "is 'some value'"),
        Arguments.of(
            new PropertyPathEqualToWithDisplayStringMulBean(null, "abc",
                new String[]{"abc", "def"}, new String[]{"some value 1", "some value 2"}),
            p2 + "is one of 'some value 1', 'some value 2'"),
        // VALUE_OF_PROPERTY_PATH, EQUAL_TO: displayString resolved from properties file
        Arguments.of(
            new PropertyPathEqualToWithDisplayStringSinBean(null, "abc", "abc",
                "value.from.enum_names"),
            p2 + "is 'some value'"),
        Arguments.of(
            new PropertyPathEqualToWithDisplayStringMulBean(null, "abc",
                new String[]{"abc", "def"},
                new String[]{"value.from.item_names.1", "value.from.item_names.2"}),
            p2 + "is one of 'some value 1', 'some value 2'"),
        // VALUE_OF_PROPERTY_PATH, NOT_EQUAL_TO: no displayString
        Arguments.of(new PropertyPathNotEqualToSinBean(null, "xyz", "abc"), p2 + "is not 'abc'"),
        Arguments.of(
            new PropertyPathNotEqualToMulBean(null, "xyz", new String[]{"abc", "def"}),
            p2 + "is not one of 'abc', 'def'"),
        // VALUE_OF_PROPERTY_PATH, NOT_EQUAL_TO: displayString not in properties file
        Arguments.of(
            new PropertyPathNotEqualToWithDisplayStringSinBean(null, "xyz", "abc", "some value"),
            p2 + "is not 'some value'"),
        Arguments.of(
            new PropertyPathNotEqualToWithDisplayStringMulBean(null, "xyz",
                new String[]{"abc", "def"}, new String[]{"some value 1", "some value 2"}),
            p2 + "is not one of 'some value 1', 'some value 2'"),
        // VALUE_OF_PROPERTY_PATH, NOT_EQUAL_TO: displayString resolved from properties file
        Arguments.of(
            new PropertyPathNotEqualToWithDisplayStringSinBean(null, "xyz", "abc",
                "value.from.enum_names"),
            p2 + "is not 'some value'"),
        Arguments.of(
            new PropertyPathNotEqualToWithDisplayStringMulBean(null, "xyz",
                new String[]{"abc", "def"},
                new String[]{"value.from.item_names.1", "value.from.item_names.2"}),
            p2 + "is not one of 'some value 1', 'some value 2'"),
        // NULL / NOT_NULL with EQUAL_TO / NOT_EQUAL_TO
        Arguments.of(new NullEqualToBean(null, null), p2 + "is null"),
        Arguments.of(new NullNotEqualToBean(null, "a"), p2 + "is not null"),
        Arguments.of(new NotNullEqualToBean(null, "a"), p2 + "is not null"),
        Arguments.of(new NotNullNotEqualToBean(null, null), p2 + "is null"),
        // oppositeWhenConditionNotSatisfied
        Arguments.of(new EmptyWhenConditionNotSatisfiedBean(null, null),
            p2 + "is empty, and empty when otherwise")
    );
  }

  @Test
  @DisplayName("locale with parentheses around item name wraps the name in quotes")
  public void messageUsesLocaleParentheses() {
    String msg = ExceptionUtil
        .getMessageList(validator.validate(new EmptyEqualToBean(null, null)), Locale.ITALIAN)
        .get(0);
    assertThat(msg).isEqualTo("non deve essere vuoto quando 'condition value' è vuoto");
  }

  // -------------------------------------------------------------------------
  // conditionPropertyPathItemName resolution when the annotated bean is nested
  // -------------------------------------------------------------------------

  @Test
  @DisplayName("class part of conditionPropertyPathItemName is the field name "
      + "the nested bean is reached through")
  public void conditionPropertyPathItemNameUsesFieldName() {
    String msg = ExceptionUtil
        .getMessageList(validator.validate(new WhenOuter()), Locale.ENGLISH).get(0);
    assertThat(msg).isEqualTo("needs to be not empty when 'condition field of inner' is selected");
  }

  @Test
  @DisplayName("class part of conditionPropertyPathItemName is @ItemNameKeyClass "
      + "placed at the field the nested bean is reached through")
  public void conditionPropertyPathItemNameUsesItemNameKeyClassAtField() {
    String msg = ExceptionUtil
        .getMessageList(validator.validate(new WhenOuterWithAnnotatedField()), Locale.ENGLISH)
        .get(0);
    assertThat(msg).isEqualTo("needs to be not empty when 'condition field' is selected");
  }

  @ItemNameKeyClass("whenOuterBean")
  private static class WhenOuter {
    @SuppressWarnings("unused")
    @Valid
    private WhenInner inner = new WhenInner();
  }

  @ItemNameKeyClass("whenOuterBean")
  private static class WhenOuterWithAnnotatedField {
    @SuppressWarnings("unused")
    @ItemNameKeyClass("whenInnerBean")
    @Valid
    private List<WhenInner> innerList = List.of(new WhenInner());
  }

  @ItemNameKeyClass("whenInnerBean")
  @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "conditionField",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class WhenInner {
    private String field = "";
    private boolean conditionField = true;
  }

  // -------------------------------------------------------------------------
  // Beans for the basic wiring check (9 validators × 1 case)
  // -------------------------------------------------------------------------

  @EmptyWhen(propertyPath = "field", conditionPropertyPath = "conditionField",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class EmptyWhenTest {
    private String field = "test";
    private boolean conditionField = true;
  }

  @NotEmptyWhen(propertyPath = "field", conditionPropertyPath = "conditionField",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotEmptyWhenTest {
    private String field = "";
    private boolean conditionField = true;
  }

  @TrueWhen(propertyPath = "field", conditionPropertyPath = "conditionField",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class TrueWhenTest {
    private Boolean field = false;
    private boolean conditionField = true;
  }

  @FalseWhen(propertyPath = "field", conditionPropertyPath = "conditionField",
      conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class FalseWhenTest {
    private Boolean field = true;
    private boolean conditionField = true;
  }

  @StringWhen(propertyPath = "field", string = {"expected"},
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenTest {
    private String field = "wrong";
    private boolean conditionField = true;
  }

  @NotStringWhen(propertyPath = "field", string = {"forbidden"},
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotStringWhenTest {
    private String field = "forbidden";
    private boolean conditionField = true;
  }

  @PatternWhen(propertyPath = "field", regexp = "\\d+",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class PatternWhenTest {
    private String field = "abc";
    private boolean conditionField = true;
  }

  @NotPatternWhen(propertyPath = "field", regexp = "\\d+",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotPatternWhenTest {
    private String field = "123";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("PatternWhenTest")
  @PatternWhen(propertyPath = "field", regexp = "\\d+", description = "digits only",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class PatternWhenWithDescTest {
    private String field = "abc";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("PatternWhenTest")
  @PatternWhen(propertyPath = "field", regexp = "\\d{3}",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class PatternWhenWithBracesTest {
    private String field = "abc";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("PatternWhenTest")
  @PatternWhen(propertyPath = "field", regexp = "\\d+", description = "embeddedParameter",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class PatternWhenWithResolvedDescTest {
    private String field = "abc";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("NotPatternWhenTest")
  @NotPatternWhen(propertyPath = "field", regexp = "\\d+", description = "digits only",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotPatternWhenWithDescTest {
    private String field = "123";
    private boolean conditionField = true;
  }

  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class ValueOfPropertyPathWhenTest {
    private String field = "abc";
    private String otherField = "xyz";
    private boolean conditionField = true;
  }

  // -------------------------------------------------------------------------
  // valueDescription of @ValueOfPropertyPathWhen / @NotValueOfPropertyPathWhen
  // -------------------------------------------------------------------------

  @ParameterizedTest(name = "{1}")
  @MethodSource("valueDescriptionAndExpectedMessage")
  @DisplayName("the value of valuePropertyPath is shown in the message")
  void valueDescriptionTest(Object bean, String expectedMessage) {
    assertThat(getMessage(bean)).isEqualTo(expectedMessage);
  }

  static Stream<@NonNull Arguments> valueDescriptionAndExpectedMessage() {
    String postfix = " when 'condition field' is selected";
    return Stream.of(
        // the value itself
        Arguments.of(new ValueOfPropertyPathWhenTest(), "needs to be 'xyz'" + postfix),
        Arguments.of(new NotValueOfPropertyPathWhenTest(),
            "needs to be other than 'abc'" + postfix),
        // multiple values
        Arguments.of(new ValueOfMultipleTest(), "needs to be one of 'x', 'y'" + postfix),
        // valueDisplayStringPropertyPath, resolved from the properties files
        Arguments.of(new ValueOfDisplayStringTest(), "needs to be 'some value 1'" + postfix),
        // hideValue(): the item name is shown instead of the value
        Arguments.of(new ValueOfHiddenTest(),
            "needs to be the same value as 'other field'" + postfix),
        Arguments.of(new NotValueOfHiddenTest(),
            "needs to be a different value from 'other field'" + postfix),
        // oppositeWhenConditionNotSatisfied
        Arguments.of(new ValueOfOppositeTest(),
            "needs to be 'abc' when 'condition field' is selected"
                + ", and a different value when otherwise"),
        // the values of string of @StringWhen / @NotStringWhen
        Arguments.of(new StringWhenMultipleTest(),
            "needs to be one of 'A', 'B'" + postfix),
        Arguments.of(new NotStringWhenMultipleTest(),
            "needs to be other than one of 'A', 'B'" + postfix),
        Arguments.of(new StringWhenDisplayStringTest(),
            "needs to be one of 'some value 1', 'some value 2'" + postfix),
        Arguments.of(new StringWhenOneDisplayStringTest(),
            "needs to be 'some value'" + postfix),
        Arguments.of(new StringWhenOppositeTest(),
            "needs to be 'A' when 'condition field' is selected"
                + ", and a different value when otherwise"));
  }

  @Test
  @DisplayName("the values of string of @StringWhen / @NotStringWhen are shown in Japanese")
  void stringWhenInJapaneseTest() {
    assertThat(ExceptionUtil.getMessageList(validator.validate(new StringWhenMultipleTest()),
        Locale.JAPANESE).get(0)).endsWith("場合は「A」、「B」のいずれかにしてください");
    assertThat(ExceptionUtil.getMessageList(validator.validate(new NotStringWhenMultipleTest()),
        Locale.JAPANESE).get(0)).endsWith("場合は「A」、「B」のいずれか以外にしてください");
  }

  @Test
  @DisplayName("throws when the number of display strings of @StringWhen does not match")
  void stringWhenNumberOfDisplayStringsMismatch() {
    assertThatThrownBy(() -> getMessage(new StringWhenDisplayStringMismatchTest()))
        .hasStackTraceContaining("The number of the display strings in 'fieldLabels' (3)"
            + " must be 1 or the same as the number of the values (2).");
  }

  @ItemNameKeyClass("StringWhenTest")
  @StringWhen(propertyPath = "field", string = {"A", "B"},
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenMultipleTest {
    private String field = "C";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("NotStringWhenTest")
  @NotStringWhen(propertyPath = "field", string = {"A", "B"},
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotStringWhenMultipleTest {
    private String field = "A";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("StringWhenTest")
  @StringWhen(propertyPath = "field", string = {"1", "2"},
      valueDisplayStringPropertyPath = "fieldLabels",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenDisplayStringTest {
    private String field = "3";
    private String[] fieldLabels = {"value.from.item_names.1", "value.from.item_names.2"};
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("StringWhenTest")
  @StringWhen(propertyPath = "field", string = {"8", "9"},
      valueDisplayStringPropertyPath = "fieldLabel",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenOneDisplayStringTest {
    private String field = "3";
    private String fieldLabel = "value.from.enum_names";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("StringWhenTest")
  @StringWhen(propertyPath = "field", string = {"1", "2"},
      valueDisplayStringPropertyPath = "fieldLabels",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenDisplayStringMismatchTest {
    private String field = "3";
    private String[] fieldLabels = {"a", "b", "c"};
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("StringWhenTest")
  @StringWhen(propertyPath = "field", string = {"A"}, oppositeWhenConditionNotSatisfied = true,
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class StringWhenOppositeTest {
    private String field = "C";
    private boolean conditionField = true;
  }

  @Test
  @DisplayName("one display string can summarize all the condition values")
  void oneDisplayStringForAllValues() {
    assertThat(getMessage(new StringEqualToWithDisplayStringMulBean(null, "test1",
        new String[]{"some value"}))).endsWith("is 'some value'");
    assertThat(getMessage(new PropertyPathEqualToWithDisplayStringMulBean(null, "abc",
        new String[]{"abc", "def"}, new String[]{"some value"}))).endsWith("is 'some value'");
  }

  @Test
  @DisplayName("throws when the number of display strings does not match the values")
  void numberOfDisplayStringsMismatch() {
    String msg = "The number of the display strings in 'condEqualDisplay' (3) must be 1 "
        + "or the same as the number of the values (2).";
    assertThatThrownBy(() -> getMessage(new StringEqualToWithDisplayStringMulBean(null,
        "test1", new String[]{"a", "b", "c"}))).hasStackTraceContaining(msg);
    assertThatThrownBy(() -> getMessage(new PropertyPathEqualToWithDisplayStringMulBean(null,
        "abc", new String[]{"abc", "def"}, new String[]{"a", "b", "c"})))
        .hasStackTraceContaining(msg);
    assertThatThrownBy(() -> getMessage(new ValueOfDisplayStringMismatchTest()))
        .hasStackTraceContaining("The number of the display strings in 'otherFieldLabel' (2)"
            + " must be 1 or the same as the number of the values (1).");
  }

  @Test
  @DisplayName("the item name of a hidden item is shown in Japanese")
  void valueDescriptionInJapaneseTest() {
    assertThat(ExceptionUtil.getMessageList(validator.validate(new ValueOfHiddenTest()),
        Locale.JAPANESE).get(0)).endsWith("と同じ値にしてください");
    assertThat(ExceptionUtil.getMessageList(validator.validate(new NotValueOfHiddenTest()),
        Locale.JAPANESE).get(0)).endsWith("と異なる値にしてください");
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @NotValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class NotValueOfPropertyPathWhenTest {
    private String field = "abc";
    private String otherField = "abc";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class ValueOfMultipleTest {
    private String field = "abc";
    private String[] otherField = {"x", "y"};
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      valueDisplayStringPropertyPath = "otherFieldLabel",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class ValueOfDisplayStringMismatchTest {
    private String field = "abc";
    private String otherField = "1";
    private String[] otherFieldLabel = {"a", "b"};
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      valueDisplayStringPropertyPath = "otherFieldLabel",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  private static class ValueOfDisplayStringTest {
    private String field = "abc";
    private String otherField = "1";
    private String otherFieldLabel = "value.from.item_names.1";
    private boolean conditionField = true;
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  public static class ValueOfHiddenTest implements ItemContainer {
    private String field = "abc";
    private String otherField = "secret";
    private boolean conditionField = true;

    @Override
    public Item[] customizedItems() {
      return new Item[] {new Item("otherField").hideValue()};
    }
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @NotValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true)
  @SuppressWarnings("unused")
  public static class NotValueOfHiddenTest implements ItemContainer {
    private String field = "secret";
    private String otherField = "secret";
    private boolean conditionField = true;

    @Override
    public Item[] customizedItems() {
      return new Item[] {new Item("otherField").hideValue()};
    }
  }

  @ItemNameKeyClass("ValueOfPropertyPathWhenTest")
  @ValueOfPropertyPathWhen(propertyPath = "field", valuePropertyPath = "otherField",
      conditionPropertyPath = "conditionField", conditionValueBoolean = true,
      oppositeWhenConditionNotSatisfied = true)
  @SuppressWarnings("unused")
  private static class ValueOfOppositeTest {
    private String field = "abc";
    private String otherField = "abc";
    private boolean conditionField = false;
  }

  // -------------------------------------------------------------------------
  // Beans for ConditionValue × ConditionOperator combinations
  // -------------------------------------------------------------------------

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.EMPTY)
  public static record EmptyEqualToBean(@Nullable String value, @Nullable String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueState = ConditionValueState.EMPTY)
  public static record EmptyNotEqualToBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.NOT_EMPTY)
  public static record NotEmptyEqualToBean(@Nullable String value, @Nullable String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValueState = ConditionValueState.NOT_EMPTY)
  public static record NotEmptyNotEqualToBean(@Nullable String value,
      @Nullable String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueBoolean = true)
  public static record TrueEqualToBean(@Nullable String value, boolean condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueBoolean = true)
  public static record TrueNotEqualToBean(@Nullable String value, Boolean condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueBoolean = false)
  public static record FalseEqualToBean(@Nullable String value, boolean condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueBoolean = false)
  public static record FalseNotEqualToBean(@Nullable String value, Boolean condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueString = {"test"})
  public static record StringEqualToSinBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueString = {"test1", "test2"})
  public static record StringEqualToMulBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueString = {EclibValidationConstants.VALIDATOR_PARAMETER_NULL, "test1"})
  public static record StringEqualToMulWithNullBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueString = {"test"},
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record StringEqualToWithDisplayStringSinBean(@Nullable String value,
      String condValue, String condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueString = {"test1", "test2"},
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record StringEqualToWithDisplayStringMulBean(@Nullable String value,
      String condValue, String[] condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueString = {"test"})
  public static record StringNotEqualToSinBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueString = {"test1", "test2"})
  public static record StringNotEqualToMulBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueString = {"test"},
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record StringNotEqualToWithDisplayStringSinBean(@Nullable String value,
      String condValue, String condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueString = {"test1", "test2"},
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record StringNotEqualToWithDisplayStringMulBean(@Nullable String value,
      String condValue, String[] condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePatternRegexp = ".*test.*")
  public static record PatternEqualToBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePatternRegexp = ".*test.*",
      conditionValuePatternDescription = "notExistBean.test")
  public static record PatternEqualToWithDescNonResolvedBean(@Nullable String value,
      String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePatternRegexp = ".*test.*",
      conditionValuePatternDescription = "embeddedParameter")
  public static record PatternEqualToWithDescResolvedBean(@Nullable String value,
      String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePatternRegexp = ".*test.*",
      conditionValuePatternDescription = "bean.test")
  public static record PatternEqualToWithItemNameKeyDescBean(@Nullable String value,
      String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValuePatternRegexp = ".*test.*")
  public static record PatternNotEqualToBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValuePatternRegexp = ".*test.*",
      conditionValuePatternDescription = "notExistBean.test")
  public static record PatternNotEqualToWithDescNonResolvedBean(@Nullable String value,
      String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValuePatternRegexp = ".*test.*",
      conditionValuePatternDescription = "embeddedParameter")
  public static record PatternNotEqualToWithDescResolvedBean(@Nullable String value,
      String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathEqualToSinBean(@Nullable String value, String condValue,
      String condEqual) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathEqualToHiddenBean(@Nullable String value, String condValue,
      String condEqual) implements ItemContainer {
    @Override
    public Item[] customizedItems() {
      return new Item[] {new Item("condEqual").hideValue()};
    }
  }

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathNotEqualToHiddenBean(@Nullable String value,
      String condValue, String condEqual) implements ItemContainer {
    @Override
    public Item[] customizedItems() {
      return new Item[] {new Item("condEqual").hideValue()};
    }
  }

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathEqualToMulBean(@Nullable String value, String condValue,
      String[] condEqual) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePropertyPath = "condEqual",
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record PropertyPathEqualToWithDisplayStringSinBean(@Nullable String value,
      String condValue, String condEqual, String condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValuePropertyPath = "condEqual",
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record PropertyPathEqualToWithDisplayStringMulBean(@Nullable String value,
      String condValue, String[] condEqual, String[] condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathNotEqualToSinBean(@Nullable String value, String condValue,
      String condEqual) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValuePropertyPath = "condEqual")
  public static record PropertyPathNotEqualToMulBean(@Nullable String value, String condValue,
      String[] condEqual) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValuePropertyPath = "condEqual",
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record PropertyPathNotEqualToWithDisplayStringSinBean(@Nullable String value,
      String condValue, String condEqual, String condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO,
      conditionValuePropertyPath = "condEqual",
      conditionValueDisplayStringPropertyPath = "condEqualDisplay")
  public static record PropertyPathNotEqualToWithDisplayStringMulBean(@Nullable String value,
      String condValue, String[] condEqual, String[] condEqualDisplay) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.NULL)
  public static record NullEqualToBean(@Nullable String value, @Nullable String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueState = ConditionValueState.NULL)
  public static record NullNotEqualToBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.NOT_NULL)
  public static record NotNullEqualToBean(@Nullable String value, String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionOperator = ConditionOperator.NOT_EQUAL_TO, conditionValueState = ConditionValueState.NOT_NULL)
  public static record NotNullNotEqualToBean(@Nullable String value, @Nullable String condValue) {}

  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.EMPTY, oppositeWhenConditionNotSatisfied = true)
  public static record EmptyWhenConditionNotSatisfiedBean(@Nullable String value,
      @Nullable String condValue) {}

  // conditionValue omitted, inferred as TRUE from conditionValueBoolean.
  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueBoolean = true)
  public static record InferredTrueBean(@Nullable String value, boolean condValue) {}

  // conditionValue omitted, inferred as EMPTY from conditionValueState.
  @ItemNameKeyClass("NotEmptyWhenTest")
  @NotEmptyWhen(propertyPath = "value", conditionPropertyPath = "condValue",
      conditionValueState = ConditionValueState.EMPTY)
  public static record InferredStateEmptyBean(@Nullable String value,
      @Nullable String condValue) {}
}
