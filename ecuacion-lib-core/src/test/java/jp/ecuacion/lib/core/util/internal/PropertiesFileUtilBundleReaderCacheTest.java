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

import static jp.ecuacion.lib.core.util.enums.PropertiesFileUtilFileKindEnum.MESSAGES;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for the cache of {@link PropertiesFileUtilBundleReader}. */
@DisplayName("PropertiesFileUtilBundleReader cache")
public class PropertiesFileUtilBundleReaderCacheTest {

  private static final String NOT_EXIST = "non-exist-file-for-cache-test";
  private static final String BASE_NAME = "additional-base-name-test/cache-test-messages";
  private static final String KEY = "cacheTest.message";

  /** The file is written while the tests are running. */
  private static final Path FILE = Path.of("target", "test-classes", BASE_NAME + ".properties");

  private final PropertiesFileUtilBundleReader messages =
      new PropertiesFileUtilBundleReader(MESSAGES);

  @BeforeEach
  @AfterEach
  void reset() throws IOException {
    Files.deleteIfExists(FILE);
    PropertiesFileUtilBundleReader.removeFromAdditionalMessagesBaseNameList(BASE_NAME);
    PropertiesFileUtil.clearCache();
  }

  private PropertiesFileUtilBundleReader readerOf(String prefix) {
    return new PropertiesFileUtilBundleReader(new String[][] {new String[] {prefix}});
  }

  @Test
  @DisplayName("a file which does not exist is also cached, per locale")
  void notFoundIsCached() {
    PropertiesFileUtilBundleReader reader = readerOf(NOT_EXIST);
    assertThat(PropertiesFileUtilBundleReader.isCached(NOT_EXIST, Locale.JAPANESE)).isFalse();

    assertThat(reader.hasProp(Locale.JAPANESE, "key")).isFalse();
    assertThat(PropertiesFileUtilBundleReader.isCached(NOT_EXIST, Locale.JAPANESE)).isTrue();
    assertThat(PropertiesFileUtilBundleReader.isCached(NOT_EXIST, Locale.ENGLISH)).isFalse();

    // Nothing is looked for the second time.
    int size = PropertiesFileUtilBundleReader.getBundleCacheSize();
    assertThat(reader.hasProp(Locale.JAPANESE, "key2")).isFalse();
    assertThat(PropertiesFileUtilBundleReader.getBundleCacheSize()).isEqualTo(size);
  }

  @Test
  @DisplayName("no locale is treated as Locale.ROOT")
  void nullLocale() {
    assertThat(readerOf(NOT_EXIST).hasProp("key")).isFalse();

    assertThat(PropertiesFileUtilBundleReader.isCached(NOT_EXIST, Locale.ROOT)).isTrue();
  }

  @Test
  @DisplayName("a file added or changed while running is read after clearCache")
  void clearCache() throws IOException {
    PropertiesFileUtil.addMessagesBaseName(BASE_NAME);
    assertThat(messages.hasProp(Locale.ROOT, KEY)).isFalse();

    Files.writeString(FILE, KEY + "=first\n");
    assertThat(messages.hasProp(Locale.ROOT, KEY)).isFalse();
    PropertiesFileUtil.clearCache();
    assertThat(messages.getValue(Locale.ROOT, KEY)).isEqualTo("first");

    Files.writeString(FILE, KEY + "=second\n");
    assertThat(messages.getValue(Locale.ROOT, KEY)).isEqualTo("first");
    PropertiesFileUtil.clearCache();
    assertThat(messages.getValue(Locale.ROOT, KEY)).isEqualTo("second");
  }

  @Test
  @DisplayName("a base name added after the file was looked for is read")
  void addedAfterLookup() {
    String baseName = "additional-base-name-test/app-messages";
    // Cached as not found, since it is not in the list yet.
    assertThat(readerOf(baseName).hasProp(Locale.ROOT, "additionalBaseName.message")).isFalse();

    try {
      PropertiesFileUtil.addMessagesBaseName(baseName);
      assertThat(messages.getValue(Locale.ROOT, "additionalBaseName.message"))
          .isEqualTo("message in app-messages");
    } finally {
      PropertiesFileUtilBundleReader.removeFromAdditionalMessagesBaseNameList(baseName);
    }
  }

  @Test
  @DisplayName("the size is limited even if any number of locales are requested")
  void sizeIsLimited() {
    PropertiesFileUtilBundleReader reader = readerOf(NOT_EXIST);
    int max = PropertiesFileUtilBundleReader.MAX_BUNDLE_CACHE_SIZE;
    int filesPerLookup = reader.getPostfixes().size();

    for (int i = 0; i <= max / filesPerLookup + 1; i++) {
      reader.hasProp(Locale.of("en", "US", "variant" + i), "key");
      assertThat(PropertiesFileUtilBundleReader.getBundleCacheSize()).isLessThanOrEqualTo(max);
    }
  }
}
