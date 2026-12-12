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

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Provides utility methods for ecuacion library enums.
 * 
 * <p>In apps with ecuacion library the extended enum format is used. 
 *     The format of enums created by code-generator are also that kind.<br>
 *     It has following features:</p>
 * 
 * <ol>
 * <li>To have {@code code} property which is used 
 *     for saving the value in database, identifing html dropdown menu elements and others.</li>
 * <li>To have {@code display name} for each enum value, 
 *     which is obtained by {@code PropertyFFileUtil.getEnumName()}.</li>
 * </ol>
 * 
 * <p>Since enums have these features, EnumUtils from apache-commons-lang is not used 
 *     in the library (which does not mean its use is banned.)</p>
 */
public class EnumUtil {

  /**
   * Prevents other classes from instantiating it.
   */
  private EnumUtil() {}

  /**
  * Obtains the enum value from the code.
  *
  * <p>When the enum value corresponding to the code is not found,
  * throw RuntimeException.</p>
  *
  * @param <T> any enum class
  * @param enumClass enum class
  * @param code code
  * @return the enum value
  */
  public static <T> T getEnumFromCode(Class<@NonNull T> enumClass, String code) {
    Objects.requireNonNull(enumClass);
    Objects.requireNonNull(code);

    if (!enumClass.isEnum()) {
      throw new IllegalArgumentException();
    }

    for (EnumValueInfo<T> enumValue : getEnumInfo(enumClass).valueList) {
      if (enumValue.getCode().equals(code)) {
        return enumValue.getInstance();
      }
    }

    // Coming here means that non existent code set to the argument.
    throw new RuntimeException(
        "Enum: " + enumClass.getSimpleName() + " doesn't have the code. (code : " + code + ")");
  }

  /**
   * Returns true if the argument code exists in the enum class.
   *
   * <p>{@code null} code returns false: null is not a code of any enum value. Programming and
   * configuration mistakes are not hidden: {@code null} enumClass throws {@link
   * NullPointerException}, a non-enum class throws {@link IllegalArgumentException}, and an enum
   * without {@code getCode()} / {@code getDisplayName(Locale)} throws {@link RuntimeException},
   * the same as {@link #getEnumInfo(Class)}.</p>
   *
   * @param <T> any enum class
   * @param enumClass enum class
   * @param code code
   * @return true if the code exists in the enum class
   */
  public static <T> boolean hasEnumFromCode(Class<@NonNull T> enumClass, @Nullable String code) {
    for (EnumValueInfo<T> enumValue : getEnumInfo(enumClass).valueList) {
      if (enumValue.getCode().equals(code)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns paires of a code and a display name. 
   * This is mainly used for the dropdown item in html or other UI windows.
   * 
   * <p>You can designate an option to filter the elements in the enum class.<br>
   * You can set options as follows:</p>
   * 
   * <table>
   * <caption>kinds of options</caption>
   * <tr>
   * <th>option</th>
   * <th>description</th>
   * </tr>
   * <tr><td>including=value1|value2</td>
   * <td>"value1", "value2" are names of the elements of the enum. 
   *     Multiple selections of values available</td></tr>
   * <tr><td>excluding=value1|value2</td><td>Multiple selections of values available</td></tr>
   * <tr><td>firstCharOfCodeEqualTo=3|4</td><td>"3", "4" is codes of the elements of the enum. 
   *     Multiple selections of values available</td></tr>
   * <tr><td>firstCharOfCodeLessThanOrEqualTo=3</td>
   * <td>"3", "4" are the first character of codes of the elements of the enum. 
   *     Multiple selections of values available</td></tr>
   * <tr><td>firstCharOfCodeGreaterThanOrEqualTo=3</td>
   * <td>"3", "4" are the first character of codes of the elements of the enum. 
   *     Multiple selections of values available</td></tr>
   * </table>
   * 
   * <p>You can use only 1 option from the above. you cannot use multiple options at once. 
   *     "|" is the separator of values.</p>
   *
   * <p>Option keys are accepted both in lower camel case ({@code including})
   *     and in upper snake case ({@code INCLUDING}). An unsupported option key
   *     (like a misspelled one) throws {@link IllegalArgumentException}.
   *     Empty segments (like a trailing comma in {@code "including=VALUE_A,"})
   *     and {@code null} / {@code ""} as {@code optionsString} are ignored.</p>
   *
   * @param <T> any enum
   * @param enumClass enum class
   * @param locale locale of the display names, may be {@code null}
   *     which is treated as {@link LocaleUtil#getFallbackLocale()}
   * @param optionsString options, may be {@code null}
   * @return list of pairs of a code and a display name
   * @throws IllegalArgumentException when an unsupported option key is specified,
   *     or the value of an option is not specified
   */
  public static <T> List<String[]> getListForHtmlSelect(Class<@NonNull T> enumClass,
      @Nullable Locale locale, @Nullable String optionsString) {
    optionsString = (optionsString == null) ? "" : optionsString;
    String[] options = optionsString.split(",", -1);
    EnumClassInfo<T> enumInfo = getEnumInfo(enumClass, locale);

    // Create the map which stores optionKey, optionValue
    Map<String, String> optionMap = new HashMap<>();
    for (String option : options) {
      // Empty segments (like a trailing comma) are ignored
      // since an option string is often built conditionally in templates.
      if (option.isEmpty()) {
        continue;
      }

      String[] parts = option.split("=", -1);
      String optionKey = parts[0];
      String optionValue = parts.length == 1 ? null : parts[1];

      if (!ListForHtmlSelectOptionEnum.getNameSet().contains(optionKey)) {
        throw new IllegalArgumentException("The option key is not supported: '" + optionKey
            + "'. Supported keys: " + ListForHtmlSelectOptionEnum.getLowerCamelNames()
            + " (upper snake case like 'INCLUDING' is also accepted)");
      }

      optionMap.put(optionKey, optionValue);
    }

    if (optionMap.size() > 1) {
      // An error occurs when multiple options set.
      throw new RuntimeException(
          "Multiple options cannot be set. (" + optionMap.keySet().toString() + ")");
    }

    if (optionMap.isEmpty()) {
      // Add all and end since no options exist.
      return enumInfo.getValueList().stream()
          .map(value -> new String[] {value.getCode(), value.getLabel()})
          .toList();
    }

    // The following is the case that optionMap.size() == 1
    String rawOptionKey = optionMap.keySet().stream().toList().get(0);
    String optionValue = optionMap.get(rawOptionKey);

    // Option keys are accepted both in lower camel case ("including")
    // and in upper snake case ("INCLUDING"). matchesOption uses lower camel case.
    String optionKey = rawOptionKey.equals(rawOptionKey.toUpperCase(Locale.ROOT))
        ? StringUtil.getLowerCamelFromSnake(rawOptionKey)
        : rawOptionKey;

    if (optionValue == null) {
      throw new IllegalArgumentException("The value of the option is not specified. "
          + "Specify it like '" + rawOptionKey + "=value'. (option: " + rawOptionKey + ")");
    }

    if (optionValue.isEmpty() && (optionKey.equals("firstCharOfCodeLessThanOrEqualTo")
        || optionKey.equals("firstCharOfCodeGreaterThanOrEqualTo"))) {
      throw new IllegalArgumentException(
          "The value of the option must not be empty. (option: " + rawOptionKey + ")");
    }

    return enumInfo.getValueList().stream()
        .filter(value -> matchesOption(value, optionKey, optionValue))
        .map(value -> new String[] {value.getCode(), value.getLabel()})
        .toList();
  }

  private static <T> boolean matchesOption(EnumValueInfo<T> value, String optionKey,
      String optionValue) {
    return switch (optionKey) {
      case "including" -> Arrays.asList(optionValue.split("\\|")).contains(value.getName());
      case "excluding" -> !Arrays.asList(optionValue.split("\\|")).contains(value.getName());
      case "firstCharOfCodeEqualTo" -> Arrays.asList(optionValue.split("\\|"))
          .contains(value.getCode().substring(0, 1));
      case "firstCharOfCodeLessThanOrEqualTo" -> value.getCode().substring(0, 1).getBytes(
          StandardCharsets.US_ASCII)[0] <= optionValue.getBytes(StandardCharsets.US_ASCII)[0];
      case "firstCharOfCodeGreaterThanOrEqualTo" -> value.getCode().substring(0, 1).getBytes(
          StandardCharsets.US_ASCII)[0] >= optionValue.getBytes(StandardCharsets.US_ASCII)[0];
      default -> false;
    };
  }

  /**
   * Returns enum class info. {@link LocaleUtil#getFallbackLocale()} is used
   *     for display name of the enum.
   * 
   * @param <T> any enum
   * @param enumClass enum class
   * @return EnumClassInfo
   */
  public static <T> EnumUtil.EnumClassInfo<T> getEnumInfo(Class<@NonNull T> enumClass) {
    return getEnumInfo(enumClass, null);
  }

  /**
   * Returns enum class info.
   * 
   * @param <T> any enum
   * @param enumClass enum class
   * @param locale locale of the display names, may be {@code null}
   *     which is treated as {@link LocaleUtil#getFallbackLocale()}
   * @return EnumClassInfo 
   */
  public static <T> EnumUtil.EnumClassInfo<T> getEnumInfo(Class<@NonNull T> enumClass,
      @Nullable Locale locale) {
    Objects.requireNonNull(enumClass);
    locale = locale == null ? LocaleUtil.getFallbackLocale() : locale;

    List<EnumUtil.EnumValueInfo<T>> valueList = new ArrayList<>();
    String enumClassName = enumClass.getSimpleName();

    if (!enumClass.isEnum()) {
      throw new IllegalArgumentException();
    }

    for (T enumValue : Objects.requireNonNull(enumClass.getEnumConstants())) {
      String name = enumValue.toString();

      try {
        Method codeMethod = enumClass.getMethod("getCode", (Class<?>[]) null);
        String code = (String) codeMethod.invoke(enumValue, (Object[]) null);

        Method displayNameMethod =
            enumClass.getMethod("getDisplayName", (Class<?>[]) new Class<?>[] {Locale.class});
        String displayName = (String) displayNameMethod.invoke(enumValue, locale);

        valueList.add(new EnumUtil.EnumValueInfo<T>(name, Objects.requireNonNull(code),
            Objects.requireNonNull(displayName), enumValue, enumClassName));

      } catch (Exception ex) {
        throw new RuntimeException(ex);
      }
    }

    @NonNull
    String simpleName = enumClass.getSimpleName();
    return new EnumUtil.EnumClassInfo<T>(simpleName, valueList);
  }

  private static enum ListForHtmlSelectOptionEnum {
    //@formatter:off
    INCLUDING, EXCLUDING, FIRST_CHAR_OF_CODE_EQUAL_TO, FIRST_CHAR_OF_CODE_LESS_THAN_OR_EQUAL_TO, 
    FIRST_CHAR_OF_CODE_GREATER_THAN_OR_EQUAL_TO;
    //@formatter:on

    static Set<String> getNameSet() {
      Set<String> rtnSet = new HashSet<>();
      for (ListForHtmlSelectOptionEnum anEnum : ListForHtmlSelectOptionEnum.values()) {
        rtnSet.add(anEnum.name());

        // Add camelcase string too.
        String enumString = anEnum.name();
        rtnSet.add(StringUtil.getLowerCamelFromSnake(enumString));
      }

      return rtnSet;
    }

    static String getLowerCamelNames() {
      return StringUtil.getCsvWithSpace(Arrays.stream(ListForHtmlSelectOptionEnum.values())
          .map(anEnum -> StringUtil.getLowerCamelFromSnake(anEnum.name())).toArray(String[]::new));
    }
  }

  /**
   * Contains Enum Class info.
   */
  public static class EnumClassInfo<T> {
    private String enumClassName;
    private List<EnumValueInfo<T>> valueList;

    /**
     * Constructs a new instance.
     * 
     * @param enumClassName the name of the enum class
     * @param valueList the list of the enum elements
     */
    public EnumClassInfo(String enumClassName, List<EnumValueInfo<T>> valueList) {
      this.enumClassName = enumClassName;
      this.valueList = valueList;
    }

    public String getEnumClassName() {
      return enumClassName;
    }

    public List<EnumValueInfo<T>> getValueList() {
      return valueList;
    }
  }

  /**
   * Contains Enum value info.
   */
  public static class EnumValueInfo<T> {
    private String name;
    private String code;
    private String displayName;
    private T instance;

    private String enumClassName;

    /** 
     * Constructs a new instance.
     * 
     * @param name the name of the enum element
     * @param code the code of the enum element
     * @param label the display name of the enum element
     * @param instance the instance of the enum value
     * @param enumClassName the name of the enum class
     */
    public EnumValueInfo(String name, String code, String label, T instance, String enumClassName) {
      this.name = name;
      this.code = code;
      this.displayName = label;
      this.instance = instance;
      this.enumClassName = enumClassName;
    }

    public String getName() {
      return name;
    }

    public String getCode() {
      return code;
    }

    public String getLabel() {
      return displayName;
    }

    public T getInstance() {
      return instance;
    }

    public String getEnumClassName() {
      return enumClassName;
    }
  }
}
