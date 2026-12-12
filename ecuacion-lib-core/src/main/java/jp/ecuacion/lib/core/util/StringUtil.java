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

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Provides string-related utility methods.
 * 
 * <ul>
 * <li>Methods which StringUtils in apache-commons-lang has are not implemented in this class.
 *     Use StringUtils.</li>
 * <li>The way of implementation follows to the one of apache-commons-lang.</li>
 * </ul>
 */
public class StringUtil {

  /**
   * Prevents other classes from instantiating it.
   */
  private StringUtil() {}

  /**
   * Returns a lowerCamelCase string from a snake case string.
   * 
   * @param snakeCaseString snakeCaseString
   * @return camel case string
   */
  public static String getLowerCamelFromSnake(String snakeCaseString) {
    Objects.requireNonNull(snakeCaseString);

    // Throw an exception if "_" exists at the start or end because it means it's not a snake case.
    if (snakeCaseString.startsWith("_")) {
      throw new RuntimeException(
          "snake-case string cannot start with '_'. (argment string: '" + snakeCaseString + "')");
    }

    if (snakeCaseString.endsWith("_")) {
      throw new RuntimeException(
          "snake-case string cannot end with '_'. (argment string: '" + snakeCaseString + "')");
    }

    // Throw an exception if continuous '_' exists.
    if (snakeCaseString.contains("__")) {
      throw new RuntimeException("snake-case strings are not supposed to have '__' "
          + "(double underscores). (argument string: '" + snakeCaseString + "')");
    }

    // snake string can be like "validation_messages_ja", "VALIDATION_MESSAGES_JA" and
    // "ValidationMessages_ja".
    // Lower camel strings for these are supposed to be "validationMessagesJa",
    // "validationMessagesJa" and "validationMessagesJa".
    // To realize the transformation of 2nd one, argument.toLowerCase() is needed
    // but it makes "validationmessagesJa" (m is changed to lowercase).
    // It's not good so only the strings without lower case alphabets are changed to lower case.
    Pattern pattern = Pattern.compile("^[A-Z0-9_]*$");
    if (pattern.matcher(snakeCaseString).find()) {
      snakeCaseString = snakeCaseString.toLowerCase(Locale.ROOT);
    }

    String lowStr = StringUtils.uncapitalize(snakeCaseString);
    while (lowStr.indexOf("_") >= 0) {
      int firstUsPos = lowStr.indexOf("_");
      lowStr = lowStr.substring(0, firstUsPos)
          + lowStr.substring(firstUsPos + 1, firstUsPos + 2).toUpperCase(Locale.ROOT)
          + lowStr.substring(firstUsPos + 2);
    }

    return lowStr;
  }

  /**
   * Returns a upperCamelCase string from a snake case string.
   * 
   * @param snakeCaseString snakeCaseString
   * @return camel case string
   */
  public static String getUpperCamelFromSnake(String snakeCaseString) {
    return StringUtils.capitalize(getLowerCamelFromSnake(snakeCaseString));
  }

  /**
   * Returns a lowerSnakeCase string from a camel case string.
   * 
   * @param camelCaseString camel case string
   * @return lower snake case string
   */
  public static String getLowerSnakeFromCamel(String camelCaseString) {
    // uncapitalized
    camelCaseString = StringUtils.uncapitalize(camelCaseString);

    char[] chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    for (char c : chars) {
      String s = String.valueOf(c);
      camelCaseString = camelCaseString.replaceAll(s, "_" + s.toLowerCase(Locale.ROOT));
    }

    return camelCaseString;
  }

  /* ■□■□ number ■□■□ */

  /**
   * Returns the number with grouping separators, like {@code "1,234,567"} for {@code "1234567"}.
   *
   * <p>The result does not depend on the default locale.
   *     It always uses {@code ","} as the grouping separator and {@code "."} as the decimal
   *     separator. Use {@link #toNumberWithGroupingSeparators(String, Locale)}
   *     to format it in the way of a specific locale.</p>
   *
   * <p>Unlike the general rule of ecuacion-lib for an omitted locale
   *     ({@link LocaleUtil#getFallbackLocale()}), {@code Locale.ROOT} is used on purpose,
   *     so that the result never depends on the runtime environment.
   *     (The former {@code toCurrencyFormat}, which depended on the default locale,
   *     was replaced by this method for that reason.)</p>
   *
   * <p>The number of digits after the decimal point is kept as it is in {@code number}
   *     (for example, {@code "1234.50"} results in {@code "1,234.50"}).</p>
   *
   * @param number a string which {@link BigDecimal#BigDecimal(String)} accepts,
   *     like {@code "1234567"}, {@code "-1234.5"}
   * @return the number with grouping separators
   * @throws NumberFormatException when {@code number} is not a valid number
   */
  public static String toNumberWithGroupingSeparators(String number) {
    return toNumberWithGroupingSeparators(number, Locale.ROOT);
  }

  /**
   * Returns the number with grouping separators of the designated locale,
   *     like {@code "1.234.567"} for {@code "1234567"} with {@code Locale.GERMANY}.
   *
   * <p>The number of digits after the decimal point is kept as it is in {@code number}
   *     (for example, {@code "1234.50"} results in {@code "1.234,50"} with
   *     {@code Locale.GERMANY}).</p>
   *
   * @param number a string which {@link BigDecimal#BigDecimal(String)} accepts,
   *     like {@code "1234567"}, {@code "-1234.5"}
   * @param locale the locale which determines the grouping separator and the decimal separator
   * @return the number with grouping separators
   * @throws NumberFormatException when {@code number} is not a valid number
   */
  public static String toNumberWithGroupingSeparators(String number, Locale locale) {
    Objects.requireNonNull(number);
    Objects.requireNonNull(locale);

    BigDecimal value = new BigDecimal(number);
    // NumberFormat rounds to 3 fraction digits by default. Keep the digits of the input instead.
    int fractionDigits = Math.max(value.scale(), 0);

    NumberFormat formatter = NumberFormat.getNumberInstance(locale);
    formatter.setMinimumFractionDigits(fractionDigits);
    formatter.setMaximumFractionDigits(fractionDigits);
    return formatter.format(value);
  }

  /* ■□■□ separated values ■□■□ */

  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   *
   * <p>{@code null} is not accepted as an argument or as an element of {@code array}.
   *     Pass {@code ""} when no separator or no enclosing string is needed,
   *     and convert {@code null} elements explicitly (like {@code x == null ? "" : x})
   *     before calling this method.</p>
   * 
   * @param array string array
   * @param separator separator string
   * @param leftHandSideEnclosedBy string put before each element
   * @param rightHandSideEnclosedBy string put after each element
   * @return String
   * @throws NullPointerException when an argument or an element of {@code array} is
   *     {@code null}
   */
  public static String getSeparatedValuesString(String[] array, String separator,
      String leftHandSideEnclosedBy, String rightHandSideEnclosedBy) {
    Objects.requireNonNull(array, "array");
    Objects.requireNonNull(separator, "separator");
    Objects.requireNonNull(leftHandSideEnclosedBy, "leftHandSideEnclosedBy");
    Objects.requireNonNull(rightHandSideEnclosedBy, "rightHandSideEnclosedBy");

    boolean is1stTime = true;
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < array.length; i++) {
      String value = Objects.requireNonNull(array[i], "array[" + i + "]");
      if (is1stTime) {
        is1stTime = false;

      } else {
        sb.append(separator);
      }

      sb.append(leftHandSideEnclosedBy + value + rightHandSideEnclosedBy);
    }

    return sb.toString();
  }

  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   * 
   * @param collection string collection
   * @param separator separator string
   * @return String
   * @throws NullPointerException when an argument or an element is {@code null}
   */
  public static String getSeparatedValuesString(Collection<String> collection, String separator,
      String leftHandSideEnclosedBy, String rightHandSideEnclosedBy) {

    return getSeparatedValuesString(collection.toArray(String[]::new), separator,
        leftHandSideEnclosedBy, rightHandSideEnclosedBy);
  }

  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   * 
   * @param array string array
   * @param separator separator string
   * @return String
   * @throws NullPointerException when an argument or an element is {@code null}
   */
  public static String getSeparatedValuesString(String[] array, String separator,
      String elementEnclosedBy) {

    return getSeparatedValuesString(array, separator, elementEnclosedBy, elementEnclosedBy);
  }

  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   * 
   * @param collection string collection
   * @param separator separator string
   * @return String
   * @throws NullPointerException when an argument or an element is {@code null}
   */
  public static String getSeparatedValuesString(Collection<String> collection, String separator,
      String elementEnclosedBy) {

    return getSeparatedValuesString(collection.toArray(String[]::new), separator,
        elementEnclosedBy);
  }

  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   * 
   * @param array string array
   * @param separator separator string
   * @return String
   * @throws NullPointerException when an argument or an element is {@code null}
   */
  public static String getSeparatedValuesString(String[] array, String separator) {

    return getSeparatedValuesString(array, separator, "");
  }


  /**
   * Returns String with values separated by {@code separator}.
   * 
   * <p>If you set "," as {@code separator}, you'll get csv String.</p>
   * 
   * @param collection string collection
   * @return String
   * @throws NullPointerException when an argument or an element is {@code null}
   */
  public static String getSeparatedValuesString(Collection<@NonNull String> collection,
      String separator) {

    return getSeparatedValuesString(collection.toArray(String[]::new), separator);
  }

  /**
   * Returns csv from string array.
   * 
   * @param array string array
   * @return csv
   * @throws NullPointerException when an element is {@code null}
   */
  public static String getCsv(String... array) {
    return getSeparatedValuesString(array, ",");
  }

  /**
   * Returns csv from list of string.
   * 
   * @param collection collection of string.
   * @return csv.
   * @throws NullPointerException when an element is {@code null}
   */
  public static String getCsv(Collection<String> collection) {
    return getCsv(collection.toArray(String[]::new));
  }

  /**
   * Returns csv with spaces after commas from list of string.
   * 
   * <p>This is used not for creating csv file, but for logging or program code creation.</p>
   * 
   * @param array list of string.
   * @return csv with spaces after commas.
   * @throws NullPointerException when an element is {@code null}
   */
  public static String getCsvWithSpace(String... array) {
    return getSeparatedValuesString(array, ", ");
  }

  /**
   * Returns csv with spaces after commas from list of string.
   * 
   * <p>This is used not for creating csv file, but for logging or program code creation.</p>
   * 
   * @param collection collection of string.
   * @return csv with spaces after commas.
   * @throws NullPointerException when an element is {@code null}
   */
  public static String getCsvWithSpace(Collection<String> collection) {
    return getCsvWithSpace(collection.toArray(String[]::new));
  }

  /* ■□■□ object ■□■□ */

  /**
   * Returns {@code true} if the value is {@code null}
   *     or is a {@code CharSequence} (like {@code String}) of length {@code 0}.
   *
   * <p>This is used to check {@code Object}-typed values that may hold a {@code CharSequence},
   *     such as field values obtained via reflection.
   *     As with {@code jakarta.validation.constraints.NotEmpty},
   *     any {@code CharSequence} is checked, not only {@code String}.</p>
   *
   * @param value the value to check
   * @return {@code true} if the value is {@code null} or a {@code CharSequence} of length
   *     {@code 0}
   */
  public static boolean isObjectNullOrEmpty(@Nullable Object value) {
    return value == null || (value instanceof CharSequence cs && cs.length() == 0);
  }
}
