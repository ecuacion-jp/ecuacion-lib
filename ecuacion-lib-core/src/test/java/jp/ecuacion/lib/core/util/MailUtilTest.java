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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import jp.ecuacion.lib.core.util.internal.PropertiesFileUtilBundleReader;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests for {@link MailUtil}. */
@DisplayName("MailUtil")
public class MailUtilTest {

  record CapturedMail(@Nullable List<String> to, @Nullable List<String> cc,
      boolean isHtml, String title, @Nullable String content) {}

  private final List<CapturedMail> captured = new ArrayList<>();

  @BeforeAll
  static void init() {
    PropertiesFileUtilBundleReader.addToDynamicPostfixList("lib-core-test");
  }

  @SuppressWarnings("null")
  @BeforeEach
  void setUp() {
    captured.clear();
    MailUtil.mailSender = (to, cc, html, title, content) ->
        captured.add(new CapturedMail(to, cc, html, title, content));
  }

  @AfterEach
  void tearDown() {
    MailUtil.mailSender = null;
  }

  @Test
  @DisplayName("sendTextMail: captured with correct title and plain-text flag")
  void sendTextMail() throws Exception {
    MailUtil.sendTextMail(List.of("to@test.com"), null, "Text Subject", "Text body");

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).isEqualTo("Text Subject");
    assertThat(captured.get(0).isHtml()).isFalse();
  }

  @Test
  @DisplayName("sendHtmlMail: captured with HTML flag set")
  void sendHtmlMail() throws Exception {
    MailUtil.sendHtmlMail(List.of("to@test.com"), null, "HTML Subject", "<h1>Hello</h1>");

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).isEqualTo("HTML Subject");
    assertThat(captured.get(0).isHtml()).isTrue();
  }

  @Test
  @DisplayName("sendTextMail with CC: TO and CC are both captured")
  void sendTextMail_withCc() throws Exception {
    MailUtil.sendTextMail(List.of("to@test.com"), List.of("cc@test.com"), "CC Subject", "body");

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).to()).containsExactly("to@test.com");
    assertThat(captured.get(0).cc()).containsExactly("cc@test.com");
  }

  @Test
  @DisplayName("sendErrorMail(Throwable): captured with error title from properties")
  void sendErrorMail_throwable() throws Exception {
    MailUtil.sendErrorMail(new RuntimeException("test error"));

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).contains("system error");
  }

  @Test
  @DisplayName("sendErrorMail(Throwable, String): additional message variant also captured")
  void sendErrorMail_withAdditionalMessage() throws Exception {
    MailUtil.sendErrorMail(new RuntimeException("test error"), "additional info");

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).contains("system error");
  }

  @Test
  @DisplayName("sendWarnMail: captured with warn title")
  void sendWarnMail() throws Exception {
    MailUtil.sendWarnMail("Warn content", List.of("warn@test.com"));

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).contains("Warn Message");
  }

  private static MailUtil.MailUtilConfig config() {
    return new MailUtil.MailUtilConfig("smtp.test.com", 587, false, true, true,
        "sender@test.com", "pass", null, false, "[cfg] ", "err1@test.com,err2@test.com");
  }

  @Test
  @DisplayName("MailUtilConfig.toString: password is masked and other components are output")
  void mailUtilConfig_toString() {
    MailUtil.MailUtilConfig cfg = new MailUtil.MailUtilConfig("smtp.test.com", 587, false, true,
        true, "sender@test.com", "secret-pass", "bounce@test.com", false, "[cfg] ",
        "err@test.com");

    assertThat(cfg.toString()).doesNotContain("secret-pass")
        .isEqualTo("MailUtilConfig[smtpServer=smtp.test.com, port=587, sslEnabled=false, "
            + "needsAuthentication=true, starttlsRequired=true, sender=sender@test.com, "
            + "password=****, bounceAddress=bounce@test.com, debug=false, titlePrefix=[cfg] , "
            + "addressCsvOnSystemError=err@test.com]");
  }

  @Test
  @DisplayName("MailUtilConfig.toString: empty password is also masked")
  void mailUtilConfig_toString_emptyPassword() {
    MailUtil.MailUtilConfig cfg = new MailUtil.MailUtilConfig("smtp.test.com", 587, false, false,
        true, "sender@test.com", "", null, false, "", "");

    assertThat(cfg.toString()).contains("password=****").contains("bounceAddress=null");
  }

  @Test
  @DisplayName("MailUtilConfig.equals/hashCode: password is still compared")
  void mailUtilConfig_equalsUsesPassword() {
    assertThat(configWithPassword("pass1")).isEqualTo(configWithPassword("pass1"))
        .isNotEqualTo(configWithPassword("pass2"));
    assertThat(configWithPassword("pass1").hashCode())
        .isEqualTo(configWithPassword("pass1").hashCode());
    // toString does not distinguish them since the password is masked
    assertThat(configWithPassword("pass1").toString())
        .isEqualTo(configWithPassword("pass2").toString());
  }

  private static MailUtil.MailUtilConfig configWithPassword(String password) {
    return new MailUtil.MailUtilConfig("smtp.test.com", 587, false, true, true,
        "sender@test.com", password, null, false, "", "");
  }

  @Test
  @DisplayName("sendTextMail with config: captured with plain-text flag")
  void sendTextMail_config() throws Exception {
    MailUtil.sendTextMail(List.of("to@test.com"), null, "Text Subject", "Text body", config());

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).isEqualTo("Text Subject");
    assertThat(captured.get(0).isHtml()).isFalse();
  }

  @Test
  @DisplayName("sendHtmlMail with config: captured with HTML flag set")
  void sendHtmlMail_config() throws Exception {
    MailUtil.sendHtmlMail(List.of("to@test.com"), null, "HTML Subject", "<h1>Hi</h1>", config());

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).isHtml()).isTrue();
  }

  @Test
  @DisplayName("sendWarnMail with config: title prefix is taken from config")
  void sendWarnMail_config() {
    MailUtil.sendWarnMail("Warn content", List.of("warn@test.com"), config());

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).title()).isEqualTo("[cfg] Warn Message");
  }

  @Test
  @DisplayName("sendErrorMail with message and config: sent to addresses in config")
  void sendErrorMail_withAdditionalMessage_config() {
    MailUtil.sendErrorMail(new RuntimeException("test error"), "additional info", config());

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).to()).containsExactly("err1@test.com", "err2@test.com");
    assertThat(captured.get(0).title()).isEqualTo("[cfg] A system error has occurred.");
    assertThat(captured.get(0).content()).contains("additional info");
  }

  @Test
  @DisplayName("sendErrorMail with config: sent to addresses in config")
  void sendErrorMail_config() {
    MailUtil.sendErrorMail(new RuntimeException("test error"), config());

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).to()).containsExactly("err1@test.com", "err2@test.com");
    assertThat(captured.get(0).title()).isEqualTo("[cfg] A system error has occurred.");
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("sendErrorMail with config: exception on sending is not thrown")
  void sendErrorMail_config_sendingFails() {
    MailUtil.mailSender = (to, cc, html, title, content) -> {
      throw new IllegalStateException("sending failed");
    };

    assertThatCode(() -> MailUtil.sendErrorMail(new RuntimeException("test error"), config()))
        .doesNotThrowAnyException();
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("sendWarnMail: exception on sending is not thrown")
  void sendWarnMail_sendingFails() {
    MailUtil.mailSender = (to, cc, html, title, content) -> {
      throw new IllegalStateException("sending failed");
    };

    assertThatCode(() -> MailUtil.sendWarnMail("Warn content", List.of("warn@test.com")))
        .doesNotThrowAnyException();
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("sendTextMail: exception on sending is thrown")
  void sendTextMail_sendingFails() {
    MailUtil.mailSender = (to, cc, html, title, content) -> {
      throw new IllegalStateException("sending failed");
    };

    assertThatThrownBy(() -> MailUtil.sendTextMail(List.of("to@test.com"), null, "t", "b"))
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  @DisplayName("sendTextMail: CC only is accepted")
  void sendTextMail_ccOnly() throws Exception {
    MailUtil.sendTextMail(null, List.of("cc@test.com"), "CC Subject", "body");

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).cc()).containsExactly("cc@test.com");
  }

  @Test
  @DisplayName("null content is sent as an empty string")
  void nullContent() throws Exception {
    MailUtil.sendTextMail(List.of("to@test.com"), null, "title", null);
    MailUtil.sendWarnMail(null, List.of("warn@test.com"));

    assertThat(captured).hasSize(2);
    assertThat(captured.get(0).content()).isEqualTo("");
    assertThat(captured.get(1).content()).isEqualTo("");
  }

  @Test
  @DisplayName("sendErrorMail: null throwable is accepted")
  void sendErrorMail_nullThrowable() {
    MailUtil.sendErrorMail(null);
    MailUtil.sendErrorMail(null, config());

    assertThat(captured).hasSize(2);
  }

  private static MailUtil.MailUtilConfig config(String addressCsvOnSystemError) {
    return new MailUtil.MailUtilConfig("smtp.test.com", 587, false, true, true,
        "sender@test.com", "pass", null, false, "[cfg] ", addressCsvOnSystemError);
  }

  @Test
  @DisplayName("sendErrorMail: addresses are trimmed and empty ones are ignored")
  void sendErrorMail_addressCsv() {
    MailUtil.sendErrorMail(new RuntimeException("e"), config(" a@test.com,, b@test.com ,"));

    assertThat(captured).hasSize(1);
    assertThat(captured.get(0).to()).containsExactly("a@test.com", "b@test.com");
  }

  @Test
  @DisplayName("sendErrorMail: nothing is sent when no address is set")
  void sendErrorMail_noAddress() {
    MailUtil.sendErrorMail(new RuntimeException("e"), config(""));
    MailUtil.sendErrorMail(new RuntimeException("e"), config(" , "));

    assertThat(captured).isEmpty();
  }

  @Test
  @DisplayName("createMessage: TO and CC are set to the message")
  void createMessage() throws Exception {
    MimeMessage msg = MailUtil.createMessage(Session.getInstance(new Properties()),
        "sender@test.com", List.of("to@test.com"), List.of("cc1@test.com", "cc2@test.com"),
        false, "title", "body");

    assertThat(addresses(msg.getRecipients(Message.RecipientType.TO)))
        .containsExactly("to@test.com");
    assertThat(addresses(msg.getRecipients(Message.RecipientType.CC)))
        .containsExactly("cc1@test.com", "cc2@test.com");
    assertThat(addresses(msg.getAllRecipients()))
        .containsExactly("to@test.com", "cc1@test.com", "cc2@test.com");
  }

  @Test
  @DisplayName("createMessage: CC only is accepted")
  void createMessage_ccOnly() throws Exception {
    MimeMessage msg = MailUtil.createMessage(Session.getInstance(new Properties()),
        "sender@test.com", null, List.of("cc@test.com"), false, "title", "body");

    assertThat(msg.getRecipients(Message.RecipientType.TO)).isNull();
    assertThat(addresses(msg.getAllRecipients())).containsExactly("cc@test.com");
  }

  private static List<String> addresses(Address[] addresses) {
    return Arrays.stream(addresses).map(a -> ((InternetAddress) a).getAddress()).toList();
  }

  @SuppressWarnings("null")
  @Test
  @DisplayName("sendWarnMail with config: exception on sending is not thrown")
  void sendWarnMail_config_sendingFails() {
    MailUtil.mailSender = (to, cc, html, title, content) -> {
      throw new IllegalStateException("sending failed");
    };

    assertThatCode(() -> MailUtil.sendWarnMail("Warn content", List.of("warn@test.com"), config()))
        .doesNotThrowAnyException();
  }

  @Test
  @DisplayName("sendTextMail: throws RuntimeException when both TO and CC are null")
  void sendTextMail_bothNull_throws() {
    assertThatThrownBy(() -> MailUtil.sendTextMail(null, null, "title", "body"))
        .isInstanceOf(RuntimeException.class);
  }
}
