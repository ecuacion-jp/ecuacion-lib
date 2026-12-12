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

import static org.assertj.core.api.Assertions.assertThat;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.core.util.ItemUtil;
import jp.ecuacion.lib.validation.constraints.ConcreteComparisonValidator;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * is the test class mainly for ComparisonValidator.
 * So the most of the tests are done with test common annotation {@code @Comparison}.
 * But there are tests for LessThan, LessThanOrEqualTo, GreaterThan, GreaterThanOrEqualTo
 * to ensure the settings for each validator is correct.
 */
@DisplayName("Comparison validators")
public class ComparisonTest {

  private static Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @Test
  public void irregulars() {
    // propertyPath not found
    try {
      validator.validate(new ComparisonTestBean.Irregular.PropertyPathNotExist());
      Assertions.fail();

    } catch (ValidationException ex) {
      Throwable cause =
          Objects.requireNonNull(Objects.requireNonNull(ex.getCause()).getCause());
      assertThat(cause).isInstanceOf(NoSuchFieldException.class);
      assertThat(cause.getMessage()).isEqualTo("propertyPath2");
    }

    // basisPropertyPath not found
    try {
      validator.validate(new ComparisonTestBean.Irregular.BasisPropertyPathNotExist());
      Assertions.fail();

    } catch (ValidationException ex) {
      Throwable cause =
          Objects.requireNonNull(Objects.requireNonNull(ex.getCause()).getCause());
      assertThat(cause).isInstanceOf(NoSuchFieldException.class);
      assertThat(cause.getMessage()).isEqualTo("basisPropertyPath");
    }

    // types differ between propertyPath and basisPropertyPath
    try {
      validator.validate(
          new ComparisonTestBean.Irregular.TypesDifferBetweenPropertyPathAndBasisPropertyPath());
      Assertions.fail();

    } catch (ValidationException ex) {
      assertThat(ex.getCause()).isInstanceOf(RuntimeException.class);
    }

    // unsupported types
    try {
      validator.validate(new ComparisonTestBean.Irregular.UnsupportedType());
      Assertions.fail();

    } catch (ValidationException ex) {
      assertThat(ex.getCause()).isInstanceOf(RuntimeException.class);
    }
  }

  @SuppressWarnings("null")
  @Test
  public void validCheck() {
    // all valid
    Set<ConstraintViolation<ComparisonTestBean.ValidCheck.ValidWhenLessThanBasisBean>> setValidWhenLessThanBasisBean =
        validator.validate(new ComparisonTestBean.ValidCheck.ValidWhenLessThanBasisBean());
    assertThat(setValidWhenLessThanBasisBean).isEmpty();

    // all invalid
    Set<ConstraintViolation<ComparisonTestBean.ValidCheck.ValidWhenGreaterThanBasisBean>> setValidWhenGreaterThanBasisBean =
        validator.validate(new ComparisonTestBean.ValidCheck.ValidWhenGreaterThanBasisBean());
    assertThat(setValidWhenGreaterThanBasisBean).hasSize(13);

    // all valid for equal values
    Set<ConstraintViolation<ComparisonTestBean.ValidCheck.EqualAllowedBean>> setEqualAllowedBean =
        validator.validate(new ComparisonTestBean.ValidCheck.EqualAllowedBean());
    assertThat(setEqualAllowedBean).isEmpty();

    // all invalid for equal values
    Set<ConstraintViolation<ComparisonTestBean.ValidCheck.EqualNotAllowedBean>> setEqualNotAllowedBean =
        validator.validate(new ComparisonTestBean.ValidCheck.EqualNotAllowedBean());
    assertThat(setEqualNotAllowedBean).hasSize(5);
  }

  @Test
  public void isStringValidWhenLessThanBasis() {
    ConcreteComparisonValidator obj = new ConcreteComparisonValidator();
    assertThat(obj.isStringValidWhenLessThanBasis("a", "b")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("a", "ab")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("ab", "a")).isFalse();
    assertThat(obj.isStringValidWhenLessThanBasis("a", "bc")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("bc", "a")).isFalse();
    assertThat(obj.isStringValidWhenLessThanBasis("ab", "c")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("c", "ab")).isFalse();

    // non-ASCII characters: compared in Unicode code point order
    // (UTF-8 bytes of 0x80 or more must not be treated as negative values)
    assertThat(obj.isStringValidWhenLessThanBasis("a", "あ")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("あ", "a")).isFalse();
    assertThat(obj.isStringValidWhenLessThanBasis("あ", "い")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("い", "あ")).isFalse();
    assertThat(obj.isStringValidWhenLessThanBasis("z", "é")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("é", "z")).isFalse();
    assertThat(obj.isStringValidWhenLessThanBasis("あ", "あい")).isTrue();
    assertThat(obj.isStringValidWhenLessThanBasis("あい", "あ")).isFalse();
  }

  @SuppressWarnings("null")
  @Test
  public void eachAnnotationTest() {
    // valid
    Set<ConstraintViolation<ComparisonTestBean.EachAnnotation.Valid>> setValid =
        validator.validate(new ComparisonTestBean.EachAnnotation.Valid());
    assertThat(setValid).isEmpty();

    // invalid
    Set<ConstraintViolation<ComparisonTestBean.EachAnnotation.Invalid>> setInvalid =
        validator.validate(new ComparisonTestBean.EachAnnotation.Invalid());
    assertThat(setInvalid).hasSize(6);
  }

  @SuppressWarnings("null")
  @Test
  public void dotContainingPropertyPaths() {
    Set<ConstraintViolation<ComparisonTestBean.DotContainingPropertyPaths.Bean>> setBean =
        validator.validate(new ComparisonTestBean.DotContainingPropertyPaths.Bean());
    assertThat(setBean).hasSize(1);
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("typeConversionFromString=NUMBER: converts comma-formatted string to BigDecimal before comparing")
  public void typeConversionFromString_number() {
    Set<ConstraintViolation<ComparisonTestBean.TypeConversionFromStringBeans.NumberConversionValid>> valid =
        validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans.NumberConversionValid());
    assertThat(valid).isEmpty();

    Set<ConstraintViolation<ComparisonTestBean.TypeConversionFromStringBeans.NumberConversionInvalid>> invalid =
        validator.validate(
            new ComparisonTestBean.TypeConversionFromStringBeans.NumberConversionInvalid());
    assertThat(invalid).hasSize(1);
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("typeConversionFromString=DATE: parses date string before comparing")
  public void typeConversionFromString_date() {
    Set<ConstraintViolation<ComparisonTestBean.TypeConversionFromStringBeans.DateConversionValid>> valid =
        validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans.DateConversionValid());
    assertThat(valid).isEmpty();

    Set<ConstraintViolation<ComparisonTestBean.TypeConversionFromStringBeans.DateConversionInvalid>> invalid =
        validator.validate(
            new ComparisonTestBean.TypeConversionFromStringBeans.DateConversionInvalid());
    assertThat(invalid).hasSize(1);
  }

  private static String messageKeyOf(ConstraintViolation<?> cv) {
    return cv.getMessageTemplate().replace("{", "").replace("}", "");
  }

  private static final String NUMBER_KEY =
      "jp.ecuacion.lib.validation.constraints.BigDecimalString.message";
  private static final String DATE_KEY =
      "jp.ecuacion.lib.validation.constraints.DateString.message";
  private static final String LESS_THAN_KEY =
      "jp.ecuacion.lib.validation.constraints.LessThan.message";

  /** Returns "propertyPath=messageKey" of each violation, sorted. */
  private static List<String> pathsAndKeys(Set<? extends ConstraintViolation<?>> cvs) {
    return cvs.stream().map(cv -> cv.getPropertyPath() + "=" + messageKeyOf(cv)).sorted()
        .toList();
  }

  @Test
  @DisplayName("typeConversionFromString: unconvertible value creates a format violation for it")
  public void typeConversionFromString_unconvertible() {
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberUnconvertiblePropertyPath()))).containsExactly("amount=" + NUMBER_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberUnconvertibleBaseline()))).containsExactly("limit=" + NUMBER_KEY);
    // not regarded as equal values, since they cannot be converted
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberBothUnconvertibleAndEqual())))
        .containsExactly("amount=" + NUMBER_KEY, "limit=" + NUMBER_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .DateUnconvertiblePropertyPath()))).containsExactly("startDate=" + DATE_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .DateUnconvertibleBaseline()))).containsExactly("endDate=" + DATE_KEY);
    // a number out of the limits of the length and the scale cannot be converted
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberOutOfLimits())))
        .containsExactly("amount=" + NUMBER_KEY, "limit=" + NUMBER_KEY);
    // parsed strictly, so a date which does not exist cannot be converted
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .DateNotExist()))).containsExactly("startDate=" + DATE_KEY);
  }

  @Test
  @DisplayName("typeConversionFromString: values are compared after conversion")
  public void typeConversionFromString_converted() {
    // "1,000" and "1000" are equal after conversion, so @LessThan is not satisfied
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberEqualAfterConversion()))).containsExactly("=" + LESS_THAN_KEY);
    assertThat(validator.validate(
        new ComparisonTestBean.TypeConversionFromStringBeans.DateWithFormat())).isEmpty();
  }

  @Test
  @DisplayName("typeConversionFromString: each of multiple propertyPaths is checked")
  public void typeConversionFromString_multiplePropertyPaths() {
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberMultiplePropertyPathsWithUnconvertible())))
        .containsExactly("amount2=" + NUMBER_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberMultiplePropertyPathsInvalid()))).containsExactly("=" + LESS_THAN_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .DateMultiplePropertyPathsInvalid()))).containsExactly("=" + LESS_THAN_KEY);
    // both the format violation and the comparison violation are created
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NumberUnconvertibleAndComparisonInvalid())))
        .containsExactly("=" + LESS_THAN_KEY, "amount2=" + NUMBER_KEY);
  }

  @Test
  @DisplayName("typeConversionFromString: dot-containing and nested property paths")
  public void typeConversionFromString_paths() {
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .DotContainingUnconvertible()))).containsExactly("rec.amount=" + NUMBER_KEY);
    assertThat(pathsAndKeys(validator.validate(new ComparisonTestBean.TypeConversionFromStringBeans
        .NestedUnconvertible()))).containsExactly("child.limit=" + NUMBER_KEY);
  }

  @Test
  @DisplayName("typeConversionFromString: messages are linked to the unconvertible item")
  public void typeConversionFromString_messages() {
    var nested = validator.validate(
        new ComparisonTestBean.TypeConversionFromStringBeans.NestedUnconvertible());
    assertThat(ItemUtil.getItemPropertyPaths(nested.iterator().next()))
        .containsExactly("child.limit");
    // the input is the value of the property, not the bean
    assertThat(ExceptionUtil.getMessageList(nested, Locale.ENGLISH, true))
        .containsExactly("'child.limit' must be a number. (input: 1e)");

    assertThat(ExceptionUtil.getMessageList(validator.validate(new ComparisonTestBean
        .TypeConversionFromStringBeans.NumberUnconvertiblePropertyPath()), Locale.ENGLISH, false))
        .containsExactly("must be a number");
    assertThat(ExceptionUtil.getMessageList(validator.validate(new ComparisonTestBean
        .TypeConversionFromStringBeans.DateUnconvertiblePropertyPath()), Locale.ENGLISH, false))
        .containsExactly("must be a date in the format yyyy-MM-dd");
    assertThat(ExceptionUtil.getMessageList(validator.validate(new ComparisonTestBean
        .TypeConversionFromStringBeans.DateUnconvertiblePropertyPath()), Locale.JAPANESE, true))
        .singleElement().asString()
        .endsWith("はyyyy-MM-dd形式の日付にしてください。（入力値：2026-13-99）");
  }

  @Test
  @DisplayName("typeConversionFromString=NUMBER with non-String field throws RuntimeException")
  public void typeConversionFromString_nonStringField_throws() {
    try {
      validator.validate(
          new ComparisonTestBean.TypeConversionFromStringBeans.NumberConversionNonStringField());
      Assertions.fail();
    } catch (ValidationException ex) {
      assertThat(ex.getCause()).isInstanceOf(RuntimeException.class);
    }
  }

  @SuppressWarnings("null")
  @Test
  public void nullPropertyPath() {
    // propertyPath side is null -> valid (no exception, no violation)
    Set<ConstraintViolation<ComparisonTestBean.NullPropertyPath.PropertyPathNullBean>> setPropertyPathNull =
        validator.validate(new ComparisonTestBean.NullPropertyPath.PropertyPathNullBean());
    assertThat(setPropertyPathNull).isEmpty();

    // baselinePropertyPath side is null -> valid
    Set<ConstraintViolation<ComparisonTestBean.NullPropertyPath.BaselinePropertyPathNullBean>> setBaselineNull =
        validator.validate(new ComparisonTestBean.NullPropertyPath.BaselinePropertyPathNullBean());
    assertThat(setBaselineNull).isEmpty();

    // both null -> valid
    Set<ConstraintViolation<ComparisonTestBean.NullPropertyPath.BothNullBean>> setBothNull =
        validator.validate(new ComparisonTestBean.NullPropertyPath.BothNullBean());
    assertThat(setBothNull).isEmpty();
  }

  @SuppressWarnings("null")
  @Test
  public void emptyPropertyPath() {
    // propertyPath side is "" -> valid (skipped before type conversion, so no exception)
    Set<ConstraintViolation<ComparisonTestBean.EmptyPropertyPath.PropertyPathEmptyBean>> setPropertyPathEmpty =
        validator.validate(new ComparisonTestBean.EmptyPropertyPath.PropertyPathEmptyBean());
    assertThat(setPropertyPathEmpty).isEmpty();

    // baselinePropertyPath side is "" -> valid
    Set<ConstraintViolation<ComparisonTestBean.EmptyPropertyPath.BaselinePropertyPathEmptyBean>> setBaselineEmpty =
        validator.validate(new ComparisonTestBean.EmptyPropertyPath.BaselinePropertyPathEmptyBean());
    assertThat(setBaselineEmpty).isEmpty();

    // both "" -> valid
    Set<ConstraintViolation<ComparisonTestBean.EmptyPropertyPath.BothEmptyBean>> setBothEmpty =
        validator.validate(new ComparisonTestBean.EmptyPropertyPath.BothEmptyBean());
    assertThat(setBothEmpty).isEmpty();
  }
}
