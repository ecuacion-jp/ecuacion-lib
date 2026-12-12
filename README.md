# ecuacion-lib

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://www.oracle.com/java/technologies/downloads/)
[![Java CI](https://github.com/ecuacion-jp/ecuacion-lib/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ecuacion-jp/ecuacion-lib/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/ecuacion-jp/ecuacion-lib/branch/main/graph/badge.svg)](https://codecov.io/gh/ecuacion-jp/ecuacion-lib)
[![GitHub Release](https://img.shields.io/github/v/release/ecuacion-jp/ecuacion-lib)](https://github.com/ecuacion-jp/ecuacion-lib/releases)
[![Maven Central](https://img.shields.io/maven-central/v/jp.ecuacion.lib/ecuacion-lib-validation.svg)](https://search.maven.org/artifact/jp.ecuacion.lib/ecuacion-lib-validation)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0)

## What is it?

Jakarta Validation is powerful — but it can't express conditional logic out of the box.
"This field is required only when that field equals `CORPORATE`" typically means writing
a custom class-level validator for every case.

`ecuacion-lib-validation` solves this with annotation-based validators:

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

**What's included in `ecuacion-lib-validation`:**

- Conditional validators (`@NotEmptyWhen`, `@EmptyWhen`, `@TrueWhen`, ...)
- Multi-field validators (`@AllOrNoneEmpty`, `@AnyNotEmpty`, ...)
- Numeric comparison validators (`@GreaterThan`, `@LessThan`, ...)
- Additional Jakarta Validation constraints (`@PatternWithDescription`, `@AssertTrueWithMethodName`, ...)

**Optional: `ecuacion-lib-validation-processor`**

An annotation processor which checks the property paths of the constraints (like `propertyPath = "checkIn"`)
at compile time, so a typo or a renamed field is a compile error.
See [Guarding propertyPath Against Renames](docs/validator/property-path-safety.md).

**Optional: `ecuacion-lib-validation-business-messages`**

Adds business-friendly messages (e.g. `is required`) for both Jakarta standard
and ecuacion-lib-validation constraints. Without it, neutral Hibernate-Validator-aligned messages are used.

`ecuacion-lib` and other ecuacion libraries, utilities and apps depend fully on `Jakarta EE`.
`Jakarta EE 11` compatible, which is also compatible with `Spring Boot 3` and `4`.

## Supported Languages

Messages (validation messages, item-name-related messages, etc.) are provided in the following languages.
The language is chosen from the `Locale` passed to ecuacion-lib.

| Language | Locale | Language | Locale |
| --- | --- | --- | --- |
| English (default) | `en` | Japanese | `ja` |
| Arabic | `ar` | Azerbaijani | `az` |
| Bengali | `bn` | Chinese (Simplified) | `zh` |
| Chinese (Traditional) | `zh_Hant` (also used for `zh_TW`, `zh_HK`, `zh_MO`) | Czech | `cs` |
| Danish | `da` | Dutch | `nl` |
| Filipino | `fil` | French | `fr` |
| German | `de` | Gujarati | `gu` |
| Hindi | `hi` | Hungarian | `hu` |
| Indonesian | `id` | Italian | `it` |
| Kannada | `kn` | Korean | `ko` |
| Malay | `ms` | Malayalam | `ml` |
| Marathi | `mr` | Mongolian | `mn` |
| Persian | `fa` | Polish | `pl` |
| Portuguese | `pt` | Romanian | `ro` |
| Russian | `ru` | Slovak | `sk` |
| Spanish | `es` | Tamil | `ta` |
| Telugu | `te` | Thai | `th` |
| Turkish | `tr` | Ukrainian | `uk` |
| Vietnamese | `vi` | | |

Translations other than English and Japanese are based on machine translation and may contain unnatural expressions.
Corrections and new languages are welcome via pull requests. See [Contributing](#contributing).

## Versioning

This project follows the spirit of [Semantic Versioning](https://semver.org/). Major version increments indicate breaking changes.

## System Requirements

- JDK 21 or above.

## Documentation

- Official reference documentation - [ecuacion-lib reference](https://ecuacion-jp.github.io/ecuacion-lib/)
- javadoc - [javadoc.io](https://javadoc.io/doc/jp.ecuacion.lib/)

## Installation

1. Add the required `ecuacion` modules to your `pom.xml`.
   (The following is an example for the `ecuacion-lib-validation` module. Check the `Installation` section of the `README` in the module you want to add to your project.)

    ```xml
    <dependency>
        <groupId>jp.ecuacion.lib</groupId>
        <artifactId>ecuacion-lib-validation</artifactId>
        <!-- Put the latest release version -->
        <version>x.x.x</version>
    </dependency>
    ```

2. Add the required external modules to your `pom.xml`.
   (Check the `Dependent External Libraries > Manual Load Needed Libraries` section of the `README` in the module you want to add to your project.)

## Contributing

Contributions are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) for how to report bugs, suggest features, and submit pull requests.
