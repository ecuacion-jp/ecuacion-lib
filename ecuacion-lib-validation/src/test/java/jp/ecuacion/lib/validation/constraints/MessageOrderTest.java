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

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Locale;
import jp.ecuacion.lib.core.annotation.ItemNameKeyClass;
import jp.ecuacion.lib.core.util.ExceptionUtil;
import jp.ecuacion.lib.core.util.PropertiesFileUtil;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests the order of the messages built by {@link ExceptionUtil#getMessageList}:
 *     the order of the declarations of the fields, including class-level validators.
 */
@DisplayName("order of messages of validators")
public class MessageOrderTest {

  private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @BeforeAll
  public static void beforeAll() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-validation-test");
  }

  /** Has a class-level validator linked to the field in the middle. */
  @ItemNameKeyClass("msg")
  @LessThan(propertyPath = "start", baselinePropertyPath = "end")
  @SuppressWarnings("MultipleNullnessAnnotations")
  private record Bean(@NotNull @Nullable String value, int start, int end,
      @NotEmpty @Nullable String value2) {}

  @Test
  @DisplayName("a class-level validator is placed at the field designated by propertyPath")
  void classLevelValidator() {
    assertThat(ExceptionUtil.getMessageList(validator.validate(new Bean(null, 2, 1, "")),
        Locale.ENGLISH, true)).containsExactly(
            "'value' must not be null.",
            "'start' must be less than the value of 'end'.",
            "'value 2' must not be empty.");
  }
}
