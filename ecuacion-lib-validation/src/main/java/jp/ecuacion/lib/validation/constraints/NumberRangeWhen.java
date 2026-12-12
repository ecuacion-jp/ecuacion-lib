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

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import jp.ecuacion.lib.core.annotation.PropertyPathAttribute;
import jp.ecuacion.lib.validation.constant.EclibValidationConstants;
import jp.ecuacion.lib.validation.constraints.NumberRangeWhen.NumberRangeWhenList;
import jp.ecuacion.lib.validation.constraints.enums.ConditionOperator;
import jp.ecuacion.lib.validation.constraints.enums.ConditionValueState;

/**
 * Checks if specified {@code propertyPath} is within the specified numeric range
 *     only when condition is satisfied.
 *
 * <p>It is the conditional version of {@code jakarta.validation.constraints.DecimalMin}
 *     and {@code jakarta.validation.constraints.DecimalMax}. Specify {@code min},
 *     {@code max} or both. Each bound is inclusive by default, as with {@code @DecimalMin}
 *     and {@code @DecimalMax}.</p>
 *
 * <p>The datatype of {@code propertyPath} is one of {@code BigDecimal}, {@code BigInteger},
 *     {@code Long}, {@code Integer}, {@code Short}, {@code Byte}, {@code Double},
 *     {@code Float} and {@code CharSequence} (like {@code String}).
 *     A {@code CharSequence} is read with {@code new BigDecimal(String)}, as with
 *     {@code @DecimalMin}; a value which cannot be read as a number is invalid
 *     (with {@code oppositeWhenConditionNotSatisfied} too).
 *     A value out of the limits of the length and the scale (see {@link BigDecimalString})
 *     is also regarded as a value which cannot be read. {@code NaN} is invalid,
 *     and the infinities are compared as values larger or smaller than any number.</p>
 *
 * <p>Empty values ({@code null} and {@code ""}) of {@code propertyPath} are always valid,
 *     both when the condition is satisfied and when the opposite is validated
 *     ({@code oppositeWhenConditionNotSatisfied}), in the same way as the other validators
 *     checking the value itself. To require a value while the condition is satisfied,
 *     add {@link NotNullWhen} or {@link NotEmptyWhen} with the same condition.</p>
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(NumberRangeWhenList.class)
@Documented
@Constraint(validatedBy = {NumberRangeWhenValidator.class})
public @interface NumberRangeWhen {

  /** 
   * Is a validated field.
   * 
   * <p>Its name is {@code propertyPath}, not {@code field} 
   *     because basically you set field names (like 'name'), 
   *     but you can also set a field in a bean (like 'dept.name').
   *     A getter (like {@code getName()}) is referred to instead when no field of the name
   *     exists. See {@link jp.ecuacion.lib.core.jakartavalidation.constraints.ClassValidator}.</p>
   * 
   * <p>The datatype is an array in order to validate multiple values at once.</p>
   * 
   * @return propertyPath
   */
  @PropertyPathAttribute
  String[] propertyPath();

  /**
   * Specifies the lower bound of the range.
   *
   * <p>The value is read with {@code new BigDecimal(String)} (like {@code "0"} or
   *     {@code "-1.5"}). An empty string (default) means no lower bound.
   *     At least one of {@code min} and {@code max} must be specified.</p>
   *
   * @return the lower bound
   */
  String min() default "";

  /**
   * Specifies whether the lower bound is inclusive.
   *
   * @return {@code true} (default) if the value can be equal to {@code min}
   */
  boolean minInclusive() default true;

  /**
   * Specifies the upper bound of the range.
   *
   * <p>The value is read with {@code new BigDecimal(String)}.
   *     An empty string (default) means no upper bound.
   *     At least one of {@code min} and {@code max} must be specified.</p>
   *
   * @return the upper bound
   */
  String max() default "";

  /**
   * Specifies whether the upper bound is inclusive.
   *
   * @return {@code true} (default) if the value can be equal to {@code max}
   */
  boolean maxInclusive() default true;

  /**
   * Is a field, whose value determines whether the validation is executed or not.
   * 
   * <p>Its name is {@code conditionPropertyPath}, not {@code conditionField} 
   *     because basically you set field names (like 'name'), 
   *     but you can also set a field in a bean (like 'dept.name').
   *     A getter (like {@code getName()}) is referred to instead when no field of the name
   *     exists. See {@link jp.ecuacion.lib.core.jakartavalidation.constraints.ClassValidator}.</p>
   *
   * <p>It must be set unless {@code conditions} is set.
   *     To specify multiple conditions, use {@code conditions} instead.</p>
   *
   * <p>The condition value is specified by exactly one of
   *     {@code conditionValueString}, {@code conditionValuePatternRegexp},
   *     {@code conditionValuePropertyPath}, {@code conditionValueBoolean},
   *     {@code conditionValueState} and {@code conditionValueRange}.</p>
   *     
   * @return conditionPropertyPath
   */
  @PropertyPathAttribute
  String conditionPropertyPath() default "";

  /**
   * Specifies the operator applied between the value of a condition field and the condition value
   *     To decide whether the condition is satisfied.
   * 
   * @return ConditionOperator
   */
  ConditionOperator conditionOperator() default ConditionOperator.EQUAL_TO;

  /**
   * Specifies condition value string.
   * 
   * <p>The condition is satisfied when {@code ConditionOperator} is {@code EQUAL_TO} and
   *     one of the values of this field is equal to the value of conditionPropertyPath.<br>
   *     Otherwise when {@code ConditionOperator} is {@code NOT_EQUAL_TO}.</p>
   * 
   * <p>It can be used only when the datatype of {@code conditionPropertyPath} is
   *     {@code CharSequence} (like {@code String}).</p>
   * 
   * @return an array of string values
   */
  String[] conditionValueString() default EclibValidationConstants.VALIDATOR_PARAMETER_NULL;

  /**
   * Specifies condition regular expression.
   * 
   * <p>The condition is satisfied when {@code ConditionOperator} is {@code EQUAL_TO} and
   *     the value of conditionPropertyPath satisfies the regular expression.<br>
   *     Otherwise when {@code ConditionOperator} is {@code NOT_EQUAL_TO}.</p>
   *
   * <p>The whole value must match the regular expression (full match), in the same way as
   *     {@code @Pattern}. To match a part of the value, wrap it with {@code .*}
   *     (like {@code .*[0-9]+.*}).</p>
   *
   * <p>{@code null} and {@code ""} are evaluated as ordinary values:
   *     {@code null} does not match any regular expression, and {@code ""} is matched as it is.
   *     So with {@code NOT_EQUAL_TO}, the condition is satisfied when the value is {@code null}.
   *     To skip the validation when the value is empty, add the condition
   *     {@code conditionValueState = NOT_EMPTY} to {@code conditions}.</p>
   *     
   * <p>It can be used only when the datatype of {@code conditionPropertyPath} is
   *     {@code CharSequence} (like {@code String}).</p>
   * 
   * @return regular expression
   */
  String conditionValuePatternRegexp() default "";

  /**
   * Specifies description for condition regular expression.
   *
   * <p>It is shown in the error message instead of {@code conditionValuePatternRegexp}.
   *     It is resolved as a key of {@code ValidationMessagesPatternDescriptions.properties}
   *     in the same way as {@code description} of {@link PatternWithDescription},
   *     and the specified string itself is shown when the key does not exist.
   *     When it is empty, {@code conditionValuePatternRegexp} itself is shown.</p>
   *
   * @return description
   */
  String conditionValuePatternDescription() default "";

  /**
   * Specifies condition value field.
   * 
   * <p>The datatype of {@code conditionValuePropertyPath} can be the same as 
   *     that of {@code conditionPropertyPath}, or its array. 
   *     ({@code Collection} not supported)</p>
   * 
   * <p>The condition is satisfied when {@code ConditionOperator} is {@code EQUAL_TO} and
   *     the value of {@code conditionPropertyPath} is equal to the value [one of values] of 
   *     {@code conditionValuePropertyPath}.<br>
   *     Otherwise when {@code ConditionOperator} is {@code NOT_EQUAL_TO}.</p>
   * 
   * <p>Its value is shown in the error message. When the item of
   *     {@code conditionValuePropertyPath} is set to {@code hideValue()} (like a password),
   *     its item name is shown instead.</p>
   *
   * @return an array of string values
   */
  @PropertyPathAttribute
  String conditionValuePropertyPath() default "";

  /**
   * Specifies condition value boolean.
   *
   * <p>The datatype is an array only so that "unset" can be expressed (an empty array);
   *     set exactly one value, e.g. {@code conditionValueBoolean = true}.
   *     Setting two or more values throws an exception.</p>
   *
   * @return an array holding at most one boolean value
   */
  boolean[] conditionValueBoolean() default {};

  /**
   * Specifies condition value state.
   *
   * <p>It is one of {@code NULL}, {@code NOT_NULL}, {@code EMPTY} and
   *     {@code NOT_EMPTY}, which have no value of their own.</p>
   *
   * @return ConditionValueState
   */
  ConditionValueState conditionValueState() default ConditionValueState.UNSPECIFIED;

  /**
   * Specifies condition value range.
   *
   * <p>The condition is satisfied when {@code ConditionOperator} is {@code EQUAL_TO} and
   *     the value of {@code conditionPropertyPath} is within the range.<br>
   *     Otherwise (out of the range) when {@code ConditionOperator} is {@code NOT_EQUAL_TO}.
   *     See {@link ConditionRange} for the supported datatypes and the format of the bounds.
   *     </p>
   *
   * <p>The datatype is an array only so that "unset" can be expressed (an empty array);
   *     set exactly one range, e.g. {@code conditionValueRange = @ConditionRange(min = "18")}.
   *     Setting two or more values throws an exception.</p>
   *
   * @return an array holding at most one range
   */
  ConditionRange[] conditionValueRange() default {};

  /**
   * Specifies the property path whose value is shown in the error message
   *     instead of the condition value.
   *
   * <p>It can be used when {@code conditionValueString} or
   *     {@code conditionValuePropertyPath} is set. Use it when the condition value is not
   *     understandable for users, like a code value whose label is shown on the screen.
   *     The value is resolved as a key of {@code messages}, {@code item_names},
   *     {@code enum_names} and {@code constants}, and is shown as it is
   *     when the key does not exist.</p>
   *
   * <p>It can be an array holding multiple display strings. The number of the display strings
   *     must be the same as the number of the condition values (one display string for each
   *     value, in the same order), or 1 (one display string for all the values).
   *     Otherwise an exception is thrown when the error message is built.</p>
   *
   * @return property path
   */
  @PropertyPathAttribute
  String conditionValueDisplayStringPropertyPath() default "";

  /**
   * Specifies multiple conditions, all of which must be satisfied (AND)
   *     for the validation to be executed.
   *
   * <p>Use this instead of {@code conditionPropertyPath} and the other {@code condition*}
   *     parameters when you need more than one condition. They cannot be used together.
   *     See {@link Condition} for details.</p>
   *
   * <p>When multiple conditions are set, the message parameters
   *     {@code conditionPropertyPathItemName} and {@code displayStringOfConditionValue}
   *     describe the first condition only; use {@code conditionDescription}
   *     to describe all of them.</p>
   *
   * @return an array of conditions
   */
  Condition[] conditions() default {};

  /**
   * Validates the opposite when the condition is not satisfied.
   *
   * <p>When {@code true}, {@code propertyPath} needs to be out of the range
   *     when the condition is not satisfied.
   *     When {@code false} (default), {@code propertyPath} is not validated
   *     when the condition is not satisfied.</p>
   *
   * @return boolean
   */
  boolean oppositeWhenConditionNotSatisfied() default false;

  /** 
   * Returns message ID.
   * 
   * @return message ID
   */
  String message() default "{jp.ecuacion.lib.validation.constraints.NumberRangeWhen.message}";

  /** 
   * Returns groups.
   * 
   * @return groups
   */
  Class<?>[] groups() default {};

  /** 
   * Returns payload.
   * 
   * @return payload
   */
  Class<? extends Payload>[] payload() default {};

  /**
   * Defines several {@link NumberRangeWhen} annotations on the same element.
   */
  @Target({ElementType.TYPE})
  @Retention(RetentionPolicy.RUNTIME)
  @Documented
  public @interface NumberRangeWhenList {

    /**
     * Returns an array of NumberRangeWhen.
     * 
     * @return an array of NumberRangeWhen
     */
    NumberRangeWhen[] value();
  }
}
