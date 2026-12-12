# Conditional Validators

## Overview

When annotations express conditional rules such as "when `conditionPropertyPath` is in a certain state,
`propertyPath` must satisfy a certain condition." These are class-level annotations.

```java
// When applying as a corporation (corporate is true), companyName must not be empty
@NotEmptyWhen(
    propertyPath = "companyName",
    conditionPropertyPath = "corporate",
    conditionValueBoolean = true
)
public class ApplicationForm { ... }
```

---

## Key Attributes

These attributes are required and common to all When annotations.

### propertyPath — Field to Validate

```java
propertyPath = "agreedToTerms"            // Single field
propertyPath = {"startDate", "endDate"}   // Multiple fields validated with the same rule
```

### conditionPropertyPath — Condition Field

The field name used for evaluating the condition. Nested fields can also be specified.
To specify multiple conditions, use `conditions` (see [Multiple Conditions](#conditions--multiple-conditions-and)) instead.

```java
conditionPropertyPath = "accountType"
conditionPropertyPath = "address.country"
```

### conditionValueXxx — Condition Value

Specifies the state of the `conditionPropertyPath` field that triggers validation,
using an attribute named `conditionValueXxx`
(for example, `conditionValueBoolean = true` to validate when `conditionPropertyPath` is `true`).
See [Specifying the Condition Value](#specifying-the-condition-value) for details.

---

## Validators and Examples

### List of Validators

The When annotations are listed below. They differ in what they validate for `propertyPath`.

| Annotation | Condition that `propertyPath` Must Satisfy | Specific Attributes |
| ------------- | ------------------------------- | ------------- |
| `@TrueWhen` | Must be `true` | None |
| `@FalseWhen` | Must be `false` | None |
| `@NullWhen` | Must be `null` | None |
| `@NotNullWhen` | Must not be `null` | None |
| `@EmptyWhen` | Must be empty (null or empty string (`""`); other `CharSequence`s like `StringBuilder` are also empty when their length is 0) | None |
| `@NotEmptyWhen` | Must not be empty (targets `CharSequence`, as with `@NotEmpty`) | None |
| `@NotBlankWhen` | Must not be blank (`null`, empty or whitespace only; as with `@NotBlank`) | None |
| `@PatternWhen` | Must match a regular expression | `regexp`, `description` |
| `@NotPatternWhen` | Must not match a regular expression | `regexp`, `description` |
| `@StringWhen` | Must be one of the specified strings | `string` |
| `@NotStringWhen` | Must not be any of the specified strings | `string` |
| `@ValueOfPropertyPathWhen` | Must have the same value as another field | `valuePropertyPath` |
| `@NotValueOfPropertyPathWhen` | Must have a different value from another field | `valuePropertyPath` |
| `@NumberRangeWhen` | Must be a number within the range (as with `@DecimalMin` / `@DecimalMax`) | `min`, `max`, `minInclusive`, `maxInclusive` |
| `@DateRangeWhen` | Must be a date or time within the range (as with `@Future` / `@Past`) | `min`, `max`, `minInclusive`, `maxInclusive`, `format` |
| `@DigitsWhen` | Must be a number within the numbers of digits (as with `@Digits`) | `integer`, `fraction` |

`@TrueWhen` / `@FalseWhen`, `@PatternWhen` / `@NotPatternWhen`, `@StringWhen` / `@NotStringWhen`, `@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen`,
`@NumberRangeWhen`, `@DateRangeWhen` and `@DigitsWhen` treat empty values (`null` and `""`) as valid, also when the opposite is validated with `oppositeWhenConditionNotSatisfied`.
To require a value, combine them with `@NotEmptyWhen` (`@NotNullWhen` for `@TrueWhen` / `@FalseWhen`) with the same condition
(see [Handling of null and Empty Strings](blank-handling.md)).

`@NumberRangeWhen` and `@DigitsWhen` read a `CharSequence` value as a number with the same limits as `@BigDecimalString` (see [Limits of Number Strings](field.md#limits-of-number-strings)).
A value out of the limits is invalid, also when the opposite is validated.

### Examples

Positive and negative pairs (such as `@TrueWhen` and `@FalseWhen`) are shown in one example.
The negative one only reverses what is validated, and is written in the same way.
The examples use the simple `conditionValueBoolean` / `conditionValueState` for the condition value
(see [Specifying the Condition Value](#specifying-the-condition-value) for details).

#### @TrueWhen / @FalseWhen

```java
// When a coupon code is entered, agreement to the coupon terms (agreedToCouponTerms) must be true
@TrueWhen(
    propertyPath = "agreedToCouponTerms",
    conditionPropertyPath = "couponCode",
    conditionValueState = ConditionValueState.NOT_EMPTY
)
public class OrderForm { ... }
```

#### @NullWhen / @NotNullWhen

```java
// When delivery is requested (needsDelivery is true), the delivery date (deliveryDate) must not be null
@NotNullWhen(
    propertyPath = "deliveryDate",
    conditionPropertyPath = "needsDelivery",
    conditionValueBoolean = true
)
public class OrderForm { ... }
```

#### @EmptyWhen / @NotEmptyWhen / @NotBlankWhen

```java
// When applying as an individual (corporate is false), companyName must be empty
@EmptyWhen(
    propertyPath = "companyName",
    conditionPropertyPath = "corporate",
    conditionValueBoolean = false
)
public class ApplicationForm { ... }
```

`@NotBlankWhen` is written in the same way. As with `@NotBlank`, it also treats a string of whitespace only as blank.

#### @PatternWhen / @NotPatternWhen

```java
// When the address is domestic (domestic is true), postalCode must be a 7-digit number
@PatternWhen(
    propertyPath = "postalCode",
    regexp = "\\d{7}",
    description = "7-digit number",
    conditionPropertyPath = "domestic",
    conditionValueBoolean = true
)
public class AddressForm { ... }
```

When `description` is specified, the error message shows it instead of the regular expression.
It is looked up in `ValidationMessagesPatternDescriptions.properties`, and the specified string itself is shown when the key does not exist.
When it is omitted, the regular expression itself is shown.

The whole value must match `regexp` (full match), in the same way as `@Pattern` and `@PatternWithDescription`.
To match a part of the value, wrap it with `.*` (like `.*[0-9]+.*`).

`regexp` is matched against a value that may come from end-user input. Avoid patterns prone to catastrophic
backtracking (e.g. nested quantifiers like `(a+)+`), which can make matching take exponential time on a crafted input.

#### @StringWhen / @NotStringWhen

```java
// When applying as a corporation (corporate is true), plan must be "BUSINESS" or "ENTERPRISE"
@StringWhen(
    propertyPath = "plan",
    string = {"BUSINESS", "ENTERPRISE"},
    conditionPropertyPath = "corporate",
    conditionValueBoolean = true
)
public class ApplicationForm { ... }
```

The error message shows the values of `string` (`... must be one of 'BUSINESS', 'ENTERPRISE' when ...`).
When `valueDisplayStringPropertyPath` is specified, the value of that field is shown instead, in the same way as
[conditionValueDisplayStringPropertyPath](#conditionvaluedisplaystringpropertypath--display-name-of-the-condition-value)
(useful when the values of `string` are codes whose labels are shown on the screen).

#### @ValueOfPropertyPathWhen / @NotValueOfPropertyPathWhen

```java
// When changing the password (changesPassword is true), confirmPassword must be the same as newPassword
@ValueOfPropertyPathWhen(
    propertyPath = "confirmPassword",
    valuePropertyPath = "newPassword",
    conditionPropertyPath = "changesPassword",
    conditionValueBoolean = true
)
public class AccountSettingsForm { ... }
```

The error message shows the value of `valuePropertyPath` (`... must be 'Admin' when ...`).
When `valueDisplayStringPropertyPath` is specified, the value of that field is shown instead, in the same way as
[conditionValueDisplayStringPropertyPath](#conditionvaluedisplaystringpropertypath--display-name-of-the-condition-value)
(useful when the value is a code whose label is shown on the screen).
When the field of `valuePropertyPath` is set to `hideValue()` (like a password), its item name is shown instead of its value
(`... must be the same value as 'new password' when ...`; see [Item](../item/item.md)).

#### @NumberRangeWhen

```java
// When paying in installments (installment is true), the number of payments must be 2 or more and 24 or less
@NumberRangeWhen(
    propertyPath = "numberOfPayments",
    min = "2",
    max = "24",
    conditionPropertyPath = "installment",
    conditionValueBoolean = true
)
public class PaymentForm { ... }
```

`min` / `max` are read with `new BigDecimal(String)`. Specify one or both of them.
Each bound is inclusive by default; set `minInclusive = false` / `maxInclusive = false` to exclude it.
The field can be a number (`BigDecimal`, `BigInteger`, `Long`, `Integer`, `Short`, `Byte`, `Double`, `Float`)
or a `CharSequence`, which is read as a number in the same way as `@DecimalMin` (commas are not removed).
A value which cannot be read as a number is invalid.
With `oppositeWhenConditionNotSatisfied`, the value must be out of the range when the condition is not met.

#### @DateRangeWhen

```java
// When reserving (reserves is true), the reservation date must be tomorrow or later
@DateRangeWhen(
    propertyPath = "reservationDate",
    min = "now+P1D",
    conditionPropertyPath = "reserves",
    conditionValueBoolean = true
)
public class ReservationForm { ... }
```

`min` / `max` are dates or times in the ISO 8601 format (like `"2025-04-01"` or `"2025-04-01T09:00:00"`), or `"now"`.
`"now"` is today for `LocalDate`, the current time for `LocalTime` and the current date and time for the other types,
obtained from the `ClockProvider` of Jakarta Validation as with `@Future`.
An amount in the ISO 8601 format can be added to `"now"`, like `"now+P1D"` (tomorrow), `"now-P18Y"` (18 years ago) or `"now+PT1H"` (an hour later).

| Standard constraint | `@DateRangeWhen` |
| ------------------- | ---------------- |
| `@Future` | `min = "now", minInclusive = false` |
| `@FutureOrPresent` | `min = "now"` |
| `@Past` | `max = "now", maxInclusive = false` |
| `@PastOrPresent` | `max = "now"` |

The field can be `LocalDate`, `LocalDateTime`, `LocalTime`, `OffsetDateTime`, `ZonedDateTime`, `Instant` or a `CharSequence`.
A `CharSequence` is read with `format` (default `yyyy-MM-dd`; strictly, as with `@DateString`),
as a `LocalDateTime` when the format has the time. `min` / `max` are written in the ISO 8601 format even then.

With a range from `"now"` to one side, the message is the same as that of `@Future` and the like (`... must be a future date when ...`).
A bound with an amount (like `"now+P1D"`) is shown as the date and time it means, and date-times are shown without `T` (`2025-04-01 11:00:00`).

#### @DigitsWhen

```java
// When paying in a foreign currency (foreignCurrency is true), the amount must have at most 7 integer digits and 2 fraction digits
@DigitsWhen(
    propertyPath = "amount",
    integer = 7,
    fraction = 2,
    conditionPropertyPath = "foreignCurrency",
    conditionValueBoolean = true
)
public class PaymentForm { ... }
```

The value is checked in the same way as `@Digits` (trailing zeros of the fraction part are not counted).
The field can be a `Number` or a `CharSequence`.

### Correspondence with the Standard Constraints

The When annotations which correspond to the Jakarta Validation standard constraints are as follows.

| Standard constraint | When annotation |
| ------------------- | --------------- |
| `@Null` / `@NotNull` | `@NullWhen` / `@NotNullWhen` |
| `@NotEmpty` | `@NotEmptyWhen` (and `@EmptyWhen` for the opposite) |
| `@NotBlank` | `@NotBlankWhen` |
| `@AssertTrue` / `@AssertFalse` | `@TrueWhen` / `@FalseWhen` |
| `@Pattern` | `@PatternWhen` / `@NotPatternWhen` |
| `@Min` / `@Max` / `@DecimalMin` / `@DecimalMax` / `@Positive` / `@PositiveOrZero` / `@Negative` / `@NegativeOrZero` | `@NumberRangeWhen` |
| `@Future` / `@FutureOrPresent` / `@Past` / `@PastOrPresent` | `@DateRangeWhen` |
| `@Digits` | `@DigitsWhen` |
| `@Size` | None (see below) |
| `@Email` | None (see below) |

Ranges can also be used for the condition (see [conditionValueRange](#conditionvaluerange--range)).

Some constraints have no When annotation on purpose:

- **`@Email`**: what is a valid e-mail address differs among applications, and `@PatternWhen` can be used for it.
- **`@Size`**: not provided for now. For a string, `@PatternWhen` (like `regexp = ".{2,10}"`) can be used.
- **The `false` version of `@AssertTrueWithPropertyPath`**: `@FalseWhen` covers it.
- **The condition side of `@Digits`**: there are few cases which decide whether to validate by the number of digits.
- **`@NotBlank` for multiple fields (like `@AnyNotBlank`)**: `@AnyNotEmpty` and the like can be used;
  add them if requested.

---

## Specifying the Condition Value

Specifies the state of the `conditionPropertyPath` field that triggers validation,
using exactly one of the following attributes.

| Condition | Attribute to Set |
| --------- | ---------------- |
| Is `null` | `conditionValueState = ConditionValueState.NULL` |
| Is not `null` | `conditionValueState = ConditionValueState.NOT_NULL` |
| Is empty (null or empty string (`""`); other `CharSequence`s like `StringBuilder` are also empty when their length is 0) | `conditionValueState = ConditionValueState.EMPTY` |
| Is not empty | `conditionValueState = ConditionValueState.NOT_EMPTY` |
| Is `true` | `conditionValueBoolean = true` |
| Is `false` | `conditionValueBoolean = false` |
| Is one of the specified strings | `conditionValueString` |
| Matches a regular expression | `conditionValuePatternRegexp` |
| Has the same value as another field | `conditionValuePropertyPath` |
| Is within a range of numbers or dates | `conditionValueRange` |

Setting more than one of these attributes at the same time, or setting none of them, is an error.

### conditionValueState — Null or Empty

```java
// When note is empty, noteReason must be empty
@EmptyWhen(
    propertyPath = "noteReason",
    conditionPropertyPath = "note",
    conditionValueState = ConditionValueState.EMPTY
)
```

### conditionValueBoolean — True or False

The `conditionPropertyPath` field must be `boolean` / `Boolean`.
A `null` `Boolean` is treated as neither `true` nor `false` (with `conditionValueBoolean = true` the condition is not met,
and with `conditionOperator = NOT_EQUAL_TO` added it is met). To use `null` itself as the condition, use `conditionValueState = ConditionValueState.NULL`.

The datatype is an array only to express "not specified". Specify exactly one value (two or more values, like `{true, false}`, cause an error).
To use "`true` or `false` (not `null`)" as the condition, use `conditionValueState = ConditionValueState.NOT_NULL`.

```java
// When sendsMail is true, mailAddress must not be empty
@NotEmptyWhen(
    propertyPath = "mailAddress",
    conditionPropertyPath = "sendsMail",
    conditionValueBoolean = true
)
```

### conditionValueString — Specified Strings

The condition is met when the value equals the specified string. When multiple strings are specified,
the condition is met when the value equals one of them.
The `conditionPropertyPath` field must be a `CharSequence` (like `String`).

```java
// When role is "ADMIN", adminCode must not be empty
@NotEmptyWhen(
    propertyPath = "adminCode",
    conditionPropertyPath = "role",
    conditionValueString = "ADMIN"
)

// When role is "ADMIN" or "OPERATOR", adminCode must not be empty
@NotEmptyWhen(
    propertyPath = "adminCode",
    conditionPropertyPath = "role",
    conditionValueString = {"ADMIN", "OPERATOR"}
)
```

### conditionValuePatternRegexp — Regular Expression

The `conditionPropertyPath` field must be a `CharSequence` (like `String`).
The whole value must match the regular expression (full match). To match a part of the value, wrap it with `.*`.

`null` and `""` are evaluated as ordinary values: `null` does not match any regular expression, and `""` is matched as it is.
So with `conditionOperator = NOT_EQUAL_TO`, the condition is satisfied when the value is `null`
(see [Handling of null and Empty Strings](blank-handling.md)).

```java
// When phone is a mobile phone number, smsConsentAgreed must be true
@TrueWhen(
    propertyPath = "smsConsentAgreed",
    conditionPropertyPath = "phone",
    conditionValuePatternRegexp = "^(070|080|090).*",
    conditionValuePatternDescription = "mobile phone number"
)
// → When 'phone number' matches 'mobile phone number' ...
```

`conditionValuePatternDescription` specifies a user-facing description to display in error messages instead of the regular expression.
If omitted, the regular expression is displayed as-is (in the example above, "When 'phone number' matches '^(070|080|090).*' ...").
It plays the same role as `description` of `@PatternWithDescription`:
you can also specify a key defined in `ValidationMessagesPatternDescriptions.properties`
to show a localized description, and the specified string itself is displayed when the key does not exist
(see [@PatternWithDescription](pattern-with-description.md)).
Keys in `item_names.properties` are not used.

As with `regexp`, avoid patterns prone to catastrophic backtracking
(see [@PatternWhen / @NotPatternWhen](#patternwhen--notpatternwhen)).

### conditionValuePropertyPath — Value of Another Field

The condition is met when the value equals the value of another field. When the other field is an array,
the condition is met when the value equals one of its elements.

```java
// When the start date (startDate) is the same as the application date (applicationDate),
// that is, when the service starts on the day of application,
// agreement to the same-day start (agreedToSameDayStart) must be true
@TrueWhen(
    propertyPath = "agreedToSameDayStart",
    conditionPropertyPath = "startDate",
    conditionValuePropertyPath = "applicationDate"
)
```

The error message shows the value of the other field.
When the other field is set to `hideValue()` (like a password), its item name is shown instead (see [Item](../item/item.md)).

### conditionValueRange — Range

The condition is met when the value is within the range specified with `@ConditionRange`
(out of the range with `conditionOperator = NOT_EQUAL_TO`).
Specify `min`, `max` or both. Each bound is inclusive by default (`minInclusive` / `maxInclusive`).

```java
// When the age is 18 or older and under 65, the occupation must not be empty
@NotEmptyWhen(
    propertyPath = "occupation",
    conditionPropertyPath = "age",
    conditionValueRange = @ConditionRange(min = "18", max = "65", maxInclusive = false)
)

// When the birth date is 18 years ago or earlier (that is, the person is an adult), the consent of a parent is not required
@NullWhen(
    propertyPath = "parentConsent",
    conditionPropertyPath = "birthDate",
    conditionValueRange = @ConditionRange(max = "now-P18Y")
)
```

Whether the range is of numbers or of dates is decided by the type of the `conditionPropertyPath` field,
and the bounds are written in the same way as `@NumberRangeWhen` / `@DateRangeWhen` (including `"now"`).
For a `CharSequence` field, the value is read as a number when the bounds are numbers, and otherwise as a date (or date-time) in the ISO 8601 format.
As with `conditionValuePatternRegexp`, `null` and a value which cannot be read (like `""`) are not within the range,
so with `NOT_EQUAL_TO` the condition is met when the value is `null`.
A number string out of the [limits](field.md#limits-of-number-strings) (like `1E999999999`) cannot be read either.
In the message, `"now"` (with or without an amount) is shown as the date and time it means (`When 'birth date' is on or before 2007-04-01 ...`).

---

## Other Features

### conditionOperator — Inverting the Condition

| `ConditionOperator` | Meaning |
| ------------------- | ---- |
| `EQUAL_TO` (default) | Validates when the condition is met |
| `NOT_EQUAL_TO` | Validates when the condition is not met |

```java
// When confirmed is not true, reason must not be empty
@NotEmptyWhen(
    propertyPath = "reason",
    conditionPropertyPath = "confirmed",
    conditionValueBoolean = true,
    conditionOperator = ConditionOperator.NOT_EQUAL_TO
)
```

### oppositeWhenConditionNotSatisfied — Validating the Opposite When the Condition Is Not Met

When `oppositeWhenConditionNotSatisfied` is set to `true`, the opposite is validated when the condition is not met.
Default is `false`, and nothing is validated when the condition is not met.

| Annotation | Validation When the Condition Is Not Met |
| ------------- | -------------------------- |
| `@TrueWhen` | Must be `false` |
| `@FalseWhen` | Must be `true` |
| `@NullWhen` | Must not be `null` |
| `@NotNullWhen` | Must be `null` |
| `@EmptyWhen` | Must not be empty |
| `@NotEmptyWhen` | Must be empty |
| `@PatternWhen` | Must not match the regular expression |
| `@NotPatternWhen` | Must match the regular expression |
| `@StringWhen` | Must not be any of the specified strings |
| `@NotStringWhen` | Must be one of the specified strings |
| `@ValueOfPropertyPathWhen` | Must have a different value from another field |
| `@NotValueOfPropertyPathWhen` | Must have the same value as another field |

```java
// When sendsMail is true, mailAddress must not be empty; otherwise it must be empty
@NotEmptyWhen(
    propertyPath = "mailAddress",
    conditionPropertyPath = "sendsMail",
    conditionValueBoolean = true,
    oppositeWhenConditionNotSatisfied = true
)
// → 'mail address' must not be empty when 'send mail' is true, and empty otherwise.
```

### conditions — Multiple Conditions (AND)

To specify two or more conditions, list `@Condition` annotations in `conditions` instead of using
`conditionPropertyPath` and the other `condition*` attributes. Validation is executed
**when all the conditions are met** (AND).

```java
@NotEmptyWhen(propertyPath = "otherTypeDetail", conditions = {
    @Condition(propertyPath = "type", valueString = "OTHER"),
    @Condition(propertyPath = "status", valueState = ConditionValueState.NOT_EMPTY)})
// → must not be empty when 'type' is 'OTHER' and 'status' is not empty
```

Each attribute of `@Condition` has the same meaning as the When annotation's attribute of the same
name with the `condition` prefix (`propertyPath`, `operator`, `valueString`, `valuePatternRegexp`,
`valuePatternDescription`, `valuePropertyPath`, `valueBoolean`, `valueState`,
`valueDisplayStringPropertyPath`).

- Setting `conditions` together with `conditionPropertyPath` or the other `condition*` attributes
  is an error. Setting neither of them is also an error.
- OR conditions are not supported (Java annotations cannot nest themselves, so arbitrary logical
  expressions cannot be expressed). For OR, put multiple When annotations instead.
- When `oppositeWhenConditionNotSatisfied` is `true`, the opposite is validated
  unless all the conditions are met (that is, when at least one of them is not met).

### conditionValueDisplayStringPropertyPath — Display Name of the Condition Value

For `conditionValueString` / `conditionValuePropertyPath`, displays the value of another field in error messages
instead of the condition value. If omitted, the condition value (the specified string or the value of the other field) is displayed as-is.

The value to display is looked up as a key in the `messages` / `item_names` / `enum_names` / `constants` properties files,
and the value itself is displayed when the key does not exist.

```java
@NotEmptyWhen(
    propertyPath = "cancelReason",
    conditionPropertyPath = "status",
    conditionValueString = "9",
    conditionValueDisplayStringPropertyPath = "cancelledStatusName"  // the value is "Cancelled"
)
// Omitted   → ... when 'status' is '9'
// Specified → ... when 'status' is 'Cancelled'
```

When there are multiple condition values, make the display name field an array with the same number of elements
in the same order as the condition values.
To display a single display name summarizing all the condition values, you can also use a single value instead of an array.
When the number of display names is neither the number of condition values nor 1, it is a misconfiguration and an exception is thrown
when the error message is built (which display name corresponds to which value, that is, the order, cannot be checked).
The same applies to `valueDisplayStringPropertyPath` of `@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen` and `@StringWhen` / `@NotStringWhen`.
