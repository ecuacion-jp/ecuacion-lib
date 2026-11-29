# ecuacion-lib-core

## What is it?

`ecuacion-lib-core` provides utilities for `Jakarta Validation`.
It also provides some utilities used by other ecuacion modules and apps.  

## Dependent Ecuacion Libraries

(none)

## Dependent External Libraries

### Automatically Loaded Libraries

- `org.apache.commons:commons-lang3`
- `jakarta.validation:jakarta.validation-api`
- `org.slf4j:slf4j-api`

### Manual Load Needed Libraries

- (If you use validation features, any `jakarta.validation:jakarta.validation-api` compatible Jakarta Validation implementation is needed. `org.hibernate.validator:hibernate-validator` and `org.glassfish.expressly:expressly` (Jakarta EL implementation) are recommended.)
- (If you use `MailUtil`, `jakarta.mail:jakarta.mail-api` and any compatible Jakarta Mail implementation are needed. `org.eclipse.angus:angus-mail` is recommended.)
- (any `org.slf4j:slf4j-api` compatible logging implementation. `ch.qos.logback:logback-classic` is recommended.)

## Documentation

- Official reference documentation - [ecuacion-references-lib](https://references.ecuacion.jp/ecuacion-references-lib/public/showMarkdown/page?id=home)
- javadoc - [javadoc.io](https://javadoc.io/doc/jp.ecuacion.lib/ecuacion-lib-core/latest/index.html)

## Installation

Check [Installation](https://github.com/ecuacion-jp/ecuacion-lib) part of `README` in `ecuacion-lib`.  
The description of dependent `ecuacion` modules is as follows.

```xml
<dependency>
    <groupId>jp.ecuacion.lib</groupId>
    <artifactId>ecuacion-lib-core</artifactId>
    <!-- Put the latest release version -->
    <version>x.x.x</version>
</dependency>
```
