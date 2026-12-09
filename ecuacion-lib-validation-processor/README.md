# ecuacion-lib-validation-processor

## What is it?

An annotation processor which checks the property paths of constraint annotations at compile time.

The constraints of `ecuacion-lib-validation` (like `@LessThan` or `@NotEmptyWhen`) designate properties
by strings (like `propertyPath = "checkIn"`). They are resolved by reflection at runtime,
so a typo or a renamed field is not detected by the compiler as it is.
With this processor, such a property path is a compile error.

```text
error: [ecuacion] property path "startDat" (propertyPath of @LessThan, relative to com.example.Project):
  no field or getter named "startDat" is found in com.example.Project.
```

- Properties are searched by the same rules as at runtime: fields (including private ones in superclasses),
  and then getters. Nested paths (`dept.name`) and elements of arrays, `Iterable`s and `Map`s
  (`depts[0].name`) are followed, considering type arguments.
- When the type is decided only at runtime (an interface, an abstract class, a type variable,
  or a raw type), a warning is reported instead of an error.
- The attributes marked with `@PropertyPathAttribute` (in `ecuacion-lib-core`) are checked,
  so your own constraint annotations can be checked too.

See [Guarding propertyPath Against Renames](../docs/validator/property-path-safety.md) for details.

## Dependent Libraries

None. It recognizes `@PropertyPathAttribute` by its name.

## Installation

Add it to `annotationProcessorPaths` of `maven-compiler-plugin`. It is not needed in `<dependency>`,
since it is used only at compile time. (Added to `<dependency>` instead, it does not run on JDK 23 or
later, since javac no longer runs annotation processors on the classpath by default.)

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>jp.ecuacion.lib</groupId>
                <artifactId>ecuacion-lib-validation-processor</artifactId>
                <!-- Put the latest release version -->
                <version>x.x.x</version>
            </path>
            <!-- When you use other annotation processors like Lombok, list them here too -->
        </annotationProcessorPaths>
    </configuration>
</plugin>
```

With Gradle:

```groovy
annotationProcessor "jp.ecuacion.lib:ecuacion-lib-validation-processor:x.x.x"
```
