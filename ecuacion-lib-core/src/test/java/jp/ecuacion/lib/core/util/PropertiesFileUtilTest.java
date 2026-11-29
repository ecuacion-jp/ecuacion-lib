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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.HashMap;
import java.util.Locale;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg.ArgKind;
import jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilBundleReader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests for {@link PropertiesFileUtil}. */
@DisplayName("PropertiesFileUtil")
public class PropertiesFileUtilTest {

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtilBundleReader.addToDynamicPostfixList("lib-core-test");
  }

  @Test
  @DisplayName("getMessage with number format arg formats the number correctly")
  public void getMessage_objectArgs_numberFormat() {
    String result = PropertiesFileUtil.getMessage(Locale.ENGLISH, "MSG_WITH_NUMBER_FORMAT",
        new Object[] {1234567});
    assertThat(result).isEqualTo("formatted: 1,234,567");
  }

  // -------------------------------------------------------------------------
  // null locale
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("null locale is treated as LocaleUtil#getFallbackLocale()")
  class NullLocale {

    // jp.ecuacion.locale.use-root is not set in the tests,
    // so the fallback locale is the JVM default locale.
    // PERSON=John in messages_lib-core-test.properties, PERSON=Hans in the _de file.
    // KEY_IN_MSG=Hi, #{messages:PERSON}. exists only in the file without a locale.

    @Test
    @DisplayName("properties file is selected with the fallback locale")
    void fileSelection() {
      Locale prev = Locale.getDefault();
      try {
        Locale.setDefault(Locale.GERMAN);
        assertThat(PropertiesFileUtil.getMessage((Locale) null, "PERSON")).isEqualTo("Hans");
        assertThat(PropertiesFileUtil.getMessage("PERSON")).isEqualTo("Hans");
        // Locale.ROOT selects the file without a locale
        assertThat(PropertiesFileUtil.getMessage(Locale.ROOT, "PERSON")).isEqualTo("John");
      } finally {
        Locale.setDefault(prev);
      }
    }

    @Test
    @DisplayName("#{...} references are resolved with the fallback locale")
    void crossReference() {
      Locale prev = Locale.getDefault();
      try {
        Locale.setDefault(Locale.GERMAN);
        assertThat(PropertiesFileUtil.getMessage((Locale) null, "KEY_IN_MSG"))
            .isEqualTo("Hi, Hans.");
        assertThat(PropertiesFileUtil.getMessage(Locale.ROOT, "KEY_IN_MSG"))
            .isEqualTo("Hi, John.");
      } finally {
        Locale.setDefault(prev);
      }
    }

    @Test
    @DisplayName("application.properties is not affected")
    void application() {
      Locale prev = Locale.getDefault();
      try {
        Locale.setDefault(Locale.GERMAN);
        assertThat(PropertiesFileUtil.getApplication("TEST_KEY")).isEqualTo("TEST_APP");
      } finally {
        Locale.setDefault(prev);
      }
    }
  }

  // -------------------------------------------------------------------------
  // application.properties
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getApplication / hasApplication / getApplicationOrElse")
  class Application {

    @Test
    @DisplayName("getApplication: returns value for existing key")
    void getApplication_existingKey() {
      assertThat(PropertiesFileUtil.getApplication("TEST_KEY")).isEqualTo("TEST_APP");
    }

    @Test
    @DisplayName("getApplication: throws when key does not exist")
    void getApplication_missingKey() {
      assertThatThrownBy(() -> PropertiesFileUtil.getApplication("NO_SUCH_KEY"))
          .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("hasApplication: true for existing key")
    void hasApplication_existing() {
      assertThat(PropertiesFileUtil.hasApplication("TEST_KEY")).isTrue();
    }

    @Test
    @DisplayName("hasApplication: false for non-existing key")
    void hasApplication_missing() {
      assertThat(PropertiesFileUtil.hasApplication("NO_SUCH_KEY")).isFalse();
    }

    @Test
    @DisplayName("getApplicationOrElse: returns value when key exists")
    void getApplicationOrElse_existing() {
      assertThat(PropertiesFileUtil.getApplicationOrElse("TEST_KEY", "default"))
          .isEqualTo("TEST_APP");
    }

    @Test
    @DisplayName("getApplicationOrElse: returns default when key does not exist")
    void getApplicationOrElse_missing() {
      assertThat(PropertiesFileUtil.getApplicationOrElse("NO_SUCH_KEY", "default"))
          .isEqualTo("default");
    }

    @Test
    @DisplayName("getApplication: #{fileKind:key} is left as a literal, not resolved "
        + "(application.properties values must stay safe to also inject via Spring's @Value, "
        + "which uses #{...} as its own SpEL delimiter)")
    void getApplication_doesNotResolveHashBraceCrossReference() {
      assertThat(PropertiesFileUtil.getApplication("TEST_KEY_WITH_HASH_BRACE"))
          .isEqualTo("Hello, #{messages:MSG1}");
    }

  }

  // -------------------------------------------------------------------------
  // setApplicationResolver
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("setApplicationResolver")
  class ApplicationResolver {

    @AfterEach
    void clearResolver() {
      PropertiesFileUtil.setApplicationResolver(null);
    }

    @Test
    @DisplayName("getApplication: a registered resolver is used instead of the classpath value")
    void getApplication_resolverOverridesClasspathValue() {
      PropertiesFileUtil.setApplicationResolver(
          key -> key.equals("TEST_KEY") ? "FROM_ENV" : null);
      assertThat(PropertiesFileUtil.getApplication("TEST_KEY")).isEqualTo("FROM_ENV");
    }

    @Test
    @DisplayName("getApplication: throws when a resolver is registered but "
        + "has no value for the key (classpath is not consulted as a fallback)")
    void getApplication_throwsWhenResolverRegisteredButReturnsNull() {
      PropertiesFileUtil.setApplicationResolver(key -> null);
      assertThatThrownBy(() -> PropertiesFileUtil.getApplication("TEST_KEY"))
          .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("getApplication: once a resolver is registered, it takes full precedence "
        + "over a JVM system property (the resolver's own source, e.g. Spring's Environment, "
        + "is expected to already account for system properties itself)")
    void getApplication_resolverTakesPrecedenceOverSystemProperty() {
      PropertiesFileUtil.setApplicationResolver(key -> "FROM_ENV");
      System.setProperty("TEST_KEY", "FROM_SYSTEM_PROPERTY");
      try {
        assertThat(PropertiesFileUtil.getApplication("TEST_KEY")).isEqualTo("FROM_ENV");
      } finally {
        System.clearProperty("TEST_KEY");
      }
    }

    @Test
    @DisplayName("hasApplication: true when only the resolver (not the classpath) has the key")
    void hasApplication_trueWhenOnlyResolverHasKey() {
      PropertiesFileUtil.setApplicationResolver(
          key -> key.equals("ENV_ONLY_KEY") ? "true" : null);
      assertThat(PropertiesFileUtil.hasApplication("ENV_ONLY_KEY")).isTrue();
    }
  }

  // -------------------------------------------------------------------------
  // getMessage with Arg[]
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getMessage with Arg[]")
  class GetMessageWithArgArray {

    @Test
    @DisplayName("plain Object substituted into {0} placeholder")
    void plainObject() {
      assertThat(
          PropertiesFileUtil.getMessage(Locale.ENGLISH, "MSG_WITH_STRING_ARG", "hello"))
              .isEqualTo("value=hello");
    }

    @Test
    @DisplayName("Arg.message resolves message ID then substitutes")
    void argMessage() {
      Arg[] args = new Arg[] {Arg.message("MSG1")};
      assertThat(
          PropertiesFileUtil.getMessage(Locale.ENGLISH, "MSG_WITH_STRING_ARG", (Object[]) args))
              .isEqualTo("value=message 1.");
    }
  }

  // -------------------------------------------------------------------------
  // Arg#resolveAsString
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("Arg#resolveAsString")
  class ResolveAsString {

    @Test
    @DisplayName("MESSAGE_ID kind: resolves message from properties")
    void messageId() {
      assertThat(Arg.message("MSG1").resolveAsString(Locale.ENGLISH)).isEqualTo("message 1.");
    }

    @Test
    @DisplayName("FORMATTED_STRING kind: substitutes args into format string")
    void formattedString() {
      assertThat(Arg.formattedString("Hello {0}!", "world")
          .resolveAsString(Locale.ENGLISH)).isEqualTo("Hello world!");
    }

    @Test
    @DisplayName("FORMATTED_STRING with message arg: resolves inner message then formats")
    void formattedStringWithMessageArg() {
      assertThat(Arg.formattedString("value is {0}", Arg.message("MSG1"))
          .resolveAsString(Locale.ENGLISH)).isEqualTo("value is message 1.");
    }
  }

  // -------------------------------------------------------------------------
  // getConstant / hasConstant
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getConstant / hasConstant")
  class Constants {

    @Test
    @DisplayName("getConstant: returns value from constants.properties")
    void getConstant() {
      assertThat(PropertiesFileUtil.getConstant("TEST_CONSTANTS_KEY"))
          .isEqualTo("test constants value");
    }

    @Test
    @DisplayName("hasConstant: true for existing key")
    void hasConstant_existing() {
      assertThat(PropertiesFileUtil.hasConstant("TEST_CONSTANTS_KEY")).isTrue();
    }

    @Test
    @DisplayName("hasConstant: false for non-existing key")
    void hasConstant_missing() {
      assertThat(PropertiesFileUtil.hasConstant("NO_SUCH_CONSTANTS_KEY")).isFalse();
    }
  }

  // -------------------------------------------------------------------------
  // getItemName / hasItemName
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getItemName / hasItemName")
  class ItemNames {

    @Test
    @DisplayName("getItemName: finds key falling back to messages.properties")
    void getItemName() {
      assertThat(PropertiesFileUtil.getItemName(Locale.ENGLISH, "singleLayer.field"))
          .isEqualTo("test field");
    }

    @Test
    @DisplayName("hasItemName: true for key existing in messages fallback")
    void hasItemName_existing() {
      assertThat(PropertiesFileUtil.hasItemName("singleLayer.field")).isTrue();
    }

    @Test
    @DisplayName("hasItemName: false for non-existing key")
    void hasItemName_missing() {
      assertThat(PropertiesFileUtil.hasItemName("NO_SUCH_ITEM_KEY")).isFalse();
    }
  }

  // -------------------------------------------------------------------------
  // getEnumName / hasEnumName
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getEnumName / hasEnumName")
  class EnumNames {

    @Test
    @DisplayName("getEnumName: returns value from enum_names.properties")
    void getEnumName() {
      assertThat(PropertiesFileUtil.getEnumName("TEST_ENUM.A")).isEqualTo("Enum Value A");
    }

    @Test
    @DisplayName("hasEnumName: true for existing key")
    void hasEnumName_existing() {
      assertThat(PropertiesFileUtil.hasEnumName("TEST_ENUM.A")).isTrue();
    }

    @Test
    @DisplayName("hasEnumName: false for non-existing key")
    void hasEnumName_missing() {
      assertThat(PropertiesFileUtil.hasEnumName("NO_SUCH_ENUM_KEY")).isFalse();
    }
  }

  // -------------------------------------------------------------------------
  // hasMessage
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("hasMessage")
  class HasMessage {

    @Test
    @DisplayName("true for existing key")
    void existing() {
      assertThat(PropertiesFileUtil.hasMessage("MSG1")).isTrue();
    }

    @Test
    @DisplayName("false for non-existing key")
    void missing() {
      assertThat(PropertiesFileUtil.hasMessage("NO_SUCH_KEY")).isFalse();
    }
  }

  // -------------------------------------------------------------------------
  // Arg factory methods
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("Arg factory methods and getArgKind")
  class ArgFactories {

    @Test
    @DisplayName("getArgKind: returns correct kind for each factory")
    void getArgKind() {
      assertThat(Arg.message("x").getArgKind()).isEqualTo(ArgKind.MESSAGE_ID);
      assertThat(Arg.formattedString("x").getArgKind()).isEqualTo(ArgKind.FORMATTED_STRING);
    }

    @Test
    @DisplayName("formattedString(String): no-arg version returns the string as-is")
    void formattedStringNoArgs() {
      Arg arg = Arg.formattedString("plain text");
      assertThat(arg.resolveAsString(Locale.ENGLISH))
          .isEqualTo("plain text");
    }

    @Test
    @DisplayName("message(String, String[]): resolves with string args")
    void messageWithStringArgs() {
      Arg arg = Arg.message("MSG_WITH_STRING_ARG", "hello");
      assertThat(arg.resolveAsString(Locale.ENGLISH))
          .isEqualTo("value=hello");
    }

    @Test
    @DisplayName("message(String, Object...): resolves with plain Object arg")
    void messageWithArgArray() {
      Arg arg = Arg.message("MSG_WITH_STRING_ARG", "world");
      assertThat(arg.resolveAsString(Locale.ENGLISH))
          .isEqualTo("value=world");
    }

    @Test
    @DisplayName("get(Enum[], String): resolves message from specified file kinds")
    void getWithFileKinds() {
      Arg arg = Arg.fromFileKinds(
          new PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.MESSAGES}, "MSG1");
      assertThat(arg.resolveAsString(Locale.ENGLISH))
          .isEqualTo("message 1.");
    }

    @Test
    @DisplayName("get(Enum[], String, String[]): resolves with string args")
    void getWithFileKindsAndStringArgs() {
      Arg arg =
          Arg.fromFileKinds(new PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.MESSAGES},
              "MSG_WITH_STRING_ARG", "test");
      assertThat(arg.resolveAsString(Locale.ENGLISH))
          .isEqualTo("value=test");
    }

    @Test
    @DisplayName("get(Enum[], String, Object...): resolves with plain Object arg")
    void getWithFileKindsAndArgArray() {
      Arg arg =
          Arg.fromFileKinds(new PropertiesFileUtilFileKindEnum[] {PropertiesFileUtilFileKindEnum.MESSAGES},
              "MSG_WITH_STRING_ARG", "ok");
      assertThat(arg.resolveAsString(Locale.ENGLISH)).isEqualTo("value=ok");
    }

    @Test
    @DisplayName("fromFileKinds with empty fileKinds: throws IllegalArgumentException")
    void fromFileKindsWithEmptyFileKinds() {
      assertThatThrownBy(
          () -> Arg.fromFileKinds(new PropertiesFileUtilFileKindEnum[] {}, "MSG1"))
          .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("empty key: get* throws IllegalArgumentException, has* returns false")
    void emptyKey() {
      assertThatThrownBy(() -> PropertiesFileUtil.getMessage(""))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("The key must not be empty.");
      assertThatThrownBy(() -> PropertiesFileUtil.getApplication(""))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(PropertiesFileUtil.hasMessage("")).isFalse();
      assertThat(PropertiesFileUtil.getApplicationOrElse("", "default")).isEqualTo("default");
    }

    @Test
    @DisplayName("itemName(key): resolves from item_names properties")
    void itemName() {
      Arg arg = Arg.itemName("singleLayer.field");
      assertThat(arg.resolveAsString(Locale.ENGLISH)).isEqualTo("test field");
    }

    @Test
    @DisplayName("constant(key): resolves from constants properties")
    void constant() {
      Arg arg = Arg.constant("TEST_CONSTANTS_KEY");
      assertThat(arg.resolveAsString(Locale.ENGLISH)).isEqualTo("test constants value");
    }

    @Test
    @DisplayName("resolveAsString() (no-locale): delegates to resolveAsString(null)")
    void resolveAsStringNoLocale() {
      assertThat(Arg.message("MSG1").resolveAsString())
          .isEqualTo(Arg.message("MSG1").resolveAsString(null));
    }
  }

  // -------------------------------------------------------------------------
  // getMessage / getMessageWithItemName (no-locale overloads)
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getMessage / getMessageWithItemName no-locale overloads")
  class MessageNoLocaleOverloads {

    @Test
    @DisplayName("getMessage(key, args): no-locale overload returns same as locale-aware version")
    void getMessage_noLocale() {
      assertThat(PropertiesFileUtil.getMessage("MSG1"))
          .isEqualTo(PropertiesFileUtil.getMessage((Locale) null, "MSG1"));
    }

    @Test
    @DisplayName("getMessageWithItemName(locale, key): locale-aware version works")
    void getMessageWithItemName_withLocale() {
      String result = PropertiesFileUtil.getMessageWithItemName(Locale.ENGLISH, "MSG1");
      assertThat(result).contains("message 1.");
    }

    @Test
    @DisplayName("getMessageWithItemName(key, args): no-locale overload delegates correctly")
    void getMessageWithItemName_noLocale() {
      assertThat(PropertiesFileUtil.getMessageWithItemName("MSG1"))
          .isEqualTo(PropertiesFileUtil.getMessageWithItemName((Locale) null, "MSG1"));
    }

    @Test
    @DisplayName("getItemName(key): no-locale overload delegates correctly")
    void getItemName_noLocale() {
      assertThat(PropertiesFileUtil.getItemName("singleLayer.field"))
          .isEqualTo(PropertiesFileUtil.getItemName(null, "singleLayer.field"));
    }
  }

  // -------------------------------------------------------------------------
  // Validation messages
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("ValidationMessages / ValidationMessagesWithItemNames / ValidationMessagesPatternDescriptions")
  class ValidationMessages {

    private static final String VALIDATION_KEY = "TEST_VALIDATION_KEY";
    private static final String VALIDATION_WITH_ITEM_NAMES_KEY =
        "jakarta.validation.constraints.NotNull.message";
    private static final String PATTERN_DESC_KEY = "embeddedParameter";

    @Test
    @DisplayName("getValidationMessage(key, argMap): no-locale overload delegates correctly")
    void getValidationMessage_noLocale() {
      assertThat(PropertiesFileUtil.getValidationMessage(VALIDATION_KEY, new HashMap<>()))
          .isEqualTo(PropertiesFileUtil.getValidationMessage(null, VALIDATION_KEY, new HashMap<>()));
    }

    @Test
    @DisplayName("hasValidationMessage(key): true for existing key")
    void hasValidationMessage_existing() {
      assertThat(PropertiesFileUtil.hasValidationMessage(VALIDATION_KEY)).isTrue();
    }

    @Test
    @DisplayName("hasValidationMessage(key): false for non-existing key")
    void hasValidationMessage_missing() {
      assertThat(PropertiesFileUtil.hasValidationMessage("NO_SUCH_VALIDATION_KEY")).isFalse();
    }

    @Test
    @DisplayName("getValidationMessageWithItemName(key, argMap): no-locale overload delegates correctly")
    void getValidationMessageWithItemName_noLocale() {
      assertThat(PropertiesFileUtil.getValidationMessageWithItemName(
          VALIDATION_WITH_ITEM_NAMES_KEY, new HashMap<>()))
              .isEqualTo(PropertiesFileUtil.getValidationMessageWithItemName(
                  null, VALIDATION_WITH_ITEM_NAMES_KEY, new HashMap<>()));
    }

    @Test
    @DisplayName("hasValidationMessageWithItemName(key): true for existing key")
    void hasValidationMessageWithItemName_existing() {
      assertThat(PropertiesFileUtil.hasValidationMessageWithItemName(
          VALIDATION_WITH_ITEM_NAMES_KEY)).isTrue();
    }

    @Test
    @DisplayName("hasValidationMessageWithItemName(key): false for non-existing key")
    void hasValidationMessageWithItemName_missing() {
      assertThat(PropertiesFileUtil.hasValidationMessageWithItemName("NO_SUCH_KEY")).isFalse();
    }

    @Test
    @DisplayName("getValidationMessagePatternDescription(locale, key): returns value with explicit locale")
    void getValidationMessagePatternDescription_withLocale() {
      String result = PropertiesFileUtil.getValidationMessagePatternDescription(
          Locale.ENGLISH, PATTERN_DESC_KEY);
      assertThat(result).isNotNull().isNotEmpty();
    }

    @Test
    @DisplayName("getValidationMessagePatternDescription(key): no-locale overload delegates correctly")
    void getValidationMessagePatternDescription_noLocale() {
      assertThat(PropertiesFileUtil.getValidationMessagePatternDescription(PATTERN_DESC_KEY))
          .isEqualTo(PropertiesFileUtil.getValidationMessagePatternDescription(
              null, PATTERN_DESC_KEY));
    }

    @Test
    @DisplayName("hasValidationMessagePatternDescription(key): returns a boolean without throwing")
    void hasValidationMessagePatternDescription_callable() {
      boolean result = PropertiesFileUtil.hasValidationMessagePatternDescription(PATTERN_DESC_KEY);
      assertThat(result).isIn(true, false);
    }

    @Test
    @DisplayName("hasValidationMessagePatternDescription(key): false for non-existing key")
    void hasValidationMessagePatternDescription_missing() {
      assertThat(PropertiesFileUtil.hasValidationMessagePatternDescription("NO_SUCH_PATTERN_KEY"))
          .isFalse();
    }
  }
}
