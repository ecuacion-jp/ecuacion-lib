# Comparison Validators

## Overview

Comparison annotations validate the relative order of two fields. These are class-level annotations.

```java
@LessThan(
    propertyPath = "startDate",
    baselinePropertyPath = "endDate"
)
public class PeriodForm { ... }
```

Validation is skipped when either field is null or empty.

---

## List of Annotations

| Annotation | Relationship |
| ------------- | ---- |
| `@GreaterThan` | `propertyPath` > `baselinePropertyPath` |
| `@GreaterThanOrEqualTo` | `propertyPath` >= `baselinePropertyPath` |
| `@LessThan` | `propertyPath` < `baselinePropertyPath` |
| `@LessThanOrEqualTo` | `propertyPath` <= `baselinePropertyPath` |

---

## Key Attributes

### propertyPath — Source Field for Comparison

```java
propertyPath = "startDate"
```

Specifying multiple fields as an array compares each field against `baselinePropertyPath`.

### baselinePropertyPath — Reference Field

```java
baselinePropertyPath = "endDate"
```

### typeConversionFromString — Type Conversion from String

When a field value is stored as a string, type conversion is performed before comparison.

| `TypeConversionFromString` | Meaning |
| --------------------------- | ---- |
| `NONE` (default) | No conversion (compares numeric and date types directly) |
| `NUMBER` | Converts string to number before comparison |
| `DATE` | Converts string to date before comparison |

When a value cannot be converted (like `"abc"` for `NUMBER`, or `"2026-13-99"` for `DATE`), the values are not compared, and a format error is reported for the field whose value cannot be converted.
The message is the same as `@BigDecimalString` (`NUMBER`) or `@DateString` (`DATE`), and the strings accepted are also the same, so you don't have to add those validators to the fields.
To restrict the values to integers, you can add `@IntegerString` to the fields; in that case both messages are shown for a value which is not a number.

A number string longer than 1,000 characters, or with a large exponent like `1E999999999`, cannot be converted either (see [Limits of Number Strings](field.md#limits-of-number-strings)).
The date is parsed strictly, so a date which does not exist (like `2026-02-30`) cannot be converted.

```java
@LessThan(
    propertyPath = "startDateStr",
    baselinePropertyPath = "endDateStr",
    typeConversionFromString = TypeConversionFromString.DATE,
    typeConversionDateFormat = "yyyy/MM/dd"
)
```

### typeConversionDateFormat

The format to use when `typeConversionFromString = DATE`. Default is `"yyyy-MM-dd"`.

---

## Supported Types

Numeric types: `Long`, `Integer`, `Short`, `Byte`, `Double`, `Float`, `BigInteger`, `BigDecimal`

Date and time types: `LocalDate`, `LocalDateTime`, `LocalTime`, `OffsetDateTime`, `OffsetTime`,
`ZonedDateTime`, `Instant`, `Year`, `YearMonth`, `MonthDay`, `java.util.Date`, `java.util.Calendar`
and other `ChronoLocalDate`s like `JapaneseDate` (the same types as `@Future` / `@Past`)

Numbers, dates and times are compared by their order, not by `equals`.
`BigDecimal` `1.0` and `1.00`, or `OffsetDateTime`s with different offsets that represent the same
instant, are treated as equal.

String (`CharSequence` like `String` and `StringBuilder`): compared in Unicode code point order (the same as comparing UTF-8 bytes as unsigned
values). A string is less than a longer string that starts with it (e.g. `"a"` < `"ab"`).

---

## Usage Examples

### Date Order Check

```java
@LessThan(
    propertyPath = "startDate",
    baselinePropertyPath = "endDate"
)
public class EventForm { ... }
```

### Numeric Range Check

```java
@LessThanOrEqualTo(
    propertyPath = "minPrice",
    baselinePropertyPath = "maxPrice"
)
public class PriceRangeForm { ... }
```

### Comparing Dates Stored as Strings

```java
@LessThan(
    propertyPath = "startDateStr",
    baselinePropertyPath = "endDateStr",
    typeConversionFromString = TypeConversionFromString.DATE
)
public class SearchForm { ... }
```
