# LocaleUtil / Handling of an Unspecified Locale

`LocaleUtil` (`jp.ecuacion.lib.core.util.LocaleUtil`) is a utility class that returns the locale used when no locale is specified (the fallback locale).
This page describes how the APIs of ecuacion-lib behave when the locale is omitted or `null` is passed.

---

## Rules for an Unspecified Locale

| Target | When the locale is omitted or `null` | Examples |
| ---- | ---- | ---- |
| Values that can be shown to users | `LocaleUtil.getFallbackLocale()` | `getXxx(...)` of `PropertiesFileUtil` (selecting files, formatting arguments and resolving `#{...}` references), `ExceptionUtil#getMessageList`, display names of `EnumUtil#getEnumInfo` / `getListForHtmlSelect` |
| Values only for log output | `Locale.ROOT` | Error logs of `ExceptionLogUtil`, `LogUtil`, etc. |
| Things without a locale | No locale is used | `application.properties`, key existence checks by `hasXxx(...)` |

Values only for log output are fixed to `Locale.ROOT` (the files without a locale, like `messages.properties`) so that the text is the same in environments of any locale.
They are not fixed to a specific language (like English), so that users can decide which language to write in the files without a locale.

Some APIs, like `StringUtil#toNumberWithGroupingSeparators(String)`, explicitly state that the overload without a locale always uses `Locale.ROOT`.
This is not about handling `null`; it is fixed on purpose so that the result does not depend on the locale of the runtime environment.
Use the overload that takes a locale to follow a locale.

---

## getFallbackLocale — The Fallback Locale

```java
Locale locale = LocaleUtil.getFallbackLocale();
```

By default it returns `Locale.getDefault()` (the JVM default locale).
This follows the convention of the standard Java APIs (like `ResourceBundle.getBundle(String)`), which use the JVM default locale when the locale is omitted.

With the following setting in `application.properties`, it returns `Locale.ROOT`.

```properties
jp.ecuacion.locale.use-root=true
```

| Kind of application | Recommended setting | Reason |
| ---- | ---- | ---- |
| Applications running on the client side | Not set (`false`) | The JVM default locale is the locale of the user |
| Applications running on the server side (web, batch, etc.) | `true` | The locale of the server has nothing to do with the users, and the display would change with the OS setting or `-Duser.language` |

To display values in the locale of each user in a server-side application, pass the locale obtained from the request or elsewhere explicitly.
