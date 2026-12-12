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
package jp.ecuacion.lib.validation.constraints.internal;

import jakarta.validation.ConstraintViolation;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import jp.ecuacion.lib.core.item.Item;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ValidatorMessageParameterCreator;
import jp.ecuacion.lib.core.util.ItemUtil;
import jp.ecuacion.lib.core.util.MessageUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.core.util.PropertyPathUtil;
import jp.ecuacion.lib.core.util.StringUtil;
import jp.ecuacion.lib.validation.constant.EclibValidationConstants;
import jp.ecuacion.lib.validation.constraints.Condition;
import jp.ecuacion.lib.validation.constraints.ConditionRange;
import jp.ecuacion.lib.validation.constraints.enums.ConditionOperator;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValue;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValueState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class ValidateWhenValidatorMessageParameterCreator
    implements ValidatorMessageParameterCreator {

  private static final String COMMON_MESSAGE_PREFIX =
      "jp.ecuacion.lib.validation.constraints.ValidateWhen";

  @Override
  public Map<@NonNull String, @Nullable Object> create(ConstraintViolation<?> cv,
      Map<@NonNull String, @Nullable Object> paramMap) {
    Map<@NonNull String, @Nullable Object> result = new HashMap<>();

    List<@NonNull ConditionAttributes> conditionList = getConditionAttributesList(paramMap);

    // conditionPropertyPathItemName and displayStringOfConditionValue describe the first
    // condition only. They are kept for message templates which were written before
    // conditionDescription was introduced.
    ConditionAttributes firstCondition = conditionList.get(0);
    result.put(ValidateWhenValidator.CONDITION_PROPERTY_PATH_ITEM_NAME,
        conditionItemName(cv, firstCondition));
    result.put(ValidateWhenValidator.DISPLAY_STRING_OF_CONDITION_VALUE,
        displayStringOfConditionValue(cv, firstCondition, false));

    // conditionDescription describes all the conditions joined by the conjunction.
    // Conditions other than the last one use the conjunctive form of their message part
    // since some languages (like Japanese) need a different form before the conjunction.
    Object conditionDescription = null;
    for (int i = 0; i < conditionList.size(); i++) {
      ConditionAttributes condition = conditionList.get(i);
      boolean isConjunctive = i < conditionList.size() - 1;
      Arg clause = Arg.message(COMMON_MESSAGE_PREFIX + ".messagePart.condition",
          conditionItemName(cv, condition),
          displayStringOfConditionValue(cv, condition, isConjunctive));

      conditionDescription = conditionDescription == null ? clause
          : Arg.message(COMMON_MESSAGE_PREFIX + ".messagePart.conditionConjunction",
              conditionDescription, clause);
    }
    result.put(ValidateWhenValidator.CONDITION_DESCRIPTION, conditionDescription);

    // oppositeWhenConditionNotSatisfied
    // (message parameter: oppositeWhenConditionNotSatisfiedDescription)
    boolean bl = Boolean.TRUE.equals(paramMap.get("oppositeWhenConditionNotSatisfied"));

    String paramKey = ValidateWhenValidator.OPPOSITE_WHEN_CONDITION_NOT_SATISFIED + "Description";
    if (bl) {
      result.put(paramKey,
          Arg.message(paramMap.get("annotation") + ".messagePart."
              + ValidateWhenValidator.OPPOSITE_WHEN_CONDITION_NOT_SATISFIED));
    } else {
      result.put(paramKey, "");
    }

    return result;
  }

  /**
   * Obtains conditions from {@code conditions} if it is set,
   *     or from {@code conditionPropertyPath} and other {@code condition*} parameters otherwise.
   *
   * <p>paramMap carries the raw annotation attributes, not the validator's resolved field,
   *     so the condition value is resolved the same way {@link ValidateWhenValidator#initialize}
   *     does.</p>
   */
  private List<@NonNull ConditionAttributes> getConditionAttributesList(
      Map<@NonNull String, @Nullable Object> paramMap) {
    Condition[] conditions = (Condition[]) paramMap.get(ValidateWhenValidator.CONDITIONS);

    if (conditions != null && conditions.length > 0) {
      return Arrays.stream(conditions)
          .map(c -> new ConditionAttributes(c.propertyPath(),
              ValidateWhenValidator.resolveConditionValue(c.valueString(),
                  c.valuePatternRegexp(), c.valuePropertyPath(), c.valueBoolean(),
                  c.valueState(), c.valueRange()),
              c.operator(), List.of(c.valueString()), c.valuePatternRegexp(),
              c.valuePatternDescription(), c.valuePropertyPath(),
              c.valueDisplayStringPropertyPath(), List.of(c.valueRange())))
          .toList();
    }

    String[] conditionValueString = (String[]) Objects
        .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_VALUE_STRING));
    String conditionValuePatternRegexp =
        (String) Objects.requireNonNull(paramMap.get("conditionValuePatternRegexp"));
    String conditionValuePropertyPath = (String) Objects
        .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_VALUE_PROPERTY_PATH));
    ConditionRange[] conditionValueRange = (ConditionRange[]) Objects
        .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_VALUE_RANGE));
    ConditionValue conditionValue = ValidateWhenValidator.resolveConditionValue(
        conditionValueString, conditionValuePatternRegexp, conditionValuePropertyPath,
        (boolean[]) Objects
            .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_VALUE_BOOLEAN)),
        (ConditionValueState) Objects
            .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_VALUE_STATE)),
        conditionValueRange);

    String conditionValueDisplayStringPropertyPath = (String) Objects.requireNonNull(paramMap
        .get(ValidateWhenValidator.CONDITION_VALUE_PROPERTY_PATH_DISPLAY_STRING_PROPERTY_PATH));

    return List.of(new ConditionAttributes(
        (String) Objects
            .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_PROPERTY_PATH)),
        conditionValue,
        (ConditionOperator) Objects
            .requireNonNull(paramMap.get(ValidateWhenValidator.CONDITION_OPERATOR)),
        List.of(conditionValueString), conditionValuePatternRegexp,
        (String) Objects.requireNonNull(paramMap.get("conditionValuePatternDescription")),
        conditionValuePropertyPath, conditionValueDisplayStringPropertyPath,
        List.of(conditionValueRange)));
  }

  private ItemNameParam conditionItemName(ConstraintViolation<?> cv,
      ConditionAttributes condition) {
    // Resolve it in the same way as propertyPath so that the itemNameKey is obtained
    // by the same rule (like @ItemNameKeyClass placed at the field the bean is reached through).
    Item item = ItemUtil.resolveItem(cv, condition.propertyPath());
    return new ItemNameParam(List.of(item), cv.getRootBean());
  }

  private Arg displayStringOfConditionValue(ConstraintViolation<?> cv,
      ConditionAttributes condition, boolean isConjunctive) {
    ConditionValue conditionPtn = condition.conditionValue();
    Object displayStringOfConditionValueArg = "";
    // The item name of conditionValuePropertyPath is shown instead of its value
    // when the item is set to hideValue().
    boolean showsItemName = false;

    switch (conditionPtn) {
      case VALUE_OF_PROPERTY_PATH -> {
        if (isValueHidden(cv, condition.valuePropertyPath())) {
          showsItemName = true;
          displayStringOfConditionValueArg = itemNameParam(cv, condition.valuePropertyPath());

        } else {
          Object values =
              PropertyPathUtil.getValue(cv.getLeafBean(), condition.valuePropertyPath());
          displayStringOfConditionValueArg =
              displayStringOfValues(cv, condition.valueDisplayStringPropertyPath(), values);
        }
      }
      case STRING -> {
        // VALIDATOR_PARAMETER_NULL means null, so it's shown in the same way as a null value of
        // conditionValuePropertyPath, not as "[null]". It's kept as a value (not removed)
        // so that the number of the values matches that of the display strings.
        List<@Nullable Object> values = new ArrayList<>();
        for (String v : condition.valueString()) {
          values.add(EclibValidationConstants.VALIDATOR_PARAMETER_NULL.equals(v) ? null : v);
        }
        displayStringOfConditionValueArg = displayStringOfValues(cv,
            condition.valueDisplayStringPropertyPath(), values.toArray());
      }
      case PATTERN -> {
        // Resolved from ValidationMessagesPatternDescriptions in the same way as
        // description of @PatternWithDescription.
        String description = condition.valuePatternDescription();
        displayStringOfConditionValueArg = PatternDescriptionParameter.of(
            condition.valuePatternRegexp(),
            description.equals(EclibValidationConstants.VALIDATOR_PARAMETER_NULL) ? ""
                : description);
      }
      case RANGE -> {
        displayStringOfConditionValueArg = rangeDescription(condition.valueRange().get(0),
            PropertyPathUtil.getValue(cv.getLeafBean(), condition.propertyPath()));
      }
      default -> {
        // The other conditions have no value to show.
      }
    }

    String propKey = COMMON_MESSAGE_PREFIX + ".messagePart."
        + StringUtil.getLowerCamelFromSnake(conditionPtn.toString()) + "."
        + (showsItemName ? "itemName." : "")
        + StringUtil.getLowerCamelFromSnake(condition.operator().toString())
        + (isConjunctive ? ".conjunctive" : "");
    return Arg.message(propKey, displayStringOfConditionValueArg);
  }

  /**
   * Returns the message parameter which describes the range of {@code @ConditionRange},
   *     like "greater than or equal to 18 and less than 65".
   *
   * <p>Whether the range is of numbers or of dates is decided by the bounds, since the value
   *     of the condition field may be {@code null}: the parts for numbers are used when
   *     the bounds can be read as numbers. {@code "now"} (with or without an amount) is shown
   *     as the date and time it means, obtained from the system clock; it is shown as a date
   *     when the value of the condition field is {@code null} or a {@code LocalDate}.
   *     When both bounds are specified, they are joined
   *     with the message part {@code minAndMax}.</p>
   */
  private Arg rangeDescription(ConditionRange range, @Nullable Object valueOfCondition) {
    boolean isNumber = NumberRange.isNumberRange(range.min(), range.max());
    String prefix =
        COMMON_MESSAGE_PREFIX + ".messagePart.range." + (isNumber ? "number." : "date.");
    // "now" (with or without an amount) is shown as the date and time it means, and
    // date-times are shown with a space instead of "T", like the bounds of @DateRangeWhen.
    Clock clock = Clock.system(ZoneId.systemDefault());
    String min = isNumber || range.min().isEmpty() ? range.min()
        : DateRange.displayString(range.min(), valueOfCondition, clock, null);
    String max = isNumber || range.max().isEmpty() ? range.max()
        : DateRange.displayString(range.max(), valueOfCondition, clock, null);

    Arg minArg =
        Arg.message(prefix + "min." + (range.minInclusive() ? "inclusive" : "exclusive"), min);
    Arg maxArg =
        Arg.message(prefix + "max." + (range.maxInclusive() ? "inclusive" : "exclusive"), max);

    return range.min().isEmpty() ? maxArg
        : range.max().isEmpty() ? minArg : Arg.message(prefix + "minAndMax", minArg, maxArg);
  }

  /**
   * Returns the message parameter which describes the value of {@code valuePropertyPath}
   *     of {@code @ValueOfPropertyPathWhen} / {@code @NotValueOfPropertyPathWhen}.
   *
   * <p>The value is shown in the same way as {@code conditionValuePropertyPath}:
   *     the value of {@code valueDisplayStringPropertyPath} is shown instead when it is specified,
   *     and the item name is shown instead when the item is set to {@code hideValue()}.</p>
   *
   * @param cv ConstraintViolation
   * @param paramMap the attributes of the annotation
   * @return the message parameter
   */
  protected Arg valueDescription(ConstraintViolation<?> cv,
      Map<@NonNull String, @Nullable Object> paramMap) {
    String annotation = (String) Objects.requireNonNull(paramMap.get("annotation"));
    String valuePropertyPath = (String) Objects.requireNonNull(paramMap.get("valuePropertyPath"));

    if (isValueHidden(cv, valuePropertyPath)) {
      return Arg.message(annotation + ".messagePart.value.itemName",
          itemNameParam(cv, valuePropertyPath));
    }

    return valueDescription(cv, paramMap,
        PropertyPathUtil.getValue(cv.getLeafBean(), valuePropertyPath));
  }

  /**
   * Returns the message parameter which describes {@code values}, the values
   *     the validated field is compared with, like the values of {@code string}
   *     of {@code @StringWhen} / {@code @NotStringWhen}.
   *
   * <p>The values are shown in the same way as {@code conditionValueString}:
   *     the value of {@code valueDisplayStringPropertyPath} is shown instead
   *     when it is specified.</p>
   *
   * @param cv ConstraintViolation
   * @param paramMap the attributes of the annotation
   * @param values the values, an array or a single value
   * @return the message parameter
   */
  protected Arg valueDescription(ConstraintViolation<?> cv,
      Map<@NonNull String, @Nullable Object> paramMap, @Nullable Object values) {
    String annotation = (String) Objects.requireNonNull(paramMap.get("annotation"));
    String displayStringPp =
        (String) Objects.requireNonNull(paramMap.get("valueDisplayStringPropertyPath"));
    return Arg.message(annotation + ".messagePart.value",
        displayStringOfValues(cv, displayStringPp, values));
  }

  private boolean isValueHidden(ConstraintViolation<?> cv, String propertyPath) {
    return !ItemUtil.resolveItem(cv, propertyPath).getShowsValue();
  }

  private ItemNameParam itemNameParam(ConstraintViolation<?> cv, String propertyPath) {
    return new ItemNameParam(List.of(ItemUtil.resolveItem(cv, propertyPath)), cv.getRootBean());
  }

  /**
   * Returns the display string of {@code values}, or of the value of
   *     {@code displayStringPropertyPath} when it is not empty.
   *
   * <p>{@code null} values are shown as empty strings.</p>
   *
   * <p>The number of the display strings must be the same as the number of {@code values}
   *     (one display string for each value, in the same order) or 1 (one display string
   *     for all the values). Otherwise an exception is thrown, since it is a misconfiguration.
   *     The order cannot be checked.</p>
   */
  private Arg displayStringOfValues(ConstraintViolation<?> cv, String displayStringPp,
      @Nullable Object values) {
    Object displayStringObj = displayStringPp.isEmpty() ? values
        : PropertyPathUtil.getValue(cv.getLeafBean(), displayStringPp);

    List<@NonNull String> displayStringList = toStringList(displayStringObj);

    if (!displayStringPp.isEmpty()) {
      int numOfValues = toStringList(values).size();
      if (displayStringList.size() != 1 && displayStringList.size() != numOfValues) {
        throw new RuntimeException("The number of the display strings in '" + displayStringPp
            + "' (" + displayStringList.size() + ") must be 1 or the same as the number of "
            + "the values (" + numOfValues + ").");
      }
    }

    Arg valueArg = displayStringPp.isEmpty()
        ? MessageUtil.formatValues(displayStringList.toArray(String[]::new))
        : MessageUtil.formatValuesWithResolution(displayStringList.toArray(String[]::new));

    return displayStringList.size() > 1
        ? Arg.message(COMMON_MESSAGE_PREFIX + ".messagePart.string.multiple", valueArg)
        : valueArg;
  }

  private static List<@NonNull String> toStringList(@Nullable Object obj) {
    return obj instanceof Object[] arr
        ? Arrays.stream(arr).map(v -> v == null ? "" : v.toString()).toList()
        : List.of(obj == null ? "" : obj.toString());
  }

  /**
   * Holds the attributes of one condition, obtained either from {@link Condition}
   *     or from the {@code condition*} parameters of the annotation.
   */
  private record ConditionAttributes(String propertyPath, ConditionValue conditionValue,
      ConditionOperator operator, List<@NonNull String> valueString, String valuePatternRegexp,
      String valuePatternDescription, String valuePropertyPath,
      String valueDisplayStringPropertyPath, List<@NonNull ConditionRange> valueRange) {
  }
}
