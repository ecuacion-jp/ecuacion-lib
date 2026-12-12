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

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import jp.ecuacion.lib.validation.constraints.Comparison;
import jp.ecuacion.lib.validation.constraints.GreaterThan;
import jp.ecuacion.lib.validation.constraints.GreaterThanOrEqualTo;
import jp.ecuacion.lib.validation.constraints.LessThan;
import jp.ecuacion.lib.validation.constraints.LessThanOrEqualTo;
import org.jspecify.annotations.Nullable;

@SuppressWarnings({"unused", "SameNameButDifferent", "JavaTimeDefaultTimeZone"})
public class ComparisonTestBean {

  public static class Irregular {

    @Comparison(propertyPath = {"propertyPath1", "propertyPath2"},
        basisPropertyPath = "basisPropertyPath")
    public static class PropertyPathNotExist {
      private int propertyPath1;
      private int basisPropertyPath;
    }

    @Comparison(propertyPath = {"propertyPath1", "propertyPath2"},
        basisPropertyPath = "basisPropertyPath")
    public static class BasisPropertyPathNotExist {
      private int propertyPath1;
      private int propertyPath2;
    }

    @Comparison(propertyPath = {"propertyPath1", "propertyPath2"},
        basisPropertyPath = "basisPropertyPath")
    public static class TypesDifferBetweenPropertyPathAndBasisPropertyPath {
      private int propertyPath1;
      private long propertyPath2;
      private @Nullable String basisPropertyPath;
    }

    @Comparison(propertyPath = "propertyPath", basisPropertyPath = "basisPropertyPath")
    public static class UnsupportedType {
      private ComparisonTestBean propertyPath = new ComparisonTestBean();
      private ComparisonTestBean basisPropertyPath = new ComparisonTestBean();
    }
  }

  public static class ValidCheck {
    static class Bean {
      long ppLong = 0, bppLong = 1;
      Integer ppInt = -1, bppInt = 1;
      short ppShort = 0, bppShort = 1;
      byte ppByte = 0, bppByte = 1;
      double ppDouble = 0D, bppDouble = 0.1;
      Float ppFloat = 0.0F, bppFloat = 0.1F;
      BigInteger ppBigInteger = new BigInteger("0"), bppBigInteger = BigInteger.ONE;
      BigDecimal ppBigDecimal = new BigDecimal("0.1"), bppBigDecimal = new BigDecimal("0.2");
      LocalDate ppLocalDate = LocalDate.MIN, bppLocalDate = LocalDate.MAX;
      LocalDateTime ppLocalDateTime = LocalDateTime.MIN, bppLocalDateTime = LocalDateTime.MAX;
      OffsetDateTime ppOffsetDateTime = OffsetDateTime.MIN, bppOffsetDateTime = OffsetDateTime.MAX;
      ZonedDateTime ppZonedDateTime = ZonedDateTime.now(),
          bppZonedDateTime = ZonedDateTime.now().plus(1, ChronoUnit.MINUTES);
      String ppString = "a", bppString = "b";
    }

    @Comparison(propertyPath = "ppLong", basisPropertyPath = "bppLong")
    @Comparison(propertyPath = "ppInt", basisPropertyPath = "bppInt")
    @Comparison(propertyPath = "ppShort", basisPropertyPath = "bppShort")
    @Comparison(propertyPath = "ppByte", basisPropertyPath = "bppByte")
    @Comparison(propertyPath = "ppDouble", basisPropertyPath = "bppDouble")
    @Comparison(propertyPath = "ppFloat", basisPropertyPath = "bppFloat")
    @Comparison(propertyPath = "ppBigInteger", basisPropertyPath = "bppBigInteger")
    @Comparison(propertyPath = "ppBigDecimal", basisPropertyPath = "bppBigDecimal")
    @Comparison(propertyPath = "ppLocalDate", basisPropertyPath = "bppLocalDate")
    @Comparison(propertyPath = "ppLocalDateTime", basisPropertyPath = "bppLocalDateTime")
    @Comparison(propertyPath = "ppOffsetDateTime", basisPropertyPath = "bppOffsetDateTime")
    @Comparison(propertyPath = "ppZonedDateTime", basisPropertyPath = "bppZonedDateTime")
    @Comparison(propertyPath = "ppString", basisPropertyPath = "bppString")
    public static class ValidWhenLessThanBasisBean extends Bean {

    }
    
    @Comparison(propertyPath = "ppLong", basisPropertyPath = "bppLong", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppInt", basisPropertyPath = "bppInt", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppShort", basisPropertyPath = "bppShort", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppByte", basisPropertyPath = "bppByte", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppDouble", basisPropertyPath = "bppDouble", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppFloat", basisPropertyPath = "bppFloat", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppBigInteger", basisPropertyPath = "bppBigInteger", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppBigDecimal", basisPropertyPath = "bppBigDecimal", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppLocalDate", basisPropertyPath = "bppLocalDate", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppLocalDateTime", basisPropertyPath = "bppLocalDateTime", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppOffsetDateTime", basisPropertyPath = "bppOffsetDateTime", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppZonedDateTime", basisPropertyPath = "bppZonedDateTime", isValidWhenLessThanBasis = false)
    @Comparison(propertyPath = "ppString", basisPropertyPath = "bppString", isValidWhenLessThanBasis = false)
    public static class ValidWhenGreaterThanBasisBean extends Bean {

    }
    
    /** one test case for each kind of types */
    static class EqualBean {
      long ppLong = 0, bppLong = 0;
      Float ppFloat = 1.2F, bppFloat = 1.2F;
      BigDecimal ppBigDecimal = new BigDecimal("0.1"), bppBigDecimal = new BigDecimal("0.1");
      OffsetDateTime ppOffsetDateTime = OffsetDateTime.MIN, bppOffsetDateTime = OffsetDateTime.MIN;
      String ppString = "a", bppString = "a";
    }
    
    @Comparison(propertyPath = "ppLong", basisPropertyPath = "bppLong")
    @Comparison(propertyPath = "ppFloat", basisPropertyPath = "bppFloat")
    @Comparison(propertyPath = "ppBigDecimal", basisPropertyPath = "bppBigDecimal")
    @Comparison(propertyPath = "ppOffsetDateTime", basisPropertyPath = "bppOffsetDateTime")
    @Comparison(propertyPath = "ppString", basisPropertyPath = "bppString")
    public static class EqualAllowedBean extends EqualBean {
      
    }
    
    @Comparison(propertyPath = "ppLong", basisPropertyPath = "bppLong", allowsEqual = false)
    @Comparison(propertyPath = "ppFloat", basisPropertyPath = "bppFloat", allowsEqual = false)
    @Comparison(propertyPath = "ppBigDecimal", basisPropertyPath = "bppBigDecimal", allowsEqual = false)
    @Comparison(propertyPath = "ppOffsetDateTime", basisPropertyPath = "bppOffsetDateTime", allowsEqual = false)
    @Comparison(propertyPath = "ppString", basisPropertyPath = "bppString", allowsEqual = false)
    public static class EqualNotAllowedBean extends EqualBean {
      
    }
  }
  
  public static class EachAnnotation {
    static class Bean {
      private int one = 1;
      private int two = 2;
    }
    
    @LessThan(propertyPath = "one", baselinePropertyPath = "two")
    @LessThanOrEqualTo(propertyPath = "one", baselinePropertyPath = "two")
    @LessThanOrEqualTo(propertyPath = "one", baselinePropertyPath = "one")
    @GreaterThan(propertyPath = "two", baselinePropertyPath = "one")
    @GreaterThanOrEqualTo(propertyPath = "two", baselinePropertyPath = "one")
    @GreaterThanOrEqualTo(propertyPath = "one", baselinePropertyPath = "one")
    public static class Valid extends Bean {
      
    }
    
    @LessThan(propertyPath = "one", baselinePropertyPath = "one")
    @LessThan(propertyPath = "two", baselinePropertyPath = "one")
    @LessThanOrEqualTo(propertyPath = "two", baselinePropertyPath = "one")
    @GreaterThan(propertyPath = "one", baselinePropertyPath = "one")
    @GreaterThan(propertyPath = "one", baselinePropertyPath = "two")
    @GreaterThanOrEqualTo(propertyPath = "one", baselinePropertyPath = "two")
    public static class Invalid extends Bean {
      
    }
  }
  
  public static class DotContainingPropertyPaths {
    @LessThan(propertyPath = "number1.number", baselinePropertyPath = "number2.number")
    public static class Bean {
      private NumberBean number1 = new NumberBean(3);
      private NumberBean number2 = new NumberBean(2);

      private static class NumberBean {
        private int number;

        NumberBean(int number) {
          this.number = number;
        }
      }
    }
  }

  public static class NullPropertyPath {

    @LessThanOrEqualTo(propertyPath = "startDate", baselinePropertyPath = "endDate")
    public static class PropertyPathNullBean {
      private @Nullable LocalDate startDate = null;
      private LocalDate endDate = LocalDate.of(2025, 8, 1);
    }

    @LessThanOrEqualTo(propertyPath = "startDate", baselinePropertyPath = "endDate")
    public static class BaselinePropertyPathNullBean {
      private LocalDate startDate = LocalDate.of(2025, 8, 10);
      private @Nullable LocalDate endDate = null;
    }

    @LessThanOrEqualTo(propertyPath = "startDate", baselinePropertyPath = "endDate")
    public static class BothNullBean {
      private @Nullable LocalDate startDate = null;
      private @Nullable LocalDate endDate = null;
    }
  }

  /**
   * Uses typeConversionFromString = NUMBER so that an exception is thrown
   *     if an empty string is not skipped before the type conversion.
   */
  public static class EmptyPropertyPath {

    @GreaterThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class PropertyPathEmptyBean {
      private String amount = "";
      private String limit = "2,000";
    }

    @GreaterThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class BaselinePropertyPathEmptyBean {
      private String amount = "1,000";
      private String limit = "";
    }

    @GreaterThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class BothEmptyBean {
      private String amount = "";
      private String limit = "";
    }
  }

  public static class TypeConversionFromStringBeans {

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberConversionValid {
      private String amount = "1,000";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberConversionInvalid {
      private String amount = "3,000";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateConversionValid {
      private String startDate = "2001-01-01";
      private String endDate = "2001-12-31";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateConversionInvalid {
      private String startDate = "2001-12-31";
      private String endDate = "2001-01-01";
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberUnconvertiblePropertyPath {
      private String amount = "abc";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberOutOfLimits {
      // out of the limits of BigDecimalStringUtil: regarded as unconvertible
      private String amount = "1E999999999";
      private String limit = "9".repeat(1001);
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberUnconvertibleBaseline {
      private String amount = "3,000";
      private String limit = "1e";
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberBothUnconvertibleAndEqual {
      private String amount = "abc";
      private String limit = "abc";
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberEqualAfterConversion {
      private String amount = "1,000";
      private String limit = "1000";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateUnconvertiblePropertyPath {
      private String startDate = "2026-13-99";
      private String endDate = "2001-01-01";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateUnconvertibleBaseline {
      private String startDate = "2001-12-31";
      private String endDate = "2001/01/01";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateNotExist {
      private String startDate = "2026-02-30";
      private String endDate = "2026-03-31";
    }

    @LessThan(propertyPath = "startDate", baselinePropertyPath = "endDate", typeConversionDateFormat = "yyyy/M/d",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateWithFormat {
      private String startDate = "2026/1/5";
      private String endDate = "2026/1/31";
    }

    @LessThan(propertyPath = {"amount1", "amount2", "amount3"}, baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberMultiplePropertyPathsWithUnconvertible {
      private String amount1 = "1,000";
      private String amount2 = "abc";
      private String amount3 = "1,500";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = {"amount1", "amount2"}, baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberMultiplePropertyPathsInvalid {
      private String amount1 = "1,000";
      private String amount2 = "3,000";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = {"amount1", "amount2"}, baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberUnconvertibleAndComparisonInvalid {
      private String amount1 = "5,000";
      private String amount2 = "abc";
      private String limit = "2,000";
    }

    @LessThan(propertyPath = {"startDate1", "startDate2"}, baselinePropertyPath = "endDate",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.DATE)
    public static class DateMultiplePropertyPathsInvalid {
      private String startDate1 = "2001-01-01";
      private String startDate2 = "2002-01-01";
      private String endDate = "2001-12-31";
    }

    @LessThan(propertyPath = "rec.amount", baselinePropertyPath = "rec.limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class DotContainingUnconvertible {
      private Rec rec = new Rec();

      public static class Rec {
        private String amount = "abc";
        private String limit = "2,000";
      }
    }

    public static class NestedUnconvertible {
      @jakarta.validation.Valid
      private NumberUnconvertibleBaseline child = new NumberUnconvertibleBaseline();
    }

    @LessThan(propertyPath = "amount", baselinePropertyPath = "limit",
        typeConversionFromString = jp.ecuacion.lib.validation.constraints.enums.TypeConversionFromString.NUMBER)
    public static class NumberConversionNonStringField {
      private int amount = 1;
      private int limit = 2;
    }
  }
}
