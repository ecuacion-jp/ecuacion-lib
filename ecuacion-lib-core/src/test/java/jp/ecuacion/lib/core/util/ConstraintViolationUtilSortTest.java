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
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import jp.ecuacion.lib.core.violation.Violations;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests {@link ConstraintViolationUtil#sortByDeclarationOrder(java.util.Collection)}. */
@DisplayName("ConstraintViolationUtil#sortByDeclarationOrder")
class ConstraintViolationUtilSortTest {

  private static @Nullable ValidatorFactory factory;

  @BeforeAll
  static void beforeAll() {
    factory = Validation.buildDefaultValidatorFactory();
  }

  @AfterAll
  static void afterAll() {
    Objects.requireNonNull(factory).close();
  }

  private static Validator validator() {
    return Objects.requireNonNull(factory).getValidator();
  }

  private static List<String> paths(List<? extends ConstraintViolation<?>> violations) {
    return violations.stream().map(cv -> cv.getPropertyPath().toString()).toList();
  }

  /** Is the superclass of {@link Form}, whose fields come first. */
  @SuppressWarnings({"unused", "MultipleNullnessAnnotations"})
  static class BaseForm {
    @NotNull
    private @Nullable String code;
  }

  /** Is a form with a superclass, a child bean, a list and a map of child beans. */
  @SuppressWarnings({"unused", "MultipleNullnessAnnotations"})
  static class Form extends BaseForm {
    @NotNull
    private @Nullable String name;

    @Valid
    private final Address address = new Address();

    @Valid
    private final List<Room> rooms = List.of(new Room(), new Room());

    @Valid
    private final Map<String, Room> roomMap = Map.of("b", new Room(), "a", new Room());

    @NotNull
    private @Nullable String note;

    /** Is a property without a field, which comes after the fields. */
    @NotNull
    public @Nullable String getComputed() {
      return null;
    }
  }

  /** Is a child bean. Its fields are declared in the reverse order of the alphabet. */
  @SuppressWarnings({"unused", "MultipleNullnessAnnotations"})
  static class Address {
    @NotNull
    private @Nullable String zipCode;

    @NotNull
    private @Nullable String city;
  }

  /** Is an element of the list and the map. */
  @SuppressWarnings({"unused", "MultipleNullnessAnnotations"})
  static class Room {
    @NotNull
    private @Nullable String type;

    @NotNull
    private @Nullable Integer adults;
  }

  /** Has two fields, each of which violates two constraints. */
  @SuppressWarnings("unused")
  static class TwoFields {
    @Positive
    @Max(-1)
    private final int b = 0;

    @Positive
    @Max(-1)
    private final int a = 0;
  }

  @Nested
  @DisplayName("order of the declarations")
  class Declarations {

    @Test
    @DisplayName("superclass, child beans, lists, maps and properties without fields")
    void order() {
      assertThat(paths(ConstraintViolationUtil.sortByDeclarationOrder(
          validator().validate(new Form())))).containsExactly("code", "name",
              "address.zipCode", "address.city", "rooms[0].type", "rooms[0].adults",
              "rooms[1].type", "rooms[1].adults", "roomMap[a].type", "roomMap[a].adults",
              "roomMap[b].type", "roomMap[b].adults", "note", "computed");
    }

    @Test
    @DisplayName("violations of the same position: by the fields, then by the message templates")
    void samePosition() {
      List<ConstraintViolation<@NonNull TwoFields>> violations =
          new ArrayList<>(validator().validate(new TwoFields()));
      for (int seed = 0; seed < 10; seed++) {
        Collections.shuffle(violations, new Random(seed));
        assertThat(ConstraintViolationUtil.sortByDeclarationOrder(violations).stream()
            .map(cv -> cv.getPropertyPath() + " " + cv.getMessageTemplate()).toList())
            .containsExactly("b {jakarta.validation.constraints.Max.message}",
                "b {jakarta.validation.constraints.Positive.message}",
                "a {jakarta.validation.constraints.Max.message}",
                "a {jakarta.validation.constraints.Positive.message}");
      }
    }

    @Test
    @DisplayName("violations of different root beans: grouped by the root bean, not mixed")
    void rootBeans() {
      List<ConstraintViolation<?>> violations = new ArrayList<>();
      TwoFields first = new TwoFields();
      Form second = new Form();
      violations.addAll(validator().validate(first));
      violations.addAll(validator().validate(second));

      List<ConstraintViolation<?>> sorted =
          ConstraintViolationUtil.sortByDeclarationOrder(violations);
      assertThat(sorted.subList(0, 4))
          .allSatisfy(cv -> assertThat(cv.getRootBean()).isSameAs(first));
      assertThat(sorted.subList(4, sorted.size()))
          .allSatisfy(cv -> assertThat(cv.getRootBean()).isSameAs(second));
    }

    @Test
    @DisplayName("an empty collection: an empty list")
    void empty() {
      assertThat(ConstraintViolationUtil.sortByDeclarationOrder(
          Set.<@NonNull ConstraintViolation<Form>>of())).isEmpty();
    }
  }

  @Nested
  @DisplayName("ExceptionUtil and Violations")
  class MessageLists {

    @Test
    @DisplayName("ExceptionUtil#getMessageList(Set): in the order of the declarations")
    void set() {
      assertThat(ExceptionUtil.getMessageList(validator().validate(new TwoFields()),
          Locale.ENGLISH)).containsExactly("must be less than or equal to -1",
              "must be greater than 0", "must be less than or equal to -1",
              "must be greater than 0");
    }

    @Test
    @DisplayName("Violations#validate: the violations of the Set in the order of the declarations")
    void violationsValidate() {
      Violations violations = new Violations().validate(new Form());
      assertThat(paths(violations.getConstraintViolations())).startsWith("code", "name",
          "address.zipCode", "address.city");
    }

    @Test
    @DisplayName("Violations#add one by one: the order of adding is kept")
    void violationsAddOrder() {
      List<ConstraintViolation<?>> sorted = new ArrayList<>(
          ConstraintViolationUtil.sortByDeclarationOrder(validator().validate(new Form())));
      Collections.reverse(sorted);
      Violations violations = new Violations();
      sorted.forEach(violations::add);

      List<String> expected = paths(sorted);
      assertThat(paths(violations.getConstraintViolations())).containsExactlyElementsOf(expected);
      assertThat(ExceptionUtil.getMessageList(violations, Locale.ENGLISH, true))
          .hasSize(expected.size()).first().asString().contains("computed");
    }
  }
}
