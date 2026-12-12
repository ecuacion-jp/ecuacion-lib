/*
 * Copyright © 2012 ecuacion.jp (info@ecuacion.jp)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package jp.ecuacion.lib.core.util;

import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.APPLICATION;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.CONSTANTS;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.ENUM_NAMES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.ITEM_NAMES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.MESSAGES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.MESSAGES_WITH_ITEM_NAMES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.VALIDATION_MESSAGES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.VALIDATION_MESSAGES_PATTERN_DESCRIPTIONS;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.VALIDATION_MESSAGES_WITH_ITEM_NAMES;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilBundleReader;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilFormatter;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilResolver;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Utility for reading {@code *.properties} files, wrapping {@link java.util.ResourceBundle}.
 *
 * <p>Extra features compared to {@code ResourceBundle}:</p>
 *
 * <ul>
 * <li><b>Multiple file kinds</b> — application, messages, constants, item_names, enum_names,
 *     ValidationMessages, etc. Each kind has a dedicated {@code get*()} method.</li>
 * <li><b>Cross-module loading</b> — reads all {@code messages[_xxx].properties} files
 *     across ecuacion modules and app modules simultaneously;
 *     duplicate keys across files throw an exception.</li>
 * <li><b>Missing-key behavior</b> — {@code application.properties} throws on missing key;
 *     all other kinds return the key itself.</li>
 * <li><b>{@code .default} override</b> — ecuacion module keys carry a {@code .default}
 *     suffix; apps override them by defining the key without the suffix.</li>
 * <li><b>System property override</b> — values in {@code application.properties} can be
 *     overridden via {@code -D} JVM argument or {@code System.setProperty}.</li>
 * <li><b>Application resolver</b> — a framework bridge registered via
 *     {@link #setApplicationResolver} (e.g. ecuacion-splib backing it with Spring's {@code
 *     Environment}) supplies {@code application.properties} values from that framework's own
 *     configuration mechanism instead of the classpath. When registered, it is the sole source
 *     for {@code application.properties} lookups. When not registered (e.g. ecuacion-lib used
 *     standalone), lookups fall back to the classpath-bundled file, with the JVM system
 *     property check taking precedence.</li>
 * <li><b>{@code #{fileKind:key}} / {@code #{key}} embedding</b> — property values may
 *     reference other property keys; resolution is recursive.
 *     {@code #{key}} searches across messages, item_names, constants, and enum_names.
 *     Not applied to {@code application.properties} values themselves (via {@link
 *     #getApplication}, regardless of whether a resolver is registered): {@code #{...}} is
 *     also Spring's own SpEL delimiter for {@code @Value}, so a raw {@code
 *     application.properties} value containing {@code #{fileKind:key}} would parse as
 *     (invalid) SpEL and throw at bean-creation time if that same key were also injected via
 *     {@code @Value}. {@code #{application:key}} references made <i>from</i> other file
 *     kinds (e.g. a {@code messages.properties} value) are unaffected.</li>
 * <li><b>{@link Arg} for typed arguments</b> — methods that accept {@code Object... args}
 *     allow plain {@code Object} values and {@link Arg} instances to be freely mixed.
 *     {@link Arg#message(String, Object...)} resolves a message key at render time so that
 *     arguments themselves can be localized.</li>
 * <li><b>EL expression support</b> — {@code ${1 + 1}} in a value is evaluated via
 *     the Jakarta Expression Language processor.</li>
 * </ul>
 *
 * <p><b>{@code null} locale</b> — when {@code locale} is {@code null} or omitted,
 *     {@link LocaleUtil#getFallbackLocale()} is used both for selecting properties files
 *     (like {@code messages_ja.properties}) and for formatting arguments (numbers, dates, ...),
 *     since the values can be shown to users.
 *     It is the JVM default locale by default, and {@code Locale.ROOT}
 *     (like {@code messages.properties}) when {@code jp.ecuacion.locale.use-root=true} is set,
 *     which is recommended for server-side applications.
 *     Pass {@code Locale.ROOT} explicitly to obtain the values without a locale
 *     (like for log output).<br>
 *     {@code application.properties} and the existence check ({@code has*()}) are not
 *     affected since they have no locale.</p>
 *
 * <p><b>Existence check</b> — {@code has*()} methods check the files without a locale only.
 *     Files with a locale (like {@code messages_ja.properties}) are supposed to have
 *     the same keys as the file without a locale.</p>
 *
 * <p><b>Empty key</b> — {@code get*()} methods throw {@code IllegalArgumentException}
 *     when the key is empty, while {@code has*()} methods return {@code false}.</p>
 */
public class PropertiesFileUtil {

  /**
   * Prevents other classes from instantiating it.
   */
  private PropertiesFileUtil() {}

  // === application ===

  /**
   * Returns the value in application_xxx.properties.
   * 
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getApplication(String key) {
    return PropertiesFileUtilResolver.getProp(null, APPLICATION, key);
  }

  /**
   * Returns the existence of the key in application_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasApplication(String key) {
    return PropertiesFileUtilResolver.hasProp(APPLICATION, key);
  }

  /**
   * Returns the value in application_xxx.properties if it exists.
   * Returns given default value if not.
   *
   * @param key the key of the property
   * @param defaultValue default value, may be {@code null}
   * @return the value of the property, or {@code defaultValue} if the key does not exist
   */
  public static @Nullable String getApplicationOrElse(String key, @Nullable String defaultValue) {
    if (PropertiesFileUtilResolver.hasProp(APPLICATION, key)) {
      return PropertiesFileUtilResolver.getProp(null, APPLICATION, key);

    } else {
      return defaultValue;
    }
  }

  // === message ===

  /**
   * Returns the localized value in messages_xxx.properties.
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param args message arguments; {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessage(@Nullable Locale locale, String key, @Nullable Object... args) {
    String template = PropertiesFileUtilResolver.getProp(locale, MESSAGES, key);
    return PropertiesFileUtilFormatter.formatWithArgs(locale, template,
        PropertiesFileUtilResolver.resolveArgElements(locale, args));
  }

  /**
   * Returns the value in messages_xxx.properties with the fallback locale.
   *
   * @param key the key of the property
   * @param args message arguments; {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessage(String key, @Nullable Object... args) {
    return getMessage(null, key, args);
  }

  /**
   * Returns the localized value in messages_xxx.properties, resolving named placeholders
   * (e.g., {@code {item_name}}) before applying {@link java.text.MessageFormat} for positional
   * placeholders ({@code {0}}, {@code {1}}, ...).
   *
   * <p>Named placeholders in {@code namedArgs} are substituted first via string replacement,
   *     so they do not conflict with positional placeholders processed by
   *     {@link java.text.MessageFormat}.</p>
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param namedArgs named placeholder map (e.g., {@code "item_name"} to item display name)
   * @param positionalArgs positional arguments for {@link java.text.MessageFormat};
   *     {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessage(@Nullable Locale locale, String key,
      Map<@NonNull String, @Nullable Object> namedArgs, @Nullable Object... positionalArgs) {
    String template = PropertiesFileUtilResolver.getProp(locale, MESSAGES, key);
    Object[] args = PropertiesFileUtilResolver.resolveArgElements(locale, positionalArgs);
    // MessageFormat is applied only when positional arguments exist.
    template = PropertiesFileUtilFormatter.formatWithNamedArgs(template, namedArgs,
        args.length > 0);
    return PropertiesFileUtilFormatter.formatWithArgs(locale, template, args);
  }

  /**
   * Returns the existence of the key in messages_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key (message ID)
   */
  public static boolean hasMessage(String key) {
    return PropertiesFileUtilResolver.hasProp(MESSAGES, key);
  }

  // === messageWithItemName ===

  /**
   * Returns the localized value in messagesWithItemNames_xxx.properties.
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param args message arguments; {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessageWithItemName(@Nullable Locale locale, String key,
      @Nullable Object... args) {
    String template = PropertiesFileUtilResolver.getProp(locale, MESSAGES_WITH_ITEM_NAMES, key);
    return PropertiesFileUtilFormatter.formatWithArgs(locale, template,
        PropertiesFileUtilResolver.resolveArgElements(locale, args));
  }

  /**
   * Returns the value in messagesWithItemNames_xxx.properties with the fallback locale.
   *
   * @param key the key of the property
   * @param args message arguments; {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessageWithItemName(String key, @Nullable Object... args) {
    return getMessageWithItemName(null, key, args);
  }

  /**
   * Returns the localized value in messagesWithItemNames_xxx.properties,
   * resolving named placeholders (e.g., {@code {item_name}}) before applying
   * {@link java.text.MessageFormat} for positional placeholders ({@code {0}}, {@code {1}}, ...).
   *
   * <p>Named placeholders in {@code namedArgs} are substituted first via string replacement,
   *     so they do not conflict with positional placeholders processed by
   *     {@link java.text.MessageFormat}.</p>
   *
   * <p>Falls back to {@code messages.properties} when the key is not found
   *     in {@code messages_with_item_names.properties}.</p>
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param namedArgs named placeholder map (e.g., {@code "item_name"} to item display name)
   * @param positionalArgs positional arguments for {@link java.text.MessageFormat};
   *     {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value (message) of the property key (message ID)
   */
  public static String getMessageWithItemName(@Nullable Locale locale, String key,
      Map<@NonNull String, @Nullable Object> namedArgs, @Nullable Object... positionalArgs) {
    String template = PropertiesFileUtilResolver.getProp(locale, MESSAGES_WITH_ITEM_NAMES, key);
    Object[] args = PropertiesFileUtilResolver.resolveArgElements(locale, positionalArgs);
    // MessageFormat is applied only when positional arguments exist.
    template = PropertiesFileUtilFormatter.formatWithNamedArgs(template, namedArgs,
        args.length > 0);
    return PropertiesFileUtilFormatter.formatWithArgs(locale, template, args);
  }

  /**
   * Returns the existence of the key in messagesWithItemNames_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key (message ID)
   */
  public static boolean hasMessageWithItemName(String key) {
    return PropertiesFileUtilResolver.hasProp(MESSAGES_WITH_ITEM_NAMES, key);
  }

  // === constants ===

  /**
   * Returns the value in constants_xxx.properties.
   *
   * <p>Constants are not localized by design; no {@link Locale} parameter is provided.</p>
   *
   * @param key the key of the property
   * @param args message arguments; {@link Arg} instances and plain {@code Object}s may be mixed
   * @return the value of the property key
   */
  public static String getConstant(String key, @Nullable Object... args) {
    String template = PropertiesFileUtilResolver.getProp(null, CONSTANTS, key);
    return PropertiesFileUtilFormatter.formatWithArgs(null, template,
        PropertiesFileUtilResolver.resolveArgElements(null, args));
  }

  /**
   * Returns the existence of the key in constants_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasConstant(String key) {
    return PropertiesFileUtilResolver.hasProp(CONSTANTS, key);
  }

  // === item_names ===

  /**
   * Returns the localized item name in item_names_xxx.properties.
   * 
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getItemName(@Nullable Locale locale, String key) {
    return PropertiesFileUtilResolver.getProp(locale, ITEM_NAMES, key);
  }

  /**
   * Returns the localized item name in item_names_xxx.properties with the fallback locale.
   *
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getItemName(String key) {
    return getItemName(null, key);
  }

  /**
   * Returns the existence of the key in item_names_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasItemName(String key) {
    return PropertiesFileUtilResolver.hasProp(ITEM_NAMES, key);
  }

  // === enum_names ===

  /**
   * Returns the localized enum name in enum_names_xxx.properties.
   *
   * <p>Falls back to {@code messages.properties} when the key is not found
   *     in {@code enum_names.properties}.</p>
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getEnumName(@Nullable Locale locale, String key) {
    return PropertiesFileUtilResolver.getProp(locale, ENUM_NAMES, key);
  }

  /**
   * Returns the localized enum name in enum_names_xxx.properties with the fallback locale.
   *
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getEnumName(String key) {
    return getEnumName(null, key);
  }

  /**
   * Returns the existence of the key in enum_names_xxx.properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasEnumName(String key) {
    return PropertiesFileUtilResolver.hasProp(ENUM_NAMES, key);
  }

  // === ValidationMessages ===

  /**
   * Returns the localized value in ValidationMessages[_locale].properties.
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param argMap annotation attribute map used for named placeholder substitution
   * @return the value of the property
   */
  public static String getValidationMessage(@Nullable Locale locale, String key,
      Map<@NonNull String, @Nullable Object> argMap) {
    return formatValidationMessage(locale,
        PropertiesFileUtilResolver.getProp(locale, VALIDATION_MESSAGES, key, argMap), argMap);
  }

  /**
   * Returns the value in ValidationMessages[_locale].properties with the fallback locale.
   *
   * @param key the key of the property
   * @param argMap annotation attribute map used for placeholder substitution
   * @return the value of the property
   */
  public static String getValidationMessage(String key,
      Map<@NonNull String, @Nullable Object> argMap) {
    return getValidationMessage(null, key, argMap);
  }

  /**
   * Returns the localized value in ValidationMessages[WithItemNames][_locale].properties,
   *     with item names substituted at {@code {0}}.
   *
   * <p>{@code {0}} is substituted by {@link java.text.MessageFormat}
   *     only when the template contains it. Whether it is contained is judged by the template,
   *     not by the substituted message, so {@code {0}} in the values of {@code argMap}
   *     is not mistaken for the placeholder.</p>
   *
   * <p>It is used only in ecuacion libraries.</p>
   */
  static String getValidationMessage(@Nullable Locale locale, String key,
      Map<@NonNull String, @Nullable Object> argMap, boolean withItemName,
      Supplier<String> itemNamesSupplier) {
    String template = PropertiesFileUtilResolver.getProp(locale,
        withItemName ? VALIDATION_MESSAGES_WITH_ITEM_NAMES : VALIDATION_MESSAGES, key, argMap);
    String message = formatValidationMessage(locale, template, argMap);

    return hasItemNamePlaceholder(template)
        ? MessageFormat.format(message, itemNamesSupplier.get())
        : message;
  }

  /**
   * Returns true when the key exists in ValidationMessages.properties (without a locale).
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasValidationMessage(String key) {
    return PropertiesFileUtilResolver.hasProp(VALIDATION_MESSAGES, key);
  }

  /**
   * Returns true when the key exists in ValidationMessages[_xx].properties for the given locale.
   *
   * @param locale locale, may be {@code null} which is treated as {@code Locale.ROOT}
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key for the given locale
   */
  public static boolean hasValidationMessage(@Nullable Locale locale, String key) {
    return PropertiesFileUtilResolver.hasProp(locale, VALIDATION_MESSAGES, key);
  }

  // === ValidationMessagesWithItemNames ===

  /**
   * Returns the localized value in ValidationMessagesWithItemNames_xxx.properties.
   *
   * <p>ValidationMessagesWithItemNames[_xx].properties stores messages with {@code {0}},
   *     which is a placeholder for item names.</p>
   *
   * <p>Falls back to {@code ValidationMessages.properties} when the key is not found
   *     in {@code ValidationMessagesWithItemNames.properties}.</p>
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @param argMap annotation attribute map used for named placeholder substitution
   * @return the value of the property. Return the key string when the key does not exist.
   */
  public static String getValidationMessageWithItemName(@Nullable Locale locale, String key,
      Map<@NonNull String, @Nullable Object> argMap) {
    return formatValidationMessage(locale, PropertiesFileUtilResolver.getProp(locale,
        VALIDATION_MESSAGES_WITH_ITEM_NAMES, key, argMap), argMap);
  }

  /**
   * Returns the value in ValidationMessagesWithItemNames_xxx.properties
   * with the fallback locale (see the class description).
   *
   * @param key the key of the property
   * @param argMap annotation attribute map used for placeholder substitution
   * @return the value of the property
   */
  public static String getValidationMessageWithItemName(String key,
      Map<@NonNull String, @Nullable Object> argMap) {
    return getValidationMessageWithItemName(null, key, argMap);
  }

  /**
   * Substitutes named placeholders in a template of ValidationMessages[WithItemNames].
   *
   * <p>A template with {@code {0}} (a placeholder for item names) is formatted
   *     by {@link java.text.MessageFormat} afterwards, so the values are escaped for it.
   *     {@code {0}} itself is left in the result.</p>
   */
  private static String formatValidationMessage(@Nullable Locale locale, String template,
      Map<@NonNull String, @Nullable Object> argMap) {
    return PropertiesFileUtilFormatter.formatWithNamedArgs(template,
        PropertiesFileUtilResolver.resolveArgElementsInMap(locale, argMap),
        hasItemNamePlaceholder(template));
  }

  private static boolean hasItemNamePlaceholder(String template) {
    return template.contains("{0}");
  }

  /**
   * Returns true when the key exists in ValidationMessagesWithItemNames[_xx].properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasValidationMessageWithItemName(String key) {
    return PropertiesFileUtilResolver.hasProp(VALIDATION_MESSAGES_WITH_ITEM_NAMES, key);
  }

  // === ValidationMessagesPatternDescriptions ===

  /**
   * Returns the localized value in ValidationMessagesPatternDescriptions[_locale].properties.
   *
   * @param locale locale, may be {@code null},
   *     which is treated as the fallback locale (see the class description).
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getValidationMessagePatternDescription(@Nullable Locale locale, String key) {
    return PropertiesFileUtilResolver.getProp(locale, VALIDATION_MESSAGES_PATTERN_DESCRIPTIONS,
        key);
  }

  /**
   * Returns the value in ValidationMessagesPatternDescriptions[_locale].properties
   * with the fallback locale (see the class description).
   *
   * @param key the key of the property
   * @return the value of the property
   */
  public static String getValidationMessagePatternDescription(String key) {
    return getValidationMessagePatternDescription(null, key);
  }

  /**
   * Returns true when the key exists in ValidationMessagesPatternDescriptions[_xx].properties.
   *
   * @param key the key of the property
   * @return boolean value that shows whether properties has the key
   */
  public static boolean hasValidationMessagePatternDescription(String key) {
    return PropertiesFileUtilResolver.hasProp(VALIDATION_MESSAGES_PATTERN_DESCRIPTIONS, key);
  }

  // === resource bundle setup ===

  /**
   * Adds a postfix to the resource bundle search list dynamically.
   *
   * <p>If you add {@code mymodule} for example,
   *     {@code messages_mymodule[_lang].properties,
   *     application_mymodule[_lang].properties, ...} are also searched.</p>
   *
   * <p>Typical use cases include unit tests and framework modules
   *     (e.g., ecuacion-splib) that bundle their own properties files.</p>
   *
   * <p>In java 9 module system environment, you also need to Service Provider Interface(SPI)
   *     defined in {@code ecuacion-lib-core}.</p>
   *
   * @param postfix postfix
   */
  public static void addResourceBundlePostfix(String postfix) {
    PropertiesFileUtilBundleReader.addToDynamicPostfixList(postfix);
  }

  /**
   * Adds a base name of properties files which are read as files of the messages kind,
   *     in addition to {@code messages[_postfix].properties}.
   *
   * <p>It's for the files of messages and item names whose names do not follow
   *     the convention of ecuacion, like those designated by {@code spring.messages.basename}
   *     of Spring Boot (like {@code i18n/app-messages}).
   *     The files are read wherever {@code messages.properties} is read,
   *     including the fallbacks from {@code item_names.properties} and
   *     {@code enum_names.properties}, with the same rules
   *     (like the locale and the duplicate check of keys).</p>
   *
   * <p>The base name is a classpath location following the convention of
   *     {@link java.util.ResourceBundle} (like {@code i18n/app-messages} or
   *     {@code i18n.app-messages}; a leading {@code classpath:} is ignored).
   *     {@code messages}, which is always read, and a base name already added are ignored.</p>
   *
   * @param baseName the base name, like {@code i18n/app-messages}
   */
  public static void addMessagesBaseName(String baseName) {
    PropertiesFileUtilBundleReader.addToAdditionalMessagesBaseNameList(baseName);
  }

  /**
   * Registers (or clears, with {@code null}) the resolver backing
   * {@code application.properties} key lookups.
   *
   * <p>ecuacion-lib itself has no built-in notion of a framework's own configuration
   * mechanism (e.g. Spring Boot's {@code Environment}, which merges classpath {@code
   * application.properties}, externalized locations such as {@code
   * file:./config/application.properties}, environment variables, {@code -D} system
   * properties, and profile-specific files with the framework's own precedence rules and
   * {@code ${...}} placeholder resolution already applied). This is an extension point that
   * lets a framework-specific module (e.g. ecuacion-splib, backed by Spring's {@code
   * Environment}) supply already-resolved values, without ecuacion-lib depending on that
   * framework.</p>
   *
   * <p>When a resolver is registered, it is the sole source for {@code application.properties}
   * lookups ({@code getApplication*} / {@code hasApplication}): the classpath-bundled {@code
   * application.properties} and the JVM system property check are not consulted, and a key the
   * resolver does not have is treated as missing. When no resolver is registered (e.g.
   * ecuacion-lib used standalone, without Spring), lookups fall back to the classpath-bundled
   * {@code application.properties} (with the JVM system property check taking precedence), as
   * before. Only affects {@code application.properties} lookups; {@code messages.properties},
   * {@code ValidationMessages.properties}, etc. are not affected.</p>
   *
   * @param resolver resolver function returning the value for a key, or {@code null} when the
   *     key is not present; or {@code null} to clear a previously registered resolver
   */
  public static void setApplicationResolver(@Nullable UnaryOperator<String> resolver) {
    PropertiesFileUtilResolver.setApplicationResolver(resolver);
  }

  /**
   * Clears the in-memory cache of loaded properties files.
   *
   * <p>Call this after updating a {@code *.properties} file on disk while the
   * application is running (e.g., from an admin screen) to force the next
   * {@code get...} / {@code has...} call to re-read files from disk instead of
   * returning a previously cached value. Safe to call concurrently with other threads
   * reading properties.</p>
   */
  public static void clearCache() {
    PropertiesFileUtilResolver.clearCache();
  }

  /**
   * Represents a message argument that refers to a message key or a formatted string
   * to be resolved at rendering time.
   *
   * <p>{@link ArgKind#MESSAGE_ID} and {@link ArgKind#FORMATTED_STRING} args resolve to
   * {@link String} via the properties files.</p>
   */
  public static class Arg {

    /**
     * Kinds of {@link Arg}.
     *
     * <p>{@code FORMATTED_STRING} is like {@code "item name is: #{item_names:xxx}"}.</p>
     */
    public enum ArgKind {
      FORMATTED_STRING, MESSAGE_ID
    }

    private final ArgKind argKind;
    private final @NonNull PropertiesFileUtilFileKindEnum[] fileKinds;
    /** Holds the argument value; type depends on {@link ArgKind}. */
    private final @Nullable Object argObject;
    private final @Nullable Object[] messageArgs;

    private Arg(ArgKind argKind, @Nullable Object argObject, @Nullable Object... messageArgs) {
      this.argKind = argKind;
      this.fileKinds = new @NonNull PropertiesFileUtilFileKindEnum[] {};
      this.argObject = argObject;
      this.messageArgs = messageArgs;
    }

    private Arg(@NonNull PropertiesFileUtilFileKindEnum[] fileKinds, String messageId,
        @Nullable Object... messageArgs) {
      this.argKind = ArgKind.MESSAGE_ID;
      this.fileKinds = fileKinds;
      this.argObject = messageId;
      this.messageArgs = messageArgs;
    }

    /**
     * Constructs a {@link ArgKind#FORMATTED_STRING} arg with arguments.
     *
     * <p>{@link Arg} instances and plain {@code Object}s may be freely mixed.</p>
     *
     * <p>Never put a value from users in {@code formattedString}: the {@code #{...}} in it are
     *     resolved, including {@code #{application:...}}, which reads any application property
     *     (like a database password). Pass such a value in {@code args}, whose {@code #{...}} are
     *     not resolved.</p>
     *
     * @param formattedString format template
     * @param args arguments to substitute into the template;
     *     {@link Arg} instances and plain {@code Object}s may be mixed
     * @return Arg
     */
    public static Arg formattedString(String formattedString, @Nullable Object... args) {
      return new Arg(ArgKind.FORMATTED_STRING, formattedString, args);
    }

    /**
     * Constructs a {@link ArgKind#MESSAGE_ID} arg that resolves from
     * {@code messages.properties}.
     *
     * <p>{@link Arg} instances and plain {@code Object}s may be freely mixed.</p>
     *
     * @param messageId the message key to resolve from {@code messages.properties}
     * @param args arguments substituted into the resolved message;
     *     {@link Arg} instances and plain {@code Object}s may be mixed
     * @return Arg
     */
    public static Arg message(String messageId, @Nullable Object... args) {
      return fromFileKinds(
          new @NonNull PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.MESSAGES},
          messageId, args);
    }

    /**
     * Constructs a {@link ArgKind#MESSAGE_ID} arg that resolves from
     * {@code item_names.properties}.
     *
     * @param key the item name key to resolve from {@code item_names.properties}
     * @return Arg
     */
    public static Arg itemName(String key) {
      return fromFileKinds(
          new @NonNull PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.ITEM_NAMES},
          key);
    }

    /**
     * Constructs a {@link ArgKind#MESSAGE_ID} arg that resolves from
     * {@code constants.properties}.
     *
     * @param key the key to resolve from {@code constants.properties}
     * @return Arg
     */
    public static Arg constant(String key) {
      return fromFileKinds(
          new @NonNull PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.CONSTANTS},
          key);
    }

    /**
     * Constructs a {@link ArgKind#MESSAGE_ID} arg that resolves from
     * {@code enum_names.properties}.
     *
     * @param key the key to resolve from {@code enum_names.properties}
     * @return Arg
     */
    public static Arg enumName(String key) {
      return fromFileKinds(
          new @NonNull PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.ENUM_NAMES},
          key);
    }


    /**
     * Constructs a {@link ArgKind#MESSAGE_ID} arg with arguments.
     *
     * <p>This method is intended for internal use within ecuacion-lib.
     * Application code should use the named factory methods instead:
     * {@link #message}, {@link #itemName}, {@link #constant}, {@link #enumName}.</p>
     *
     * <p>{@link Arg} instances and plain {@code Object}s may be freely mixed.</p>
     *
     * @param fileKinds file kinds to search. It must not be empty.
     * @param messageId the key to resolve
     * @param args arguments substituted into the resolved message;
     *     {@link Arg} instances and plain {@code Object}s may be mixed
     * @return Arg
     * @throws IllegalArgumentException when {@code fileKinds} is empty
     */
    public static Arg fromFileKinds(@NonNull PropertiesFileUtilFileKindEnum[] fileKinds,
        String messageId, @Nullable Object... args) {
      if (fileKinds.length == 0) {
        throw new IllegalArgumentException("fileKinds must not be empty.");
      }

      return new Arg(fileKinds, messageId, args);
    }

    /** Returns the argument kind. */
    public ArgKind getArgKind() {
      return argKind;
    }

    /**
     * Returns the file kinds used for resolution.
     * Meaningful only for {@link ArgKind#MESSAGE_ID} args;
     * returns an empty array for other kinds.
     */
    public @NonNull PropertiesFileUtilFileKindEnum[] getFileKinds() {
      return fileKinds;
    }

    /**
     * Returns the internal argument value.
     *
     * <p>For {@link ArgKind#MESSAGE_ID} args, this is the message key string.
     * For {@link ArgKind#FORMATTED_STRING} args, this is the format template string.</p>
     */
    public @Nullable Object getArgValue() {
      return argObject;
    }

    /**
     * Returns the nested args used for substitution.
     * Elements may be {@link Arg} instances or plain {@code Object}s.
     *
     * <p>Meaningful only for {@link ArgKind#MESSAGE_ID} and
     * {@link ArgKind#FORMATTED_STRING} args.</p>
     */
    public @Nullable Object[] getMessageArgs() {
      return messageArgs;
    }

    /**
     * Resolves this {@code Arg} to a {@link String} as if the pattern were {@code "{0}"}.
     *
     * <p>Intended for use cases where an {@link Arg} is rendered as a standalone string
     *     (e.g., a message prefix) rather than as part of a
     *     {@link java.text.MessageFormat} pattern.</p>
     *
     * @param locale locale, may be {@code null},
     *     which is treated as the fallback locale (see the class description).
     * @return the string representation of this resolved {@code Arg}
     */
    public String resolveAsString(@Nullable Locale locale) {
      return PropertiesFileUtilResolver.resolveArgAsString(locale, this);
    }

    /**
     * Resolves this {@code Arg} to a {@link String} with the fallback locale.
     *
     * <p>Equivalent to {@link #resolveAsString(Locale) resolveAsString(null)}.</p>
     *
     * @return the string representation of this resolved {@code Arg}
     */
    public String resolveAsString() {
      return resolveAsString(null);
    }
  }

}
