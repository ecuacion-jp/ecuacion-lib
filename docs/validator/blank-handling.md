# Handling of null and Empty Strings in ecuacion-lib Validators

## Overview

The validators in `ecuacion-lib-validation` follow these rules for empty values (`null` and `""`).

| Validator | Empty values (`null` / `""`) |
| --- | --- |
| Validators that check the format or the value itself (`@PatternWithDescription`, `@IntegerString`, `@LessThan`, etc.) | **valid** |
| Conditional validators (`@XxxWhen`) that check the value itself (`@TrueWhen` / `@FalseWhen`, `@PatternWhen`, `@StringWhen`, `@ValueOfPropertyPathWhen` and their `Not` counterparts, `@NumberRangeWhen`, `@DateRangeWhen`, `@DigitsWhen`) | **valid** (both when the condition is satisfied and when the opposite is validated) |
| Validators whose purpose is to check emptiness (`@NotEmptyWhen` / `@EmptyWhen` / `@NotNullWhen` / `@NullWhen` / `@NotBlankWhen`, `@AllOrNoneEmpty`, etc.) | validated as their purpose |

To require a value, combine the validator with `@NotEmpty` (or `@NotEmptyWhen` / `@NotNullWhen` with the same condition for the conditional validators).

On the condition side of the conditional validators, `null` and `""` are evaluated as ordinary values
(see [Condition Side of Conditional Validators](#condition-side-of-conditional-validators)).

Treating `""` as valid is a different design from the Jakarta Validation standard.
The reasons are described below.

---

## Difference from Standard @Pattern

The standard `@Pattern` treats `null` as valid but `""` as invalid.
On the other hand, `@PatternWithDescription`, a custom validator provided by ecuacion-lib, treats `""` as valid in addition to `null`.

| Value | Standard `@Pattern` | ecuacion-lib `@PatternWithDescription` |
| ---- | --------------- | ------------------------- |
| `"abc123"`<br>(regex match) | valid | valid |
| `"ABC"`<br>(regex mismatch) | invalid | invalid |
| `null` | valid | valid |
| `""` | **invalid** | **valid** |

---

## Reasons for Treating Empty Strings as Valid

In web applications, `null` and `""` have different meanings.

- `""` = The field exists on the screen, and the user submitted it without entering anything
- `null` = The field does not exist on the screen (not included in the submitted data)

When the user submits without entering anything and `@Pattern` returns invalid,
the error "invalid format" is displayed.
However, if the field is required, the proper error should be "required" (from `@NotEmpty`),
and if the field is not required, the correct behavior is that no error occurs.

You could convert all submitted empty strings to `null` at once,
but then you could no longer distinguish between a field left empty on the screen and a field that does not exist on the screen at all.

For example, suppose an update process writes to the DB only the submitted values that are not `null`.
It is designed this way to keep the DB values of fields that are not on the screen (such as fields hidden by permissions or `disabled` fields).
If `""` is converted to `null`, a value the user cleared on the screen also becomes `null` and is not updated.
In other words, a value cleared on the screen is never removed from the DB.

Therefore, format-checking validators should not react to empty input (`""`).

This policy assumes that the input comes from a screen.
For input that does not go through a screen, such as a REST API, `""` is a value the sender sent intentionally, so you may want to treat it as invalid.

In that case, you can make empty strings invalid by combining the validator with `@NotEmpty` or a similar constraint.
If you want only `""` to be invalid while keeping `null` valid, combine it with `@Size(min = 1)`.

```java
@Size(min = 1)
@PatternWithDescription(regexp = "[0-9]+")
private String code;  // "" → violation of @Size, null → valid
```

Conversely, a validator that treats empty strings as invalid cannot be used where you want empty strings to be valid.
Treating empty strings as valid lets you handle both situations through combinations.

---

## Conditional Validators (@XxxWhen)

The conditional validators (`@XxxWhen`) that validate the value itself treat empty values (`null` and `""`) as valid in the same way:
`@TrueWhen` / `@FalseWhen`, `@PatternWhen` / `@NotPatternWhen`, `@StringWhen` / `@NotStringWhen`, `@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen`,
`@NumberRangeWhen`, `@DateRangeWhen` and `@DigitsWhen`.
This applies both when the condition is satisfied and when the opposite is validated with `oppositeWhenConditionNotSatisfied`.
`@TrueWhen` / `@FalseWhen` treat `null` as valid in the same way as `@AssertTrue` / `@AssertFalse` of Jakarta Validation.

To require a value while the condition is satisfied, combine the validator with `@NotEmptyWhen` with the same condition
(`@NotNullWhen` for `@TrueWhen` / `@FalseWhen`).
An empty input then gets the "required" message instead of a message like "must be one of ...".

```java
@StringWhen(propertyPath = "accountType", string = {"ADMIN", "OPERATOR"},
    conditionPropertyPath = "role", conditionValueState = ConditionValueState.NOT_EMPTY)
@NotEmptyWhen(propertyPath = "accountType",
    conditionPropertyPath = "role", conditionValueState = ConditionValueState.NOT_EMPTY)
```

`@NotEmptyWhen` / `@EmptyWhen` and the like are not included here, since their purpose is to check whether the value is empty.

---

## Condition Side of Conditional Validators

The rules above are for the validated values.
On the condition side of the conditional validators (`conditionPropertyPath`), `null` and `""` are **not** treated specially,
and they are evaluated as ordinary values.
The condition is not an input check but decides whether the validation runs, so the reasons above do not apply.

- `conditionValueString`: `null` and `""` are compared as ordinary values.
- `conditionValueBoolean`: `null` is neither `true` nor `false`.
- `conditionValuePatternRegexp`: `null` does not match any regular expression, and `""` is matched as it is.

To make an empty value a condition, specify it explicitly with `conditionValueState = NULL` / `EMPTY`.
To skip the validation when the condition value is empty, add the condition `conditionValueState = NOT_EMPTY` to `conditions`.
