# ExceptionUtil

`ExceptionUtil` (`jp.ecuacion.lib.core.util.ExceptionUtil`) is a utility class for
extracting message strings from exceptions.
It is used when implementing custom exception handlers.

---

## Separating Validation from Message Generation

In standard Jakarta Validation, messages are generated at the moment `validator.validate(...)` is called.
`ConstraintViolation.getMessage()` simply returns the pre-generated string.

```java
// Standard case: message is generated at the same time as validate
Set<ConstraintViolation<Account>> set = validator.validate(account);
set.forEach(v -> System.out.println(v.getMessage())); // Already converted to string
```

This means that for multilingual systems that switch the locale per user,
you need to pass `Locale` as an argument to service layer methods.

```java
// Forced to bring locale into the service layer
public void createAccount(Account account, Locale locale) {
    ValidatorFactory factory = Validation.byDefaultProvider().configure()
        .messageInterpolator(new LocaleSpecificMessageInterpolator(locale))
        .buildValidatorFactory();
    ...
}
```

### Solution: Separate Validation from Message Generation

1. Validate in the service layer → throw an exception if violations exist (no locale needed)
2. Catch in ExceptionHandler → generate messages using the locale there

```java
// Service layer: does not involve locale
public void createAccount(Account account) {
    Set<ConstraintViolation<Account>> set = validator.validate(account);
    if (!set.isEmpty()) {
        throw new ConstraintViolationException(set);
    }
}

// ExceptionHandler: generate messages using locale here
List<String> messages = ExceptionUtil.getMessageList(ex, Locale.ENGLISH);
```

Messages are generated at the time `ExceptionUtil.getMessageList()` is called.

---

## getMessageList — Get a Message List from an Exception

Returns a list of message strings in a unified manner regardless of the exception type.

```java
List<String> messages = ExceptionUtil.getMessageList(throwable);

// With locale
List<String> messages = ExceptionUtil.getMessageList(throwable, Locale.ENGLISH);
```

Internally, processing is dispatched based on the exception type as follows:

| Exception Type | Processing |
| --- | --- |
| `ViolationException` | Builds messages from each Violation in `Violations` |
| `ConstraintViolationException` | Builds messages from each `ConstraintViolation` |
| Others | Returns `throwable.getMessage()` as-is |

Since `ConstraintViolationException` can hold multiple violations, the return value is always a `List`.
Regular exceptions also return a `List` (with 1 element).
However, for an exception whose `getMessage()` is `null` (like `new NullPointerException()`), an empty list is returned.
An empty list is also returned when there are no violations (like an empty `Set` or `Violations`).

---

## Overloads by Input Type

In addition to `Throwable`, there are overloads for directly specifying types.

```java
// From Violations
List<String> messages = ExceptionUtil.getMessageList(violations);
List<String> messages = ExceptionUtil.getMessageList(violations, Locale.ENGLISH);

// From a Set of ConstraintViolation
List<String> messages = ExceptionUtil.getMessageList(constraintViolationSet);
List<String> messages = ExceptionUtil.getMessageList(constraintViolationSet, Locale.ENGLISH);
```

---

## Order of Messages

The order of a `Set` of `ConstraintViolation`s is not decided (Hibernate Validator returns a `HashSet`,
whose order may change with the input values or the locale of the messages).
So `getMessageList` returns the messages of a `Set` (including those of a `ConstraintViolationException`)
in the order of the declarations of the fields the violations are linked to, which usually matches
the order of the fields on the screen:

- The property path is compared level by level: a property by the order of the declared fields
  of the class of the value at that level (those of superclasses first), an element of a list or
  an array by its index, and an element of a map by its key. So the fields of child beans are also ordered.
- Child beans are followed by reading the values of the fields. No getter is called, so side effects like
  lazy loading of JPA entities do not happen. A property without a field (only with a getter) comes after
  the fields at that level.
- A violation of a class-level validator like `@LessThan` is placed at the field designated by
  `propertyPath`, and one linked to more than one field (like `@AnyNotEmpty`) at the first of them.
- Violations not linked to any field come last. Sorting never drops a violation, and the violations
  of the same field are always next to each other.

The messages of `Violations` are returned in the order of its list as it is, since the order in which
violations were added may be intended. `Violations#validate(...)` and `addAll(Set)` add the violations
of a `Set` in the order above (see [Violation](../validation/violation.md)).
The messages of `BusinessViolation`s follow those of `ConstraintViolation`s in the order they were added.

To sort violations yourself in the same way, use `ConstraintViolationUtil.sortByDeclarationOrder(...)`.

---

## showsItemNameAsDefault Parameter

Some overloads have an `showsItemNameAsDefault` flag.
Overloads without this flag treat it as `false`.

```java
// Setting true prioritizes messages with item names
List<String> messages = ExceptionUtil.getMessageList(throwable, Locale.ENGLISH, true);
```

Setting it to `true` prioritizes the message files with item names when resolving messages:
`ValidationMessagesWithItemNames.properties` for Jakarta Validation violations, and
`messages_with_item_names.properties` for `BusinessViolation`.

When `MessageParameters.showsItemName` is explicitly set to `true` / `false` per Violation,
that value takes priority over this default.
For details on the relationship with `showsItemName`, see **violation > MessageParameters**.
