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

import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.ITEM_NAMES;
import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.MESSAGES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilBundleReader.KeyDuplicatedException;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilBundleReader.NoKeyInPropertiesFileException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link PropertiesFileUtil#addMessagesBaseName(String)}.
 */
@DisplayName("PropertiesFileUtil.addMessagesBaseName")
public class PropertiesFileUtilAdditionalMessagesBaseNameTest {

  private static final String BASE_NAME = "additional-base-name-test/app-messages";

  private final PropertiesFileUtilBundleReader messages =
      new PropertiesFileUtilBundleReader(MESSAGES);

  private final PropertiesFileUtilBundleReader itemNames =
      new PropertiesFileUtilBundleReader(ITEM_NAMES);

  @AfterEach
  void removeBaseName() {
    PropertiesFileUtilBundleReader.removeFromAdditionalMessagesBaseNameList(BASE_NAME);
  }

  @Test
  @DisplayName("not added: the file is not read")
  void notAdded() {
    assertThatThrownBy(() -> messages.getValue(Locale.ROOT, "additionalBaseName.message"))
        .isInstanceOf(NoKeyInPropertiesFileException.class);
  }

  @Test
  @DisplayName("added: read as messages, also as the fallback of item_names, with the locale")
  void added() {
    PropertiesFileUtil.addMessagesBaseName(BASE_NAME);

    assertThat(messages.getValue(Locale.ROOT, "additionalBaseName.message"))
        .isEqualTo("message in app-messages");
    assertThat(messages.getValue(Locale.JAPANESE, "additionalBaseName.message"))
        .isEqualTo("app-messages のメッセージ");
    // No fallback to the default locale: the file without a locale is used.
    assertThat(messages.getValue(Locale.ENGLISH, "additionalBaseName.message"))
        .isEqualTo("message in app-messages");
    assertThat(itemNames.getValue(Locale.ROOT, "additionalBaseName.itemName"))
        .isEqualTo("Item name in app-messages");
  }

  @Test
  @DisplayName("the base name is normalized: classpath:, a leading slash and dots")
  void normalized() {
    PropertiesFileUtil.addMessagesBaseName("classpath:/additional-base-name-test.app-messages");
    PropertiesFileUtil.addMessagesBaseName(" " + BASE_NAME + " ");

    assertThat(PropertiesFileUtilBundleReader.getAdditionalMessagesBaseNameList())
        .containsOnlyOnce(BASE_NAME);
    assertThat(messages.getValue(Locale.ROOT, "additionalBaseName.message"))
        .isEqualTo("message in app-messages");
  }

  @Test
  @DisplayName("messages, which is always read, is ignored")
  void messagesIgnored() {
    PropertiesFileUtil.addMessagesBaseName("messages");

    assertThat(PropertiesFileUtilBundleReader.getAdditionalMessagesBaseNameList())
        .doesNotContain("messages");
  }

  @Test
  @DisplayName("a key also in another messages file is reported as duplicated")
  void duplicated() {
    PropertiesFileUtilBundleReader.addToDynamicPostfixList("lib-core-test");
    PropertiesFileUtil.addMessagesBaseName(BASE_NAME);

    assertThatThrownBy(() -> messages.getValue(Locale.ROOT, "MSG1"))
        .isInstanceOf(KeyDuplicatedException.class);
  }

  @Test
  @DisplayName("an empty base name is rejected")
  void empty() {
    assertThatThrownBy(() -> PropertiesFileUtil.addMessagesBaseName("classpath:/"))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
