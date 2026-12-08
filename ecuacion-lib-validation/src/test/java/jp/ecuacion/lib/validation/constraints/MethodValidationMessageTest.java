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
package jp.ecuacion.lib.validation.constraints;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.executable.ExecutableValidator;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests messages of class validators in a bean of a method parameter validated by {@code @Valid}
 *     in method validation (like Spring's {@code @Validated}).
 *
 * <p>The message parameters (like {@code baselinePropertyPathItemName}) are also resolved
 *     from the bean, as in bean validation.</p>
 */
@DisplayName("Class validators in method validation - message content")
public class MethodValidationMessageTest {

  private static final ExecutableValidator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator().forExecutables();

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-validation-test");
  }

  /** Is a bean with class validators. */
  @LessThan(propertyPath = "checkIn", baselinePropertyPath = "checkOut")
  @NotEmptyWhen(propertyPath = "companyName", conditionPropertyPath = "corporate",
      conditionValueBoolean = true)
  public record MvBooking(@Nullable LocalDate checkIn, @Nullable LocalDate checkOut,
      boolean corporate, @Nullable String companyName) {
  }

  /** Is a service whose method is validated. */
  public static class MvBookingService {

    public void register(@Valid MvBooking booking) {}
  }

  @Test
  @DisplayName("messages with item names and message parameters resolved from the bean")
  public void messages() throws NoSuchMethodException {
    var booking = new MvBooking(LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 8), true, "");
    var cvs = VALIDATOR.validateParameters(new MvBookingService(),
        MvBookingService.class.getMethod("register", MvBooking.class), new Object[] {booking});

    List<@NonNull String> messages =
        ExceptionUtil.getMessageList(cvs, Locale.ENGLISH, true).stream().sorted().toList();
    assertThat(messages).containsExactly(
        "'check-in date' must be less than the value of 'check-out date'.",
        "'company name' needs to be not empty when 'corporate booking' is selected.");
  }
}
