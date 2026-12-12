# Other Field Validators

## Overview

These are validators applied at the field level to individual fields.

---

## String Format Validators

Validates whether a value stored as a string can be converted to a specific type.

| Annotation | Validation Content |
| ------------- | -------- |
| `@IntegerString` | Must be an integer string within the range of `int` |
| `@LongString` | Must be an integer string within the range of `long` |
| `@BigDecimalString` | Must be a number string convertible to `BigDecimal` (fractions allowed) |
| `@DateString` | Must be a date string in the format specified by `format` (default `yyyy-MM-dd`) |
| `@BooleanString` | Must be a string convertible to `true` / `false` |

```java
public class SearchForm {
    @IntegerString
    private String page;

    @BigDecimalString
    private String price;

    @DateString(format = "yyyy/MM/dd")
    private String orderDate;

    @BooleanString
    private String includeArchived;
}
```

For the number validators, commas are removed before checking, so `1,234` is valid (the positions of the commas are not checked).

### Limits of Number Strings

`@BigDecimalString` accepts the strings `new BigDecimal(String)` can read (like `1.5`, `-0.5`, `+1` and `1E3`), within the following limits.

| Limit | Value | Example of an invalid value |
| ---- | ---- | ---- |
| Length (after commas are removed) | Up to 1,000 characters | A number of 1,001 digits |
| Absolute value of the scale | Up to 1,000 | `1E1001`, `1E-1001`, `1E999999999` |

The value is sent by end users, and reading a long number string takes time in proportion to the square of its length
(a string of hundreds of thousands of digits takes seconds).
A number with a large exponent like `1E999999999` is read quickly, but converting it in the application after the validation
(like `toPlainString()` or `setScale(2)`) would run out of memory or time.
The limits prevent such values from being accepted. They are not configurable, since they are far beyond the numbers used in practice.

The same limits apply wherever a string is read as a number:
`typeConversionFromString = NUMBER` of the [comparison validators](comparison.md), and `@NumberRangeWhen`, `@DigitsWhen` and `conditionValueRange` of the [conditional validators](when.md).
A value out of the limits is treated in the same way as a value which is not a number.

Note that `@DecimalMin` / `@DecimalMax` / `@Digits` of Jakarta Validation (Hibernate Validator) have no such limits for a `CharSequence`.
For them, limit the size of requests (like `server.tomcat.max-http-form-post-size` of Spring Boot).

`@DateString` parses the date strictly: a date which does not exist, like `2026-02-30` or `2026-13-01`, is invalid.
`format` is a pattern of `DateTimeFormatter`, and both `yyyy` and `uuuu` can be used for the year.

---

## SizeString — String Length

Validates that the string length is within the specified range (the string version of the standard `@Size`).

```java
@SizeString(min = 1, max = 100)
private String name;
```

| Attribute | Description | Default |
| ---- | ---- | ---------- |
| `min` | Minimum character count | `0` |
| `max` | Maximum character count | `Integer.MAX_VALUE` |

---

## EnumElement — Enum Value Check

Validates that the value is a valid element (`name()`) of the specified Enum.

```java
@EnumElement(enumClass = StatusEnum.class)
private String status;
```

Checks whether strings like `"ACTIVE"` or `"INACTIVE"` are defined in `StatusEnum`.

---

## Path Existence Validators — File / Directory Existence Check

Validates that a `String`, `java.io.File` or `java.nio.file.Path` value points to something that
actually exists on the file system.

| Annotation | Validation Content |
| ------------- | -------- |
| `@FileExists` | Must point to an existing regular file (a directory is invalid) |
| `@DirExists` | Must point to an existing directory (a regular file is invalid) |
| `@PathExists` | Must point to an existing file or directory (either is valid) |

```java
public class ImportForm {
    @FileExists
    private String sourceFilePath;

    @DirExists
    private Path outputDir;
}
```

**Do not annotate a field fed by untrusted (e.g. end-user) input.** Since the pass/fail result is
observable per request, an attacker could use it as an oracle to enumerate which paths exist on
the server's file system (e.g. probing `/etc/passwd` or internal application paths). Use these
only for trusted input such as configuration values or administrator-entered paths — the
`ImportForm` example above is realistic only when `sourceFilePath` / `outputDir` come from an
operator, not a public-facing upload form.

---

## FileExtension — File Extension Check

Validates that the file name extension of a `String`, `java.io.File` or `java.nio.file.Path`
value matches the one specified.

```java
@FileExtension("xlsx")
private String uploadedFileName;
```

- The extension may be specified with or without the leading dot (`"xlsx"` and `".xlsx"` are
  treated the same).
- The comparison is case-insensitive (`"report.XLSX"` matches `@FileExtension("xlsx")`).
- A file name with no extension at all (e.g. `"report"`) is invalid.

---

## ElementsNotEmpty — Array / Collection Non-Emptiness Check

Validates that an array, a `Collection` or a `Map` field has at least one element.

```java
@ElementsNotEmpty
private List<String> tags;
```

`null` and an array / `Collection` / `Map` of size `0` are both invalid.

`@NotEmpty` can check the same thing, but its message is shared with strings.
`@ElementsNotEmpty` exists to show a message suited to arrays and collections.
With `ecuacion-lib-validation-business-messages`, the message of `@NotEmpty` is for text inputs
(`is required`), and that of `@ElementsNotEmpty` is for lists (`must contain at least one item`).
Use `@NotEmpty` for strings and `@ElementsNotEmpty` for arrays, collections and maps.
