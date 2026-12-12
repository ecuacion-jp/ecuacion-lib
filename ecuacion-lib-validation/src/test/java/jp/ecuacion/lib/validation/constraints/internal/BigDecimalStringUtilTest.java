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
package jp.ecuacion.lib.validation.constraints.internal;

import static org.assertj.core.api.Assertions.assertThat;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("BigDecimalStringUtil")
public class BigDecimalStringUtilTest {

  @Test
  @DisplayName("reads a number in the formats new BigDecimal(String) accepts")
  void readable() {
    assertThat(BigDecimalStringUtil.parseOrNull("123")).isEqualByComparingTo("123");
    assertThat(BigDecimalStringUtil.parseOrNull("-0.5")).isEqualByComparingTo("-0.5");
    assertThat(BigDecimalStringUtil.parseOrNull("+1")).isEqualByComparingTo("1");
    assertThat(BigDecimalStringUtil.parseOrNull("1E3")).isEqualByComparingTo("1000");
  }

  @Test
  @DisplayName("returns null for a string which is not a number")
  void unreadable() {
    for (String v : new String[] {"", "abc", "1,000", " 1", "1e", "NaN"}) {
      assertThat(BigDecimalStringUtil.parseOrNull(v)).as("value: %s", v).isNull();
    }
  }

  @Test
  @DisplayName("returns null for a string longer than MAX_LENGTH")
  void length() {
    assertThat(BigDecimalStringUtil.MAX_LENGTH).isEqualTo(1000);
    assertThat(BigDecimalStringUtil.parseOrNull("9".repeat(1000))).isNotNull();
    assertThat(BigDecimalStringUtil.parseOrNull("9".repeat(1001))).isNull();
    // not parsed: returns immediately even for a very long string
    assertThat(BigDecimalStringUtil.parseOrNull("9".repeat(2_000_000))).isNull();
  }

  @Test
  @DisplayName("returns null for a number the absolute value of whose scale exceeds MAX_ABS_SCALE")
  void scale() {
    assertThat(BigDecimalStringUtil.MAX_ABS_SCALE).isEqualTo(1000);
    assertThat(BigDecimalStringUtil.parseOrNull("1E1000")).isEqualTo(new BigDecimal("1E1000"));
    assertThat(BigDecimalStringUtil.parseOrNull("1E-1000")).isEqualTo(new BigDecimal("1E-1000"));
    assertThat(BigDecimalStringUtil.parseOrNull("1E1001")).isNull();
    assertThat(BigDecimalStringUtil.parseOrNull("1E-1001")).isNull();
    assertThat(BigDecimalStringUtil.parseOrNull("1E999999999")).isNull();
    assertThat(BigDecimalStringUtil.parseOrNull("1E-999999999")).isNull();
  }
}
