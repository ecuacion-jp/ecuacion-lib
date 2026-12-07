# ConstraintViolation

## Overview

`ConstraintViolation` is a class that represents the result of Jakarta Validation (formerly Bean Validation).
When an object annotated with Jakarta Validation annotations (`@NotNull`, `@Size`, etc.) is validated,
a `ConstraintViolation` is generated for each violation.

In ecuacion-lib, this result is added to `Violations` using `violations.addAll()`.

---

## violations.addAll() — Adding ConstraintViolations

Jakarta Validation returns a `Set<ConstraintViolation<T>>` when validation is performed.
Add this to `Violations` using `violations.addAll()`.

```java
Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
violations.addAll(validator.validate(someForm));
```

When specifying validation groups:

```java
violations.addAll(validator.validate(someForm, GroupA.class, GroupB.class));
```

---

## Violations.validate() — Shorthand

This is a shorthand that combines the validation and addition described above.

```java
// Standard way
violations.addAll(validator.validate(someObject));

// Equivalent shorthand
violations.validate(someObject);
violations.validate(someObject, GroupA.class);  // With group specification
```

---

## Violations of Method Validation

Besides validating beans, Jakarta Validation validates the parameters and the return values of
methods and constructors (method validation, `ExecutableValidator`). Services with Spring's
`@Validated` and the parameters of Spring MVC controllers are validated by this feature.

```java
@Validated
@Service
public class BookingService {
  public void register(@Valid BookingForm form, @NotBlank String note) { ... }
}
```

The root bean of a violation of method validation is the object the method belongs to
(`BookingService` in the example above), and its path is like "method.parameter.item"
(like `register.form.checkIn`). ecuacion-lib handles these violations in the same way as
violations of bean validation. You can pass Spring's `ConstraintViolationException`
or a `Set` of the violations to `ExceptionUtil.getMessageList` as it is.

```java
try {
  bookingService.register(form, note);
} catch (ConstraintViolationException ex) {
  List<String> messages = ExceptionUtil.getMessageList(ex, locale, true);
}
```

The violations are linked to items as follows.

| Where the violation is | Item | Example of the item name key (`itemNameKey`) |
| --- | --- | --- |
| In a bean of a parameter or the return value with `@Valid` (including elements like `List<@Valid Form>`) | The item of the bean (the same as bean validation) | `bookingForm.checkIn` |
| A constraint placed at a parameter itself (`@NotBlank String note`) | The parameter | `bookingService.note` |
| The others (the return value itself, a cross-parameter constraint, an element of values like `List<@NotBlank String>`, a parameter of a constructor) | None (the message without item names is used) | — |

The names of parameters are available only when the class is compiled with `-parameters`.
Otherwise they are like `arg1`, and the item name key is `bookingService.arg1`
(`-parameters` is set when you use Spring Boot's `spring-boot-starter-parent`).

To convert a violation to the form of a violation of bean validation by yourself,
use `ConstraintViolationUtil.toBeanViolation`.
