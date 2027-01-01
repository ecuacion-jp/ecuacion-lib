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
package jp.ecuacion.lib.core.util.internal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.ResourceBundle.Control;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import jp.ecuacion.lib.core.util.StringUtil;
import jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Reads raw property values from {@code *.properties} files, wrapping
 * {@link java.util.ResourceBundle}.
 *
 * <p>One instance covers one file kind (e.g., {@code messages}) across all locales
 * and all modules. Returned values are raw strings — no {@code #{...}} or
 * {@code ${...}} processing is applied here.</p>
 */
public class PropertiesFileUtilBundleReader {

  private final boolean throwsExceptionWhenKeyDoesNotExist;

  /**
   * Is used for test to use filePrefix which is not included in
   * PropertiesFileUtilPropFileKindEnum.
   */
  private final String[][] filePrefixes;

  /**
   * The file kind this instance reads, or {@code null} for the test-only constructor that
   * accepts a raw {@code filePrefixes} array. Used to scope the application-environment
   * fallback (see {@link #getValue}) to {@code APPLICATION} only.
   */
  private final @Nullable PropertiesFileUtilFileKindEnum fileKind;

  private static final String[] LIB_MODULES =
      new String[] {"core", "jpa", "validation", "validation_business_messages"};
  private static final String[] SPLIB_MODULES = new String[] {"core", "web", "web_jpa", "cli"};
  private static final String[] UTIL_MODULES =
      new String[] {"excel_table", "excel_report_to_pdf", "pdf_common"};

  private static final String[] APP_MODULES =
      new String[] {"", "base", "core", "core_web", "core_batch"};
  private static final String[] APP_ENVS = new String[] {"", "profile"};

  // CopyOnWriteArrayList: addToDynamicPostfixList may be called concurrently with getPostfixes
  // reading this list (e.g. an admin screen registering a postfix while requests are in
  // flight), and a plain ArrayList is not safe under that concurrent read/write pattern.
  private static final List<@NonNull String> dynamicPostfixList = new CopyOnWriteArrayList<>();

  /**
   * Offers a way to add postfixes dynamically.
   *
   * <p>By adding "postfix" using this method,
   *     "application_postfix.properties" are added to the file list.</p>
   *
   * @param postfix postfix
   */
  public static void addToDynamicPostfixList(String postfix) {
    if (!dynamicPostfixList.contains(postfix)) {
      dynamicPostfixList.add(postfix);
    }
  }

  /*
   * Is accessible only from the same package for unit test.
   */
  static List<@NonNull String> getDynamicPostfixList() {
    return new ArrayList<>(dynamicPostfixList);
  }

  /**
   * The maximum number of entries of {@link #bundleCache}.
   *
   * <p>The locale can be of any value when it comes from outside (like the
   *     {@code Accept-Language} header), so the size has to be limited. An application with a
   *     few locales has several hundred entries at most.</p>
   */
  static final int MAX_BUNDLE_CACHE_SIZE = 10_000;

  /**
   * The results of {@link #findResourceBundle}, including the ones which are not found.
   *
   * <p>{@code ResourceBundle} also caches them, but throws a newly created
   *     {@code MissingResourceException} every time a bundle is not found. Since most of the
   *     candidate files do not exist, dozens of exceptions are created to read one key without
   *     this cache, which takes most of the time to render a page with many messages.</p>
   *
   * <p>It is replaced, not cleared, by {@link #clearCache()} so that a lookup in progress,
   *     which may have read the old content, does not put its result into the new cache.</p>
   */
  private static volatile Map<BundleKey, Optional<ResourceBundle>> bundleCache =
      new ConcurrentHashMap<>();

  private record BundleKey(String bundleId, Locale locale) {
  }

  /*
   * Is accessible only from the same package for unit test.
   */
  static boolean isCached(String bundleId, Locale locale) {
    return bundleCache.containsKey(new BundleKey(bundleId, locale));
  }

  /*
   * Is accessible only from the same package for unit test.
   */
  static int getBundleCacheSize() {
    return bundleCache.size();
  }

  /** The prefix of the files of the messages kind. */
  private static final String MESSAGES_PREFIX = "messages";

  // CopyOnWriteArrayList: for the same reason as dynamicPostfixList.
  private static final List<@NonNull String> additionalMessagesBaseNameList =
      new CopyOnWriteArrayList<>();

  /**
   * Adds a base name of resource bundles which are read as files of the messages kind,
   *     in addition to {@code messages[_postfix].properties}.
   *
   * <p>The base name is normalized to the form with slashes
   *     (like {@code i18n/app-messages}): a leading {@code classpath:} and {@code /}
   *     are removed, and dots are replaced with slashes, following the convention of
   *     {@link ResourceBundle} base names (like {@code i18n.app-messages}).
   *     {@code messages}, which is always read, and a base name already added are ignored.</p>
   *
   * @param baseName the base name
   */
  public static void addToAdditionalMessagesBaseNameList(String baseName) {
    String normalized = normalizeBaseName(baseName);
    if (!normalized.equals(MESSAGES_PREFIX)
        && !additionalMessagesBaseNameList.contains(normalized)) {
      additionalMessagesBaseNameList.add(normalized);
      // How to find a bundle depends on whether it is in the list. See findResourceBundle.
      bundleCache = new ConcurrentHashMap<>();
    }
  }

  private static String normalizeBaseName(String baseName) {
    String rtn = Objects.requireNonNull(baseName).trim();
    if (rtn.startsWith("classpath:")) {
      rtn = rtn.substring("classpath:".length());
    }
    rtn = StringUtils.stripStart(rtn, "/").replace('.', '/');
    if (rtn.isEmpty()) {
      throw new IllegalArgumentException("The base name is empty: '" + baseName + "'.");
    }

    return rtn;
  }

  /*
   * Is accessible only from the same package for unit test.
   */
  static List<@NonNull String> getAdditionalMessagesBaseNameList() {
    return new ArrayList<>(additionalMessagesBaseNameList);
  }

  /*
   * Is accessible only from the same package for unit test.
   */
  static void removeFromAdditionalMessagesBaseNameList(String baseName) {
    additionalMessagesBaseNameList.remove(normalizeBaseName(baseName));
    bundleCache = new ConcurrentHashMap<>();
  }

  /**
   * Clears the cache of this class and the JDK's internal {@link ResourceBundle} cache,
   * so that the next {@code get...} call re-reads {@code *.properties} files from disk
   * instead of returning a previously cached value.
   *
   * <p>Intended for cases where properties files are updated while the application is
   * running (e.g., triggered from an admin screen). {@link ResourceBundle}'s cache is
   * backed by a concurrent map, so this is safe to call while other threads are
   * concurrently reading properties: an in-flight read either returns the old cached
   * value or triggers a fresh reload, never a corrupted or partial one.</p>
   *
   * <p>Calling {@link ResourceBundle#clearCache()} directly is not enough, since the cache of
   * this class remains.</p>
   */
  public static void clearCache() {
    // The order matters: the new cache must not be filled from the old cache of the JDK.
    ResourceBundle.clearCache();
    bundleCache = new ConcurrentHashMap<>();
  }

  /**
   * Provides bundle name in the case that the application is executed with a Jigsaw module.
   *
   * <p>In a java 9 module system, ResourceBundle.Control cannot be used.<br>
   *     https://docs.oracle.com/javase/jp/21/docs/api/java.base/java/util/ResourceBundle.html<br>
   *     {@code ResourceBundle.Control is designed for an application deployed in an unnamed module,
   *     for example to support resource bundles
   *     in non-standard formats or package localized resources in a non-traditional convention.
   *     ResourceBundleProvider is the replacement for ResourceBundle.Control
   *     when migrating to modules. UnsupportedOperationException will be thrown
   *     when a factory method that takes the ResourceBundle.Control parameter is called.}<br><br>
   *
   *     https://www.morling.dev/blog/resource-bundle-lookups-in-modular-java-applications/
   * </p>
   */
  public static final ThreadLocal<String> bundleNameForModule = new ThreadLocal<>();

  private static final Control NO_FALLBACK_CONTROL =
      Control.getNoFallbackControl(Control.FORMAT_PROPERTIES);

  /**
   * Constructs a new instance with {@code PropertiesFileUtilPropFileKindEnum}.
   *
   * @param fileKindEnum fileKindEnum
   */
  public PropertiesFileUtilBundleReader(PropertiesFileUtilFileKindEnum fileKindEnum) {
    this.filePrefixes = Objects.requireNonNull(fileKindEnum).getActualFilePrefixes();
    this.throwsExceptionWhenKeyDoesNotExist = fileKindEnum.throwsExceptionWhenKeyDoesNotExist();
    this.fileKind = fileKindEnum;
  }

  /**
   * Is used for test. It can be accessed from the same package.
   * It is used to accept non-PropFileKindEnum file prefix.
   */
  PropertiesFileUtilBundleReader(String[][] filePrefixes) {
    this.filePrefixes = Objects.requireNonNull(filePrefixes);
    throwsExceptionWhenKeyDoesNotExist = true;
    this.fileKind = null;
  }

  /**
   * Obtains a list of postfixes.
   *
   * @return postfix list
   */
  List<@NonNull String> getPostfixes() {
    List<@NonNull String> rtnList = new ArrayList<>();
    rtnList.addAll(Arrays.stream(LIB_MODULES).map(str -> "_lib_" + str).toList());
    rtnList.addAll(Arrays.stream(SPLIB_MODULES).map(str -> "_splib_" + str).toList());
    rtnList.addAll(Arrays.stream(UTIL_MODULES).map(str -> "_util_" + str).toList());
    rtnList.addAll(dynamicPostfixList.stream().map(str -> "_" + str).toList());

    // APP_MODULES are combined to APP_ENVS
    for (String moduleName : APP_MODULES) {
      for (String envName : APP_ENVS) {
        // Add "-" and "_"
        rtnList.add((moduleName.isEmpty() ? "" : "_" + moduleName)
            + (envName.isEmpty() ? "" : "-" + envName));
      }
    }

    return rtnList;
  }

  /**
   * Obtains data from properties file or environment variable if exists.
   *
   * <p>Raw means return data is not processed after obtained from properties file.</p>
   *
   * <p>This is also used to find out whether the key exists.</p>
   *
   * <p>For every file kind, a JVM system property whose name equals {@code key} takes
   *     precedence over the properties files below — so if a system property happens to share
   *     a name with a message/config key, it silently overrides the file value. Only whoever
   *     can set JVM system properties (effectively the server administrator) can trigger this,
   *     but it can be a source of confusion if unaware of it.</p>
   *
   * @param locale locale
   * @param key key
   * @return raw value
   */
  String getValue(@Nullable Locale locale, String key) {
    // For APPLICATION only, a framework bridge (e.g. Spring's Environment) may be registered as
    // the sole source of values, superseding the JVM system property check and the
    // classpath-bundled application.properties scan below — see
    // PropertiesFileUtilResolver#getApplicationResolverValue.
    if (fileKind == PropertiesFileUtilFileKindEnum.APPLICATION
        && PropertiesFileUtilResolver.hasApplicationResolver()) {
      String fromResolver = PropertiesFileUtilResolver.getApplicationResolverValue(key);
      if (fromResolver == null) {
        throw new NoKeyInPropertiesFileException(key);
      }

      return fromResolver;
    }

    if (System.getProperties().keySet().contains(key)) {
      // If the key is in System.getProperties(), just return it.
      String tmpValue = System.getProperties().getProperty(key);
      return tmpValue == null ? "" : tmpValue;
    }

    return getValueFromPropertiesFiles(locale, key);
  }

  private String getValueFromPropertiesFiles(@Nullable Locale locale, String key) {
    for (String[] filePrefixesOfSamePriority : filePrefixes) {
      String value =
          getValueFromPropertiesFilesWithSamePriority(locale, key, filePrefixesOfSamePriority);

      if (value != null) {
        return value;
      }
    }

    // The program reaches here means key not exist in properties files.
    throw new NoKeyInPropertiesFileException(key);
  }

  /**
   * Obtains value from key and locale by reading multiple properties files
   * with prefixes and postfixes of the filename.
   *
   * <p>The duplicate check of the key is also executed here.</p>
   *
   * <p>Key lookup priority (highest to lowest):
   * <ol>
   *   <li>{@code key} — application-level override</li>
   *   <li>{@code key.default} — optional module override
   *       (e.g., business-messages module)</li>
   *   <li>{@code key.base} — library-level fallback (e.g., ecuacion-lib-core)</li>
   * </ol>
   * </p>
   *
   * @param locale locale, may be {@code null} which means no {@code Locale} specified.
   * @param key the key of the property
   * @param filePrefixesOfSamePriority filePrefixesOfSamePriority
   * @return value
   */
  private @Nullable String getValueFromPropertiesFilesWithSamePriority(@Nullable Locale locale,
      String key, String[] filePrefixesOfSamePriority) {
    // Search the key in properties files.
    List<@NonNull String> postfixes = getPostfixes();
    Map<String, @Nullable ResourceBundle> rbMap = new HashMap<>();

    for (String prefix : filePrefixesOfSamePriority) {
      for (int i = 0; i < postfixes.size(); i++) {
        String postfix = postfixes.get(i);
        String filename = prefix + postfix;

        @Nullable ResourceBundle bundle = getResourceBundle(filename, locale);
        rbMap.put(filename, bundle);
      }

      // The files added as the messages kind (like the base names of Spring's MessageSource)
      // are read wherever messages[_postfix].properties are read, including the fallbacks
      // from other file kinds (like item_names).
      if (prefix.equals(MESSAGES_PREFIX)) {
        for (String baseName : additionalMessagesBaseNameList) {
          rbMap.put(baseName, getResourceBundle(baseName, locale));
        }
      }
    }

    String valueNonDefault = getValueAndDuplicationCheck(rbMap, key);
    String valueDefault = getValueAndDuplicationCheck(rbMap, key + ".default");
    String valueBase = getValueAndDuplicationCheck(rbMap, key + ".base");

    return valueNonDefault != null ? valueNonDefault
        : valueDefault != null ? valueDefault
        : valueBase;
  }

  /**
   * Returns the {@code ResourceBundle}, from the cache when it has already been looked for.<br>
   * Returns {@code null} when a resource bundle is not found.
   *
   * @param bundleId resource bundle's bundle ID
   * @param locale locale, may be {@code null}
   *     which means no {@code Locale} specified.
   */
  private @Nullable ResourceBundle getResourceBundle(String bundleId, @Nullable Locale locale) {
    BundleKey key =
        new BundleKey(Objects.requireNonNull(bundleId), locale == null ? Locale.ROOT : locale);
    Map<BundleKey, Optional<ResourceBundle>> cache = bundleCache;

    Optional<ResourceBundle> cached = cache.get(key);
    if (cached == null) {
      cached = Optional.ofNullable(findResourceBundle(key.bundleId(), key.locale()));
      if (cache.size() >= MAX_BUNDLE_CACHE_SIZE) {
        cache.clear();
      }
      cache.put(key, cached);
    }

    return cached.orElse(null);
  }

  /**
   * Reads a property file and returns its {@code ResourceBundle}.<br>
   * Returns {@code null} when a resource bundle is not found.
   *
   * @param bundleId resource bundle's bundle ID
   * @param locale locale
   */
  private static @Nullable ResourceBundle findResourceBundle(String bundleId, Locale locale) {
    try {
      bundleNameForModule.set(bundleId);

      // java 9 module system
      try {
        String bundle = "jp.ecuacion.lib.core."
            + StringUtil.getUpperCamelFromSnake(bundleId.replaceAll("-", "_"));
        return getBundleWithoutDefaultLocaleFallback(bundle, locale);

      } catch (MissingResourceException ex) {
        // do nothing.
      }

      // java 9 module system for test
      try {
        String bundle = "jp.ecuacion.lib.core.test."
            + StringUtil.getUpperCamelFromSnake(bundleId.replaceAll("-", "_"));
        return getBundleWithoutDefaultLocaleFallback(bundle, locale);

      } catch (MissingResourceException ex) {
        // do nothing.
      }

      // non-module apps
      try {
        return ResourceBundle.getBundle(bundleId, locale,
            ResourceBundle.Control.getNoFallbackControl(Control.FORMAT_PROPERTIES));

      } catch (MissingResourceException | UnsupportedOperationException e) {
        // do nothing.
      }

      // A named module (like ecuacion-lib-core itself in its tests), where Control cannot be
      // used: for the files added by addToAdditionalMessagesBaseNameList, which are not
      // provided by the SPI of ecuacion-lib.
      if (additionalMessagesBaseNameList.contains(bundleId)) {
        try {
          return getBundleWithoutDefaultLocaleFallback(bundleId, locale);

        } catch (MissingResourceException e) {
          // do nothing.
        }
      }

      return null;

    } finally {
      bundleNameForModule.remove();
    }
  }

  /**
   * Obtains a {@code ResourceBundle} in java 9 module system
   *     without the fallback to the default locale.
   *
   * <p>{@code ResourceBundle.getBundle} falls back to the default locale
   *     when only the base bundle is found for the requested locale,
   *     and {@code ResourceBundle.Control} cannot be used to prevent it in java 9 module system.
   *     So when the obtained bundle is not one of the candidates of the requested locale,
   *     which means it is obtained by the fallback, the base bundle is obtained instead.
   *     The base bundle is also checked in the same way,
   *     since the fallback occurs also when the base bundle does not exist.</p>
   *
   * @throws MissingResourceException when no bundle is found for the requested locale
   */
  private static ResourceBundle getBundleWithoutDefaultLocaleFallback(String baseName,
      Locale locale) {
    ResourceBundle bundle = ResourceBundle.getBundle(baseName, locale);
    if (NO_FALLBACK_CONTROL.getCandidateLocales(baseName, locale).contains(bundle.getLocale())) {
      return bundle;
    }

    ResourceBundle baseBundle = ResourceBundle.getBundle(baseName, Locale.ROOT);
    if (Locale.ROOT.equals(baseBundle.getLocale())) {
      return baseBundle;
    }

    throw new MissingResourceException(
        "No bundle for the locale without the fallback to the default locale.", baseName, "");
  }

  private @Nullable String getValueAndDuplicationCheck(
      Map<String, @Nullable ResourceBundle> resourceBundleMap, String key) {
    String messageString = null;
    for (Entry<String, @Nullable ResourceBundle> entry : resourceBundleMap.entrySet()) {

      if (entry.getValue() == null) {
        continue;
      }

      ResourceBundle nonNullRb = Objects.requireNonNull(entry.getValue());

      if (nonNullRb.containsKey(key)) {
        if (messageString != null) {
          throw new KeyDuplicatedException(key);
        }

        messageString = nonNullRb.getString(key);
      }
    }

    return messageString;
  }

  /**
   * Returns {@code true} when the key exists in any properties file without a locale
   *     (like {@code messages.properties}).
   *
   * <p>Files with a locale (like {@code messages_ja.properties}) are not checked,
   *     since they are supposed to have the same keys as the file without a locale.</p>
   *
   * @param key the key to check
   * @return {@code true} if the key exists
   */
  public boolean hasProp(String key) {
    Objects.requireNonNull(key);

    try {
      getValue(null, key);
      return true;

    } catch (NoKeyInPropertiesFileException ex) {
      return false;
    }
  }

  /**
   * Returns {@code true} when the key exists in a properties file for the given locale.
   *
   * @param locale locale, may be {@code null} which is treated as {@code Locale.ROOT}
   * @param key the key to check
   * @return {@code true} if the key exists for the given locale
   */
  public boolean hasProp(@Nullable Locale locale, String key) {
    Objects.requireNonNull(key);

    try {
      getValue(locale, key);
      return true;

    } catch (NoKeyInPropertiesFileException ex) {
      return false;
    }
  }

  /**
   * Obtains raw value from a key with {@code Locale.ROOT}
   * (no {@code #{...}} or {@code ${...}} processing).
   *
   * @param key the key of the property
   * @return raw value
   */
  public String getProp(String key) {
    return getProp(null, key);
  }

  /**
   * Obtains raw value from a key (no {@code #{...}} or {@code ${...}} processing).
   *
   * @param locale locale, may be {@code null} which means no {@code Locale} specified.
   * @param key the key of the property
   * @return raw value
   */
  public String getProp(@Nullable Locale locale, String key) {
    String value = getPropIfExists(locale, key);
    if (value != null) {
      return value;
    }

    if (throwsExceptionWhenKeyDoesNotExist) {
      throw new NoKeyInPropertiesFileException(key);
    }

    return key;
  }

  /**
   * Obtains raw value from a key, or {@code null} if the key does not exist in any
   * properties file (no {@code #{...}} or {@code ${...}} processing, and no
   * fallback-to-key-string behavior).
   *
   * <p>Unlike {@link #getProp(Locale, String)}, the {@code null} return lets callers tell
   * apart "a properties file actually had this value" from "the key wasn't found" —
   * needed by {@link PropertiesFileUtilResolver} so it never runs {@code #{...}}/{@code
   * ${...}} resolution on a fallback-echoed key, which could otherwise be a caller-supplied
   * string rather than a trusted template.</p>
   *
   * @param locale locale, may be {@code null} which means no {@code Locale} specified.
   * @param key the key of the property
   * @return raw value, or {@code null} if the key does not exist in any properties file
   */
  @Nullable String getPropIfExists(@Nullable Locale locale, String key) {
    Objects.requireNonNull(key);

    if (StringUtils.isEmpty(key)) {
      throw new IllegalArgumentException("The key must not be empty.");
    }

    try {
      return getValue(locale, key);

    } catch (NoKeyInPropertiesFileException ex) {
      return null;
    }
  }

  /** Thrown when the requested key is not found in any properties file. */
  public static class NoKeyInPropertiesFileException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Constructs the exception with the missing key name. */
    public NoKeyInPropertiesFileException(String key) {
      super("No key in .properties. key: " + key);
    }
  }

  /** Thrown when the same key appears in more than one properties file. */
  public static class KeyDuplicatedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Constructs the exception with the duplicated key name. */
    public KeyDuplicatedException(String key) {
      super("Duplicated key in .properties. key: " + key);
    }
  }
}
