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
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for {@link DateTimeApiUtil}. */
@DisplayName("DateTimeApiUtil")
public class DateTimeApiUtilTest {

  @Test
  @DisplayName("getLocalDateTimeDisplayString(LocalDateTime) formats correctly")
  public void getLocalDateTimeDisplayString_localDateTime() {
    LocalDateTime dateTime = LocalDateTime.of(2001, 1, 1, 1, 1, 1, 111);
    assertThat(DateTimeApiUtil.getLocalDateTimeDisplayString(dateTime))
        .isEqualTo("2001-01-01 01:01:01");
  }

  @Test
  @DisplayName("getLocalDateTimeDisplayString(OffsetDateTime) converts to target zone")
  public void getLocalDateTimeDisplayString_offsetDateTime() {
    OffsetDateTime dateTime =
        OffsetDateTime.of(LocalDateTime.of(2001, 1, 1, 1, 1, 1, 111), ZoneOffset.UTC);
    assertThat(DateTimeApiUtil.getLocalDateTimeDisplayString(dateTime, ZoneOffset.ofHours(9)))
        .isEqualTo("2001-01-01 10:01:01");
  }

  @Test
  @DisplayName("getOffsetDateTimeDisplayString formats with offset suffix")
  public void getOffsetDateTimeDisplayString() {
    OffsetDateTime dateTime =
        OffsetDateTime.of(LocalDateTime.of(2001, 1, 1, 1, 1, 1, 111), ZoneOffset.UTC);
    assertThat(DateTimeApiUtil.getOffsetDateTimeDisplayString(dateTime, ZoneOffset.ofHours(9)))
        .isEqualTo("2001-01-01 10:01:01 +09:00");
  }

  @Test
  @DisplayName("getLocalDateTime parses date with dash separator")
  public void getLocalDateTime_dashSeparator() {
    LocalDateTime result = DateTimeApiUtil.getLocalDateTime("2001-01-01 01:01:01");
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(1);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
  }

  @Test
  @DisplayName("getLocalDateTime parses date with slash separator")
  public void getLocalDateTime_slashSeparator() {
    LocalDateTime result = DateTimeApiUtil.getLocalDateTime("2001/01/01 01:01:01");
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(1);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
  }

  @Test
  @DisplayName("getLocalDateTime parses date with 'T' separator between date and time")
  public void getLocalDateTime_tSeparator() {
    LocalDateTime result = DateTimeApiUtil.getLocalDateTime("2001-01-01T01:01:01");
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(1);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
  }

  @Test
  @DisplayName("getLocalDateTime parses date with sub-second precision")
  public void getLocalDateTime_withMilliseconds() {
    LocalDateTime result = DateTimeApiUtil.getLocalDateTime("2001-01-01 01:01:01.123");
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(1);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
    assertThat(result.getNano()).isEqualTo(123000000);
  }

  @Test
  @DisplayName("getLocalDateTime throws when day of month is not zero-padded")
  public void getLocalDateTime_unpadded_throws() {
    assertThatThrownBy(() -> DateTimeApiUtil.getLocalDateTime("2001-01-1 01:01:01"))
        .isInstanceOf(Exception.class);
  }

  @Test
  @DisplayName("getOffsetDateTime parses offset string with '+00:00' suffix")
  public void getOffsetDateTime_plusZeroOffset() {
    OffsetDateTime tmp = DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01+00:00");
    LocalDateTime result = tmp.withOffsetSameInstant(ZoneOffset.ofHours(9)).toLocalDateTime();
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(10);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
  }

  @Test
  @DisplayName("getOffsetDateTime parses offset string with ' +00:00' suffix (space before sign)")
  public void getOffsetDateTime_spacedPlusZeroOffset() {
    OffsetDateTime tmp = DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01 +00:00");
    LocalDateTime result = tmp.withOffsetSameInstant(ZoneOffset.ofHours(9)).toLocalDateTime();
    assertThat(result.getYear()).isEqualTo(2001);
    assertThat(result.getMonthValue()).isEqualTo(1);
    assertThat(result.getDayOfMonth()).isEqualTo(1);
    assertThat(result.getHour()).isEqualTo(10);
    assertThat(result.getMinute()).isEqualTo(1);
    assertThat(result.getSecond()).isEqualTo(1);
  }

  @Test
  @DisplayName("getOffsetDateTime parses a negative offset")
  public void getOffsetDateTime_negativeOffset() {
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01-05:00")).isEqualTo(
        OffsetDateTime.of(2001, 1, 1, 1, 1, 1, 0, ZoneOffset.ofHours(-5)));
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01T01:01:01 -05:30")).isEqualTo(
        OffsetDateTime.of(2001, 1, 1, 1, 1, 1, 0, ZoneOffset.ofHoursMinutes(-5, -30)));
  }

  @Test
  @DisplayName("getOffsetDateTime parses 'Z' as UTC")
  public void getOffsetDateTime_zulu() {
    OffsetDateTime expected = OffsetDateTime.of(2001, 1, 1, 1, 1, 1, 0, ZoneOffset.UTC);
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01T01:01:01Z")).isEqualTo(expected);
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01 Z")).isEqualTo(expected);
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01T01:01:01.123Z"))
        .isEqualTo(expected.withNano(123_000_000));
  }

  @Test
  @DisplayName("getOffsetDateTime still parses a positive offset other than +00:00")
  public void getOffsetDateTime_positiveOffset() {
    assertThat(DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01+09:00")).isEqualTo(
        OffsetDateTime.of(2001, 1, 1, 1, 1, 1, 0, ZoneOffset.ofHours(9)));
  }

  @Test
  @DisplayName("getLocalDateTimeDisplayString(OffsetDateTime, null) throws NullPointerException")
  @SuppressWarnings({"null", "NullAway"})
  public void getLocalDateTimeDisplayString_offsetDateTime_nullZone() {
    OffsetDateTime dateTime =
        OffsetDateTime.of(LocalDateTime.of(2001, 1, 1, 1, 1, 1), ZoneOffset.UTC);
    assertThatThrownBy(() -> DateTimeApiUtil.getLocalDateTimeDisplayString(dateTime, null))
        .isInstanceOf(NullPointerException.class).hasMessage("zoneId");
  }

  @Test
  @DisplayName("getTimestampStringForFilename formats as yyyy-MM-dd-HH-mm-ss-SSSSSS")
  public void getTimestampStringForFilename() {
    LocalDateTime dateTime = LocalDateTime.of(2001, 1, 1, 1, 1, 1, 0);
    assertThat(DateTimeApiUtil.getTimestampStringForFilename(dateTime))
        .isEqualTo("2001-01-01-01-01-01-000000");
  }

  @Test
  @DisplayName("getOffsetDateTimeDisplayString(OffsetDateTime, null) throws NullPointerException")
  @SuppressWarnings({"null", "NullAway"})
  public void getOffsetDateTimeDisplayString_nullZone() {
    OffsetDateTime dateTime =
        OffsetDateTime.of(LocalDateTime.of(2001, 1, 1, 1, 1, 1), ZoneOffset.UTC);
    assertThatThrownBy(() -> DateTimeApiUtil.getOffsetDateTimeDisplayString(dateTime, null))
        .isInstanceOf(NullPointerException.class).hasMessage("zoneId");
  }

  @Test
  @DisplayName("ZoneId.systemDefault() can be passed explicitly")
  public void displayStringsWithSystemDefaultZone() {
    OffsetDateTime dateTime =
        OffsetDateTime.of(LocalDateTime.of(2001, 1, 1, 1, 1, 1), ZoneOffset.UTC);
    assertThat(DateTimeApiUtil.getLocalDateTimeDisplayString(dateTime, ZoneId.systemDefault()))
        .isEqualTo(dateTime.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
    assertThat(DateTimeApiUtil.getOffsetDateTimeDisplayString(dateTime, ZoneId.systemDefault()))
        .isNotEmpty();
  }

  @Test
  @DisplayName("getOffsetDateTime throws RuntimeException when offset part is unparseable")
  public void getOffsetDateTime_invalidOffsetFormat_throws() {
    assertThatThrownBy(() -> DateTimeApiUtil.getOffsetDateTime("2001-01-01 01:01:01 BADOFFSET"))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  @DisplayName("getOffsetDateTime throws RuntimeException when date format is completely invalid")
  public void getOffsetDateTime_invalidDateFormat_throws() {
    assertThatThrownBy(() -> DateTimeApiUtil.getOffsetDateTime("NOT-A-DATE"))
        .isInstanceOf(RuntimeException.class);
  }
}
