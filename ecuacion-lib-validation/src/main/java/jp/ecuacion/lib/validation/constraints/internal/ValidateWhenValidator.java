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

import static jp.ecuacion.lib.validation.constraints.enums.ConditionOperator.EQUAL_TO;
import static jp.ecuacion.lib.validation.constraints.enums.ConditionOperator.NOT_EQUAL_TO;
import static jp.ecuacion.lib.validation.constraints.enums.ConditionValue.NULL;
import static jp.ecuacion.lib.validation.constraints.enums.ConditionValue.TRUE;

import jakarta.validation.ConstraintValidatorContext;
import java.lang.annotation.Annotation;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ClassValidator;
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

public abstract class ValidateWhenValidator<A extends Annotation, T> extends ClassValidator<A, T> {
  // Put anything to avoid null error. Replaced in initialize().
  private List<@NonNull ConditionEvaluator> conditionEvaluators = List.of();
  protected boolean oppositeWhenConditionNotSatisfied;

  public static final String CONDITION_PROPERTY_PATH = "conditionPropertyPath";
  public static final String CONDITION_PROPERTY_PATH_ITEM_NAME_KEY =
      "conditionPropertyPathItemNameKey";
  public static final String CONDITION_PROPERTY_PATH_ITEM_NAME = "conditionPropertyPathItemName";
  public static final String CONDITION_OPERATOR = "conditionOperator";
  public static final String CONDITION_VALUE_STRING = "conditionValueString";
  public static final String CONDITION_VALUE_PROPERTY_PATH = "conditionValuePropertyPath";
  public static final String CONDITION_VALUE_BOOLEAN = "conditionValueBoolean";
  public static final String CONDITION_VALUE_STATE = "conditionValueState";
  public static final String CONDITION_VALUE_RANGE = "conditionValueRange";
  public static final String CONDITIONS = "conditions";
  public static final String CONDITION_DESCRIPTION = "conditionDescription";

  public static final String DISPLAY_STRING_OF_CONDITION_VALUE = "displayStringOfConditionValue";
  public static final String CONDITION_VALUE_PROPERTY_PATH_DISPLAY_STRING_PROPERTY_PATH =
      "conditionValueDisplayStringPropertyPath";
  // Used as the name of the message parameter "{oppositeWhenConditionNotSatisfiedDescription}"
  // and in the message keys "*.messagePart.oppositeWhenConditionNotSatisfied".
  public static final String OPPOSITE_WHEN_CONDITION_NOT_SATISFIED =
      "oppositeWhenConditionNotSatisfied";

  /**
   * Initializes the validator.
   *
   * <p>The condition is specified either by {@code conditionPropertyPath} and the other
   *     {@code condition*} arguments (single condition), or by {@code conditions}
   *     (one or more conditions, all of which must be satisfied). Specifying both,
   *     or neither, is an error.</p>
   */
  public void initialize(String message, String[] propertyPath, String conditionPropertyPath,
      ConditionOperator conditionOperator, String[] conditionValueString,
      String conditionValuePattern, String conditionValuePropertyPath,
      boolean[] conditionValueBoolean, ConditionValueState conditionValueState,
      ConditionRange[] conditionValueRange, Condition[] conditions,
      boolean oppositeWhenConditionNotSatisfied) {
    super.initialize(message, propertyPath);

    boolean singleConditionSet = !conditionPropertyPath.isEmpty() || conditionOperator != EQUAL_TO
        || isConditionValueStringSet(conditionValueString)
        || !conditionValuePattern.isEmpty() || !conditionValuePropertyPath.isEmpty()
        || conditionValueBoolean.length > 0
        || conditionValueState != ConditionValueState.UNSPECIFIED
        || conditionValueRange.length > 0;

    if (conditions.length > 0) {
      if (singleConditionSet) {
        throw new RuntimeException("You cannot set 'conditionPropertyPath' or other "
            + "'condition*' parameters when 'conditions' is set.");
      }

      this.conditionEvaluators = Arrays.stream(conditions)
          .map(c -> new ConditionEvaluator(c.propertyPath(), c.operator(), c.valueString(),
              c.valuePatternRegexp(), c.valuePropertyPath(), c.valueBoolean(), c.valueState(),
              c.valueRange()))
          .toList();

    } else {
      if (conditionPropertyPath.isEmpty()) {
        throw new RuntimeException(
            "Either 'conditionPropertyPath' or 'conditions' must be set.");
      }

      this.conditionEvaluators = List.of(new ConditionEvaluator(conditionPropertyPath,
          conditionOperator, conditionValueString, conditionValuePattern,
          conditionValuePropertyPath, conditionValueBoolean, conditionValueState,
          conditionValueRange));
    }

    this.oppositeWhenConditionNotSatisfied = oppositeWhenConditionNotSatisfied;
  }

  /**
   * Resolves the effective {@code ConditionValue} from whichever of
   * {@code conditionValueString} / {@code conditionValuePatternRegexp} /
   * {@code conditionValuePropertyPath} / {@code conditionValueBoolean} /
   * {@code conditionValueState} / {@code conditionValueRange} is set.
   *
   * <p>Also used by {@link ValidateWhenValidatorMessageParameterCreator} so that error messages
   *     reflect the same resolution, since {@code ConstraintViolation} attributes carry the
   *     raw annotation values rather than this validator's resolved field.</p>
   *
   * @param conditionValueString the raw {@code conditionValueString} annotation element
   * @param conditionValuePatternRegexp the raw {@code conditionValuePatternRegexp} annotation
   *     element
   * @param conditionValuePropertyPath the raw {@code conditionValuePropertyPath} annotation
   *     element
   * @param conditionValueBoolean the raw {@code conditionValueBoolean} annotation element
   * @param conditionValueState the raw {@code conditionValueState} annotation element
   * @param conditionValueRange the raw {@code conditionValueRange} annotation element
   * @return the resolved, concrete {@code ConditionValue}
   */
  public static ConditionValue resolveConditionValue(String[] conditionValueString,
      String conditionValuePatternRegexp, String conditionValuePropertyPath,
      boolean[] conditionValueBoolean, ConditionValueState conditionValueState,
      ConditionRange[] conditionValueRange) {
    boolean stringSet = isConditionValueStringSet(conditionValueString);
    boolean patternSet = !conditionValuePatternRegexp.isEmpty();
    boolean propertyPathSet = !conditionValuePropertyPath.isEmpty();
    boolean booleanSet = conditionValueBoolean.length > 0;
    boolean stateSet = conditionValueState != ConditionValueState.UNSPECIFIED;
    boolean rangeSet = conditionValueRange.length > 0;

    int numSet = (stringSet ? 1 : 0) + (patternSet ? 1 : 0) + (propertyPathSet ? 1 : 0)
        + (booleanSet ? 1 : 0) + (stateSet ? 1 : 0) + (rangeSet ? 1 : 0);

    if (numSet > 1) {
      throw new RuntimeException(
          "You cannot set more than one of 'conditionValueString', "
              + "'conditionValuePatternRegexp', 'conditionValuePropertyPath', "
              + "'conditionValueBoolean', 'conditionValueState' and 'conditionValueRange' "
              + "at the same time.");
    }

    if (numSet == 0) {
      throw new RuntimeException(
          "One of 'conditionValueString', 'conditionValuePatternRegexp', "
              + "'conditionValuePropertyPath', 'conditionValueBoolean', "
              + "'conditionValueState' and 'conditionValueRange' must be set.");
    }

    if (conditionValueBoolean.length > 1) {
      // The datatype is an array only to express "unset". Two or more values are rejected
      // instead of silently using the first one. ({true, false} would mean "not null",
      // which is expressed by conditionValueState = NOT_NULL.)
      throw new RuntimeException("'conditionValueBoolean' cannot have two or more values. "
          + "Set exactly one value, or use 'conditionValueState' instead.");
    }

    if (conditionValueRange.length > 1) {
      throw new RuntimeException("'conditionValueRange' cannot have two or more values. "
          + "Set exactly one range.");
    }

    if (stringSet) {
      return ConditionValue.STRING;
    } else if (patternSet) {
      return ConditionValue.PATTERN;
    } else if (propertyPathSet) {
      return ConditionValue.VALUE_OF_PROPERTY_PATH;
    } else if (booleanSet) {
      return conditionValueBoolean[0] ? ConditionValue.TRUE : ConditionValue.FALSE;
    } else if (rangeSet) {
      return ConditionValue.RANGE;
    } else {
      // ConditionValueState constant names are kept identical to their ConditionValue
      // counterparts (NULL / NOT_NULL / EMPTY / NOT_EMPTY) so this mapping is safe.
      return ConditionValue.valueOf(conditionValueState.name());
    }
  }

  /**
   * Returns whether {@code conditionValueString} is set, that is, it is not the default value
   *     {@code {VALIDATOR_PARAMETER_NULL}}.
   *
   * <p>{@code VALIDATOR_PARAMETER_NULL} can be one of multiple values to mean {@code null}
   *     (like {@code {VALIDATOR_PARAMETER_NULL, "a"}}).
   *     Use {@code conditionValueState = NULL} instead when the value is {@code null} only.</p>
   */
  private static boolean isConditionValueStringSet(String[] conditionValueString) {
    return !(conditionValueString.length == 1
        && EclibValidationConstants.VALIDATOR_PARAMETER_NULL.equals(conditionValueString[0]));
  }

  protected abstract boolean isValid(Object valueOfField);

  /**
   * Executes validation check.
   */
  @Override
  public boolean internalIsValid(Object instance, Object[] valuesOfPropertyPaths,
      @Nullable ConstraintValidatorContext context) {

    boolean satisfiesCondition = getSatisfiesCondition(instance, context);

    for (int i = 0; i < propertyPaths.length; i++) {
      boolean result =
          isValidForSinglePropertyPath(satisfiesCondition, valuesOfPropertyPaths[i], context);

      if (!result) {
        return false;
      }
    }

    return true;
  }

  protected boolean isValidForSinglePropertyPath(boolean satisfiesCondition,
      Object valueOfField, @Nullable ConstraintValidatorContext context) {
    if (emptyValueIsAlwaysValid() && StringUtil.isObjectNullOrEmpty(valueOfField)) {
      return true;
    }

    if (satisfiesCondition) {
      return isValidWithContext(valueOfField, context);

    } else {
      if (oppositeWhenConditionNotSatisfied) {
        return isValidWhenConditionNotSatisfiedWithContext(valueOfField, context);

      } else {
        return true;
      }
    }
  }

  protected boolean getSatisfiesCondition(Object instance) {
    return getSatisfiesCondition(instance, null);
  }

  /**
   * Returns whether all the conditions are satisfied, with the
   *     {@code ConstraintValidatorContext}, from whose {@code ClockProvider} the current date
   *     and time for {@code "now"} of {@code conditionValueRange} is obtained.
   *
   * @param instance the instance validated
   * @param context the context, or {@code null} to use the system clock
   * @return {@code true} if all the conditions are satisfied
   */
  protected boolean getSatisfiesCondition(Object instance,
      @Nullable ConstraintValidatorContext context) {
    Clock clock = context == null ? Clock.system(ZoneId.systemDefault())
        : context.getClockProvider().getClock();
    // All conditions are evaluated without short-circuiting so that a misconfigured condition
    // is always reported, regardless of the values of the preceding conditions.
    boolean satisfiesAll = true;
    for (ConditionEvaluator evaluator : conditionEvaluators) {
      satisfiesAll &= evaluator.satisfies(instance, clock);
    }

    return satisfiesAll;
  }

  /**
   * Returns whether empty values ({@code null} and {@code ""}) of {@code propertyPath}
   *     are always valid.
   *
   * <p>Validators which check the value itself (like {@code @PatternWhen}) return {@code true},
   *     so that empty values are valid both when the condition is satisfied and when
   *     the opposite is validated. In that case {@link #isValid(Object)} and
   *     {@link #isValidWhenConditionNotSatisfied(Object)} are not called with empty values.
   *     Validators which check emptiness (like {@code @NotEmptyWhen}) keep the default
   *     {@code false}.</p>
   *
   * @return {@code true} if empty values are always valid
   */
  protected boolean emptyValueIsAlwaysValid() {
    return false;
  }

  /**
   * Is called when {@code oppositeWhenConditionNotSatisfied} is {@code true}.
   *
   * <p>The default implementation returns {@code !isValid(valueOfField)},
   *     which validates the inverse condition.
   *     Override this method if different behavior is needed.</p>
   *
   * @param valueOfField valueOfField
   * @return boolean
   */
  protected boolean isValidWhenConditionNotSatisfied(Object valueOfField) {
    return !isValid(valueOfField);
  }

  /**
   * Checks the value with the {@code ConstraintValidatorContext}, when the condition is
   *     satisfied.
   *
   * <p>The default implementation calls {@link #isValid(Object)}. Override this method
   *     when the context is needed, like obtaining the current date and time from
   *     {@code ClockProvider}. The context cannot be kept in a field since the validator
   *     instance is shared among threads.</p>
   *
   * @param valueOfField valueOfField
   * @param context the context, which may be {@code null}
   * @return boolean
   */
  protected boolean isValidWithContext(Object valueOfField,
      @Nullable ConstraintValidatorContext context) {
    return isValid(valueOfField);
  }

  /**
   * Is called with the {@code ConstraintValidatorContext}
   *     when {@code oppositeWhenConditionNotSatisfied} is {@code true}.
   *
   * <p>The default implementation calls {@link #isValidWhenConditionNotSatisfied(Object)}.
   *     See {@link #isValidWithContext(Object, ConstraintValidatorContext)}.</p>
   *
   * @param valueOfField valueOfField
   * @param context the context, which may be {@code null}
   * @return boolean
   */
  protected boolean isValidWhenConditionNotSatisfiedWithContext(Object valueOfField,
      @Nullable ConstraintValidatorContext context) {
    return isValidWhenConditionNotSatisfied(valueOfField);
  }

  /**
   * Holds one condition and decides whether it is satisfied.
   */
  private static class ConditionEvaluator {
    private final String conditionPropertyPath;
    private final ConditionValue conditionPattern;
    private final ConditionOperator conditionOperator;
    // conditionValueString is split here into whether it includes null
    // (VALIDATOR_PARAMETER_NULL) and the other values, so that the sentinel is not compared
    // with runtime values. Otherwise a user input "[null]" would be regarded as null.
    private final boolean conditionValueStringIncludesNull;
    private final List<String> conditionValueStringWithoutNull;
    // Compiled once here rather than per isValid() call: the regexp itself is annotation
    // (developer) input, immutable after initialize(), so caching it is safe (see
    // ClassValidator's javadoc on why per-call state must not be cached in a field, which does
    // not apply here).
    private final @Nullable Pattern compiledConditionValueRegexp;
    private final String conditionValuePropertyPath;
    // Created once here: the range is annotation (developer) input, immutable after
    // initialize(). Whether it is of numbers or of dates is decided by the value.
    private final @Nullable NumberRange numberRange;
    private final @Nullable DateRange dateRange;

    ConditionEvaluator(String conditionPropertyPath, ConditionOperator conditionOperator,
        String[] conditionValueString, String conditionValuePattern,
        String conditionValuePropertyPath, boolean[] conditionValueBoolean,
        ConditionValueState conditionValueState, ConditionRange[] conditionValueRange) {
      this.conditionPropertyPath = conditionPropertyPath;
      this.conditionPattern = resolveConditionValue(conditionValueString, conditionValuePattern,
          conditionValuePropertyPath, conditionValueBoolean, conditionValueState,
          conditionValueRange);
      this.conditionOperator = conditionOperator;
      this.conditionValueStringIncludesNull = Arrays.asList(conditionValueString)
          .contains(EclibValidationConstants.VALIDATOR_PARAMETER_NULL);
      this.conditionValueStringWithoutNull = Arrays.stream(conditionValueString)
          .filter(v -> !EclibValidationConstants.VALIDATOR_PARAMETER_NULL.equals(v)).toList();
      this.compiledConditionValueRegexp =
          conditionValuePattern.isEmpty() ? null : Pattern.compile(conditionValuePattern);
      this.conditionValuePropertyPath = conditionValuePropertyPath;

      if (conditionValueRange.length == 0) {
        this.numberRange = null;
        this.dateRange = null;

      } else {
        ConditionRange r = conditionValueRange[0];
        String name = "@ConditionRange";
        this.numberRange = NumberRange.isNumberRange(r.min(), r.max())
            ? new NumberRange(name, r.min(), r.minInclusive(), r.max(), r.maxInclusive())
            : null;
        this.dateRange =
            new DateRange(name, r.min(), r.minInclusive(), r.max(), r.maxInclusive(), true);
      }
    }

    boolean satisfies(Object instance, Clock clock) {
      Object valueOfConditionPropertyPath =
          PropertyPathUtil.getValue(instance, conditionPropertyPath);

      return switch (conditionPattern) {
        case NULL, NOT_NULL -> checkNull(valueOfConditionPropertyPath);
        case EMPTY, NOT_EMPTY -> checkEmpty(valueOfConditionPropertyPath);
        case TRUE, FALSE -> checkBoolean(valueOfConditionPropertyPath);
        case STRING -> checkString(valueOfConditionPropertyPath);
        case PATTERN -> checkPattern(valueOfConditionPropertyPath);
        case RANGE -> checkRange(valueOfConditionPropertyPath, clock);
        case VALUE_OF_PROPERTY_PATH -> checkValueOfPropertyPath(instance,
            valueOfConditionPropertyPath);
      };
    }

    private boolean checkNull(@Nullable Object valueOfConditionPropertyPath) {

      boolean isNull = valueOfConditionPropertyPath == null;

      // conditionPattern NULL means "null", NOT_NULL means "not null".
      // conditionOperator then further modifies the direction.
      boolean patternMatchesNull = conditionPattern == NULL;
      boolean conditionSatisfied = patternMatchesNull ? isNull : !isNull;
      return (conditionSatisfied && conditionOperator == EQUAL_TO)
          || (!conditionSatisfied && conditionOperator == NOT_EQUAL_TO);
    }

    private boolean checkEmpty(@Nullable Object valueOfConditionPropertyPath) {

      boolean isEmpty = StringUtil.isObjectNullOrEmpty(valueOfConditionPropertyPath);

      // conditionPattern EMPTY means "empty", NOT_EMPTY means "not empty".
      // conditionOperator then further modifies the direction.
      boolean patternMatchesEmpty = conditionPattern == ConditionValue.EMPTY;
      boolean conditionSatisfied = patternMatchesEmpty ? isEmpty : !isEmpty;
      return (conditionSatisfied && conditionOperator == EQUAL_TO)
          || (!conditionSatisfied && conditionOperator == NOT_EQUAL_TO);
    }

    private boolean checkBoolean(@Nullable Object valueOfConditionPropertyPath) {

      if (valueOfConditionPropertyPath != null
          && !(valueOfConditionPropertyPath instanceof Boolean)) {
        throw new RuntimeException("The data type of conditionPropertyPath must be boolean");
      }

      Boolean bl = (Boolean) valueOfConditionPropertyPath;

      boolean validWhenBooleanTrue = (conditionOperator == EQUAL_TO && bl != null && bl)
          || (conditionOperator == NOT_EQUAL_TO && (bl == null || !bl));
      boolean validWhenBooleanFalse = (conditionOperator == EQUAL_TO && bl != null && !bl)
          || (conditionOperator == NOT_EQUAL_TO && (bl == null || bl));

      return conditionPattern == TRUE ? validWhenBooleanTrue : validWhenBooleanFalse;
    }

    private boolean checkString(@Nullable Object valueOfConditionPropertyPath) {

      // datatype of valueOfConditionField must be CharSequence, as with @Pattern.
      if (valueOfConditionPropertyPath != null
          && !(valueOfConditionPropertyPath instanceof CharSequence)) {
        throw new RuntimeException("'valueOfConditionPropertyPath' must be CharSequence.");
      }

      boolean contains = valueOfConditionPropertyPath == null ? conditionValueStringIncludesNull
          : conditionValueStringWithoutNull.contains(valueOfConditionPropertyPath.toString());
      return (contains && conditionOperator == EQUAL_TO)
          || (!contains && conditionOperator == NOT_EQUAL_TO);
    }

    private boolean checkPattern(@Nullable Object valueOfConditionPropertyPath) {
      // null and "" are evaluated as ordinary values, since the condition is not an input check
      // but decides whether the validation runs (ADR-0023).
      // null does not match any regular expression, and "" is matched as it is.
      boolean satisfies;
      if (valueOfConditionPropertyPath == null) {
        satisfies = false;

      } else {
        // datatype of valueOfConditionField must be CharSequence, as with @Pattern.
        if (!(valueOfConditionPropertyPath instanceof CharSequence s)) {
          throw new RuntimeException("'valueOfConditionPropertyPath' must be CharSequence.");
        }

        // full match, in the same way as @Pattern and @PatternWithDescription
        Matcher m = Objects.requireNonNull(compiledConditionValueRegexp).matcher(s);
        satisfies = m.matches();
      }

      return (satisfies && conditionOperator == EQUAL_TO)
          || (!satisfies && conditionOperator == NOT_EQUAL_TO);
    }

    private boolean checkRange(@Nullable Object valueOfConditionPropertyPath, Clock clock) {
      // null and a value which cannot be read (like "") are not within the range,
      // in the same way as checkPattern() does not match null.
      boolean satisfies;
      if (valueOfConditionPropertyPath == null) {
        satisfies = false;

      } else {
        Integer position;
        // Copied to a local variable for the null analysis.
        NumberRange nr = numberRange;
        if (NumberRange.isSupportedNumber(valueOfConditionPropertyPath)
            || (valueOfConditionPropertyPath instanceof CharSequence && nr != null)) {
          if (nr == null) {
            throw new IllegalArgumentException("The bounds of @ConditionRange must be numbers "
                + "when the data type of conditionPropertyPath is a number.");
          }

          position = nr.position(valueOfConditionPropertyPath);

        } else {
          position = Objects.requireNonNull(dateRange)
              .position(valueOfConditionPropertyPath, clock, null);
        }

        satisfies = position != null && position == 0;
      }

      return (satisfies && conditionOperator == EQUAL_TO)
          || (!satisfies && conditionOperator == NOT_EQUAL_TO);
    }

    private boolean checkValueOfPropertyPath(Object instance,
        @Nullable Object valueOfConditionPropertyPath) {

      Object valueOfConditionValueField =
          PropertyPathUtil.getValue(instance, conditionValuePropertyPath);

      List<Object> valueListOfConditionValueField;
      if (valueOfConditionValueField instanceof Object[] arr) {
        valueListOfConditionValueField = new ArrayList<>(Arrays.asList(arr));
      } else {
        valueListOfConditionValueField = new ArrayList<>();
        valueListOfConditionValueField.add(valueOfConditionValueField);
      }

      // dataType difference check
      List<Object> nonnullList =
          valueListOfConditionValueField.stream().filter(v -> v != null).toList();
      Object firstValueOfConditionValueField = nonnullList.isEmpty() ? null : nonnullList.get(0);
      // if either of 2 values is null you cant check difference of datatype. So both is not null.
      if (valueOfConditionPropertyPath != null && firstValueOfConditionValueField != null) {
        Class<?> valueOfCf = valueOfConditionPropertyPath.getClass();
        Class<?> firstValueOfCvfList = firstValueOfConditionValueField.getClass();
        if (!firstValueOfCvfList.isAssignableFrom(valueOfCf)) {
          throw new RuntimeException(
              "Datatype not match. valueOfConditionField: " + valueOfConditionPropertyPath
                  + ", valueListOfConditionValueField.get(0): " + firstValueOfConditionValueField);
        }
      }

      // null is compared as it is (ArrayList#contains accepts null). It must not be replaced
      // with VALIDATOR_PARAMETER_NULL, since a user input "[null]" would then match null.
      boolean contains = valueListOfConditionValueField.contains(valueOfConditionPropertyPath);

      return (contains && conditionOperator == EQUAL_TO)
          || (!contains && conditionOperator == NOT_EQUAL_TO);
    }
  }
}
