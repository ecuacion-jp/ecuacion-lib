# ecuacion-lib-validation

## What is it?

`ecuacion-lib-validation` provides customized validators for Jakarta Validation.

## Validators

| Category | Annotations |
| --- | --- |
| Conditional (When) | `@NotEmptyWhen`, `@EmptyWhen`, `@NotNullWhen`, `@NullWhen`, `@TrueWhen`, `@FalseWhen`, `@StringWhen`, `@NotStringWhen`, `@PatternWhen`, `@NotPatternWhen`, `@ValueOfPropertyPathWhen`, `@NotValueOfPropertyPathWhen`, `@NotBlankWhen`, `@NumberRangeWhen`, `@DateRangeWhen`, `@DigitsWhen` |
| Multi-field | `@AllOrNoneEmpty`, `@AllOrNoneNull`, `@AnyNotEmpty`, `@AnyEmpty`, `@AnyNotNull`, `@AnyNull` |
| Numeric comparison | `@GreaterThan`, `@GreaterThanOrEqualTo`, `@LessThan`, `@LessThanOrEqualTo` |
| Others | `@PatternWithDescription`, `@AssertTrueWithPropertyPath`, `@AssertTrueWithMethodName`, ... |

## Usage Examples

**Conditional (When)** — validate a field only when another field has a specific value:

```java
@NotEmptyWhen(
    propertyPath = "companyName",
    conditionPropertyPath = "type",
    conditionValueString = "CORPORATE"
)
public class RegistrationForm {
    private String type;
    private String companyName;  // required only when type == "CORPORATE"
}
```

**Multi-field** — validate relationships across multiple fields:

```java
@AllOrNoneEmpty(propertyPath = {"startDate", "endDate"})
public class SearchForm {
    private String startDate;  // both must be filled in, or both must be empty
    private String endDate;
}
```

**Numeric comparison** — compare values between two fields:

```java
@GreaterThan(propertyPath = "endDate", baselinePropertyPath = "startDate")
public class SearchForm {
    private String startDate;
    private String endDate;  // must be greater than startDate
}
```

## Dependent Ecuacion Libraries

### Automatically Loaded Libraries

- `ecuacion-lib-core`

### Manual Load Needed Libraries

(none)

### Optional Libraries

- `ecuacion-lib-validation-business-messages` — adds business-friendly English and Japanese messages
  (e.g. `is required`) for both Jakarta standard constraints and ecuacion-lib-validation
  constraints. Without it, neutral HV-aligned messages are used.

## Dependent External Libraries

### Automatically Loaded Libraries

- `jakarta.validation:jakarta.validation-api`
- `org.slf4j:slf4j-api`
- `org.apache.commons:commons-lang3`

### Manual Load Needed Libraries

- (If you use validation features, any `jakarta.validation:jakarta.validation-api` compatible Jakarta Validation implementation is needed. `org.hibernate.validator:hibernate-validator` and `org.glassfish:jakarta.el` are recommended.)
- (If you use `MailUtil` (in `ecuacion-lib-core`), `jakarta.mail:jakarta.mail-api` and any compatible Jakarta Mail implementation are needed. `org.eclipse.angus:angus-mail` is recommended.)
- (any `org.slf4j:slf4j-api` compatible logging implementation. `ch.qos.logback:logback-classic` is recommended.)

## Documentation

- Official reference documentation - [ecuacion-references-lib](https://references.ecuacion.jp/ecuacion-references-lib/public/showMarkdown/page?id=home)
- javadoc - [javadoc.io](https://javadoc.io/doc/jp.ecuacion.lib/ecuacion-lib-validation/latest/index.html)

## Installation

Check [Installation](https://github.com/ecuacion-jp/ecuacion-lib) part of `README` page in `ecuacion-lib`.  
The description of dependent `ecuacion` modules is as follows.

```xml
<dependency>
    <groupId>jp.ecuacion.lib</groupId>
    <artifactId>ecuacion-lib-validation</artifactId>
    <!-- Put the latest release version -->
    <version>x.x.x</version>
</dependency>
```
