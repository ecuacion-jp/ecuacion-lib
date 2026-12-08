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

import jakarta.validation.ConstraintValidatorContext;
import java.lang.annotation.Annotation;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ClassValidator;
import jp.ecuacion.lib.core.util.PropertyPathUtil;
import jp.ecuacion.lib.core.util.ReflectionUtil.BeanProperty;
import jp.ecuacion.lib.core.util.StringUtil;
import jp.ecuacion.lib.validation.constraints.enums.ComparisonType;
import jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString;
import org.jspecify.annotations.Nullable;

/**
 * Provides the validation logic for comparison validators
 *     like {@code LessThan} and {@code GreaterThan}.
 *
 * <p>When {@code typeConversionFromString} is not {@code NONE} and a value cannot be converted,
 *     the values cannot be compared. In that case a violation with the message of
 *     {@code BigDecimalString} or {@code DateString} is created for the property
 *     whose value cannot be converted, instead of the comparison violation.</p>
 */
public abstract class ComparisonValidator<A extends Annotation, T> extends ClassValidator<A, T> {

  private static final String NUMBER_CONVERSION_MESSAGE =
      "{jp.ecuacion.lib.validation.constraints.BigDecimalString.message}";
  private static final String DATE_CONVERSION_MESSAGE =
      "{jp.ecuacion.lib.validation.constraints.DateString.message}";

  private String baselinePropertyPath = "";
  // Put anything to avoid null error.
  private ComparisonType comparisonType = ComparisonType.GREATER_THAN;
  private TypeConversionFromString typeConversionFromString = TypeConversionFromString.NONE;
  // Put anything to avoid null error. It's replaced in initialize when DATE is specified.
  private DateTimeFormatter dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE;

  /**
   * Initializes an instance.
   *
   * <p>When {@code typeConversionFromString} is {@code DATE},
   *     an invalid {@code typeConversionDateTimeFormat} throws
   *     {@code IllegalArgumentException}.</p>
   */
  public void initialize(String message, String[] propertyPath, String baselinePropertyPath,
      ComparisonType comparisonType, TypeConversionFromString typeConversionFromString,
      String typeConversionDateTimeFormat) {
    super.initialize(message, propertyPath);

    this.baselinePropertyPath = baselinePropertyPath;
    this.comparisonType = comparisonType;
    this.typeConversionFromString = typeConversionFromString;
    if (typeConversionFromString == TypeConversionFromString.DATE) {
      // Parsed strictly in the same way as @DateString.
      this.dateFormatter =
          DateStringFormatterUtil.createStrictFormatter(typeConversionDateTimeFormat);
    }
  }

  /**
   * Executes validation check.
   */
  @Override
  public boolean internalIsValid(Object instance, Object[] valuesOfPropertyPaths,
      @Nullable ConstraintValidatorContext context) {

    BeanProperty propertyOfBasisPropertyPath =
        PropertyPathUtil.getBeanProperty(instance.getClass(), baselinePropertyPath);
    Baseline baseline =
        new Baseline(PropertyPathUtil.getValue(instance, baselinePropertyPath));

    // All the propertyPaths are checked so that every value which cannot be converted
    // is reported, not only the first one.
    boolean areAllComparisonsValid = true;
    List<String> unconvertiblePropertyPaths = new ArrayList<>();
    for (int i = 0; i < propertyPaths.length; i++) {
      Result result = isValidForSinglePropertyPath(instance, propertyPaths[i],
          valuesOfPropertyPaths[i], propertyOfBasisPropertyPath, baseline);

      if (result == Result.INVALID) {
        areAllComparisonsValid = false;

      } else if (result == Result.UNCONVERTIBLE) {
        unconvertiblePropertyPaths.add(propertyPaths[i]);
      }
    }

    if (baseline.isUnconvertible) {
      unconvertiblePropertyPaths.add(baselinePropertyPath);
    }

    if (unconvertiblePropertyPaths.isEmpty()) {
      return areAllComparisonsValid;
    }

    if (context != null) {
      context.disableDefaultConstraintViolation();

      String conversionMessage = typeConversionFromString == TypeConversionFromString.NUMBER
          ? NUMBER_CONVERSION_MESSAGE
          : DATE_CONVERSION_MESSAGE;
      for (String path : unconvertiblePropertyPaths) {
        // The property path is added as one node, even if it contains dots,
        // so that ItemUtil can obtain the path relative to the bean.
        context.buildConstraintViolationWithTemplate(conversionMessage).addPropertyNode(path)
            .addConstraintViolation();
      }

      // The comparison violation, which is disabled above, is created again if needed.
      if (!areAllComparisonsValid) {
        context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
      }
    }

    return false;
  }

  /** The result of validation for a single propertyPath. */
  protected enum Result {
    VALID, INVALID, UNCONVERTIBLE
  }

  /**
   * Holds the value of baselinePropertyPath, converted at most once in a validation.
   *
   * <p>It's a local object of each validation, not an instance field,
   *     since a validator instance is shared among threads.</p>
   */
  protected static class Baseline {
    private final @Nullable Object originalValue;
    private @Nullable Object convertedValue;
    private boolean isConverted;
    private boolean isUnconvertible;

    Baseline(@Nullable Object originalValue) {
      this.originalValue = originalValue;
    }
  }

  protected Result isValidForSinglePropertyPath(Object instance, String propertyPath,
      @Nullable Object valueOfPropertyPath, BeanProperty propertyOfBasisPropertyPath,
      Baseline baseline) {

    BeanProperty propertyOfPropertyPath =
        PropertyPathUtil.getBeanProperty(instance.getClass(), propertyPath);

    // Throws an exception when the types of two PropertyPaths differ.
    if (!propertyOfPropertyPath.getType()
        .isAssignableFrom(propertyOfBasisPropertyPath.getType())) {
      throw new RuntimeException(
          "Types of two propertyPath differ. propertyPath: " + propertyOfPropertyPath.getType()
              + ", basisPropertyPath: " + propertyOfBasisPropertyPath.getType());
    }

    // Valid when one of valueOfPropertyPath or valueOfBasisPropertyPath is empty.
    if (StringUtil.isObjectNullOrEmpty(valueOfPropertyPath)
        || StringUtil.isObjectNullOrEmpty(baseline.originalValue)) {
      return Result.VALID;
    }

    Object value = Objects.requireNonNull(valueOfPropertyPath);
    Object valueOfBasis = Objects.requireNonNull(baseline.originalValue);

    // type conversion for record classes
    // (done before the equality check below, so that a value which cannot be converted
    // is reported even when it equals the baseline value.)
    if (typeConversionFromString != TypeConversionFromString.NONE) {
      // Throw an exception when the type of valueOfPropertyPath is not string.
      if (!(value instanceof String)) {
        String msg = "The type of propertyPath "
            + "needs to be String when typeConversionFromString is not 'NONE'.";
        throw new RuntimeException(msg);
      }

      if (!baseline.isConverted) {
        baseline.convertedValue = convert((String) valueOfBasis);
        baseline.isUnconvertible = baseline.convertedValue == null;
        baseline.isConverted = true;
      }

      @Nullable
      Object convertedValue = convert((String) value);
      if (convertedValue == null) {
        return Result.UNCONVERTIBLE;
      }

      // The values cannot be compared when the baseline value cannot be converted.
      // It's reported as a violation of baselinePropertyPath in internalIsValid.
      if (baseline.isUnconvertible) {
        return Result.VALID;
      }

      value = convertedValue;
      valueOfBasis = Objects.requireNonNull(baseline.convertedValue);
    }

    // same values treatment
    if (value.equals(valueOfBasis)) {
      return comparisonType.allowsEqual() ? Result.VALID : Result.INVALID;
    }

    // comparison of 2 values
    Boolean validWhenLessThanBasis = switch (value) {
      case Long x -> x < (Long) valueOfBasis;
      case Integer x -> x < (Integer) valueOfBasis;
      case Short x -> x < (Short) valueOfBasis;
      case Byte x -> x < (Byte) valueOfBasis;
      case Double x -> x < (Double) valueOfBasis;
      case Float x -> x < (Float) valueOfBasis;
      case BigInteger x -> x.compareTo((BigInteger) valueOfBasis) < 0;
      case BigDecimal x -> x.compareTo((BigDecimal) valueOfBasis) < 0;
      case LocalDate x -> x.isBefore((LocalDate) valueOfBasis);
      case LocalDateTime x -> x.isBefore((LocalDateTime) valueOfBasis);
      case OffsetDateTime x -> x.isBefore((OffsetDateTime) valueOfBasis);
      case ZonedDateTime x -> x.isBefore((ZonedDateTime) valueOfBasis);
      case String x -> isStringValidWhenLessThanBasis(x, (String) valueOfBasis);
      default -> null;
    };

    // Throws an exception when rtn == null, which means the type of propertyPath is unexpected.
    if (validWhenLessThanBasis == null) {
      throw new RuntimeException("The type of propertyPath is unexpected. type: "
          + propertyOfPropertyPath.getType().getCanonicalName());
    }

    boolean isValid = comparisonType.isValidWhenLessThanBasis() ? validWhenLessThanBasis
        : !validWhenLessThanBasis;
    return isValid ? Result.VALID : Result.INVALID;
  }

  /**
   * Converts {@code value} by {@code typeConversionFromString},
   *     or returns {@code null} when it cannot be converted.
   *
   * <p>It accepts the same strings as {@code BigDecimalString} / {@code DateString}.</p>
   */
  private @Nullable Object convert(String value) {
    try {
      if (typeConversionFromString == TypeConversionFromString.NUMBER) {
        return new BigDecimal(value.replaceAll(",", ""));
      }

      return LocalDate.parse(value, dateFormatter);

    } catch (NumberFormatException | DateTimeParseException ex) {
      return null;
    }
  }

  protected boolean isStringValidWhenLessThanBasis(String x1, String x2) {
    byte[] bytesPropertyPath = x1.getBytes(StandardCharsets.UTF_8);
    byte[] bytesBasisPropertyPath = x2.getBytes(StandardCharsets.UTF_8);

    for (int i = 0; i < bytesPropertyPath.length; i++) {
      byte bytePropertyPath = bytesPropertyPath[i];

      if (bytesBasisPropertyPath.length <= i) {
        // It's the case when bytesPropertyPath = "ab" and bytesBasisPropertyPath = "a".
        // Return NOT VALID in this case.
        return false;
      }

      byte byteBasisPropertyPath = bytesBasisPropertyPath[i];

      if (bytePropertyPath != byteBasisPropertyPath) {
        // Compared as unsigned values: Java's byte is signed, so UTF-8 bytes of 0x80 or more
        // (non-ASCII characters) would otherwise be negative and judged less than ASCII.
        // Unsigned UTF-8 byte order is the same as Unicode code point order.
        return Byte.toUnsignedInt(bytePropertyPath) < Byte.toUnsignedInt(byteBasisPropertyPath);
      }
    }

    // It's the case when bytesPropertyPath = "a" and bytesBasisPropertyPath = "ab".
    // Return VALID in this case.
    return true;
  }
}
