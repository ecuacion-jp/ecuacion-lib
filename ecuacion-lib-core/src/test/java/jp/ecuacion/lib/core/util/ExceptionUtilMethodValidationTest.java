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

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.executable.ExecutableValidator;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ClassAlwaysFalse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link ExceptionUtil#getMessageList} with violations of method validation
 *     ({@link ExecutableValidator}), converted by {@link ConstraintViolationUtil#toBeanViolation}.
 */
@DisplayName("ExceptionUtil - getMessageList with violations of method validation")
@SuppressWarnings({"UnusedVariable", "MultipleNullnessAnnotations"})
public class ExceptionUtilMethodValidationTest {

  private static final ExecutableValidator VALIDATOR =
      Validation.buildDefaultValidatorFactory().getValidator().forExecutables();

  @BeforeAll
  public static void before() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-core-test");
  }

  /** Is a bean with a field validator. */
  public static class MvForm {
    @NotNull
    private @Nullable String name;
  }

  /** Is a bean with a class validator of ecuacion-lib. */
  @ClassAlwaysFalse(propertyPath = {"field1", "field2"})
  public static class MvClassForm {
    @SuppressWarnings("unused")
    private @Nullable String field1;
    @SuppressWarnings("unused")
    private @Nullable String field2;
  }

  /** Is a service whose methods are validated. */
  public static class MvService {

    public void register(@Valid MvForm form, @NotNull String note) {}

    public void registerClassForm(@Valid MvClassForm form) {}

    public void registerAll(List<@Valid MvForm> forms, Map<String, @Valid MvForm> map,
        List<@NotNull String> names) {}

    public @NotNull @Valid MvForm find() {
      return new MvForm();
    }
  }

  private static Method method(String name, Class<?>... parameterTypes) {
    try {
      return MvService.class.getMethod(name, parameterTypes);
    } catch (NoSuchMethodException ex) {
      throw new RuntimeException(ex);
    }
  }

  private static <T> List<@NonNull String> messages(Set<ConstraintViolation<T>> cvs) {
    return ExceptionUtil.getMessageList(cvs, Locale.ENGLISH, true).stream().sorted().toList();
  }

  @Nested
  @DisplayName("parameters")
  class Parameters {

    @Test
    @DisplayName("field validator in a bean validated by @Valid: the item of the bean")
    void fieldValidatorInBean() {
      var cvs = VALIDATOR.validateParameters(new MvService(),
          method("register", MvForm.class, String.class), new Object[] {new MvForm(), "x"});

      assertThat(messages(cvs)).containsExactly("'form name' must not be null.");
    }

    @Test
    @DisplayName("class validator in a bean validated by @Valid: the items of propertyPath")
    void classValidatorInBean() {
      var cvs = VALIDATOR.validateParameters(new MvService(),
          method("registerClassForm", MvClassForm.class), new Object[] {new MvClassForm()});

      assertThat(messages(cvs))
          .containsExactly("'class field 1', 'class field 2' are always false.");
    }

    @Test
    @DisplayName("constraint at the parameter itself: the item of the parameter "
        + "(itemNameKey is like 'mvService.arg1' without -parameters)")
    void parameterItself() {
      var cvs = VALIDATOR.validateParameters(new MvService(),
          method("register", MvForm.class, String.class), new Object[] {new MvForm(), null});

      assertThat(messages(cvs)).containsExactly("'form name' must not be null.",
          "'note' must not be null.");
    }

    @Test
    @DisplayName("bean in List and Map validated by @Valid: the item of the element")
    void beanInContainer() {
      var cvs = VALIDATOR.validateParameters(new MvService(),
          method("registerAll", List.class, Map.class, List.class),
          new Object[] {List.of(new MvForm()), Map.of("k", new MvForm()), List.of("x")});

      assertThat(messages(cvs)).containsExactly("'form name' must not be null.",
          "'form name' must not be null.");
    }

    @Test
    @DisplayName("element of a container of values: not linked to any item")
    void valueInContainer() {
      List<@Nullable String> names = new java.util.ArrayList<>();
      names.add(null);
      var cvs = VALIDATOR.validateParameters(new MvService(),
          method("registerAll", List.class, Map.class, List.class),
          new Object[] {List.of(), Map.of(), names});

      assertThat(messages(cvs)).containsExactly("must not be null");
    }
  }

  @Nested
  @DisplayName("return value")
  class ReturnValue {

    @Test
    @DisplayName("bean validated by @Valid: the item of the bean")
    void beanValidatedByValid() {
      var cvs = VALIDATOR.validateReturnValue(new MvService(), method("find"), new MvForm());

      assertThat(messages(cvs)).containsExactly("'form name' must not be null.");
    }

    @Test
    @DisplayName("constraint at the return value itself: not linked to any item")
    void returnValueItself() {
      var cvs = VALIDATOR.validateReturnValue(new MvService(), method("find"), null);

      assertThat(messages(cvs)).containsExactly("must not be null");
    }
  }

  @Test
  @DisplayName("ConstraintViolationException (like the one thrown by Spring's @Validated)")
  void constraintViolationException() {
    var cvs = VALIDATOR.validateParameters(new MvService(),
        method("register", MvForm.class, String.class), new Object[] {new MvForm(), "x"});

    assertThat(ExceptionUtil.getMessageList(new ConstraintViolationException(cvs),
        Locale.ENGLISH, true)).containsExactly("'form name' must not be null.");
  }

  @Test
  @DisplayName("violation of bean validation: returned as it is")
  void beanValidation() {
    var cv = Validation.buildDefaultValidatorFactory().getValidator().validate(new MvForm())
        .iterator().next();

    assertThat(ConstraintViolationUtil.toBeanViolation(cv)).isSameAs(cv);
  }
}
