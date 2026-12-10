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

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Payload;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import jp.ecuacion.lib.core.annotation.ItemNameKeyClass;
import jp.ecuacion.lib.core.exception.ConstraintViolationExceptionWithParameters;
import jp.ecuacion.lib.core.exception.ViolationException;
import jp.ecuacion.lib.core.item.Item;
import jp.ecuacion.lib.core.item.ItemContainer;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ClassAlwaysFalse;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ClassValidator;
import jp.ecuacion.lib.core.jakartavalidation.constraints.MethodAlwaysFalse;
import jp.ecuacion.lib.core.violation.BusinessViolation;
import jp.ecuacion.lib.core.violation.Violations;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests for {@link ExceptionUtil#getMessageList}. */
@DisplayName("ExceptionUtil - getMessageList")
@SuppressWarnings({"SameNameButDifferent", "UnusedVariable", "ArrayRecordComponent",
    "MultipleNullnessAnnotations", "JavaTimeDefaultTimeZone", "MissingOverride",
    "UnnecessaryParentheses"})
public class ExceptionUtilTest {

  private static Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

  @BeforeAll
  public static void before() {
    PropertiesFileUtil.addResourceBundlePostfix("lib-core-test");
  }

  // shared helper used by BasicCollectionTypes and CustomObjectsInCollections
  private static String validateCollection(Object object, boolean showsItemName,
      boolean showsItemNamePath) {
    Violations violations = new Violations().validate(object).withMessageParameters(
        p -> p.showsItemName(showsItemName).showsItemNamePath(showsItemNamePath));
    return ExceptionUtil.getMessageList(violations, Locale.ENGLISH, true).get(0);
  }

  // -------------------------------------------------------------------------
  // Property path label and parentheses
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("property path label and parentheses")
  class PropertyPathLabel {

    @Test
    @DisplayName("label is shown with locale-specific parentheses around item name")
    void propertyPathLabelNameDisplayWithVariousParentheses() {
      // field validator
      // Italian (parenthesis not blank)
      String message = ExceptionUtil
          .getMessageList(validator.validate(new FieldValidator(null)), Locale.ITALIAN).get(0);
      assertThat(message).isEqualTo("'nome' è obbligatorio");
      // German (parenthesis blank)
      message = ExceptionUtil
          .getMessageList(validator.validate(new FieldValidator(null)), Locale.GERMAN).get(0);
      assertThat(message).isEqualTo("Name ist erforderlich");

      // class validator with 1 field
      // Italian (parenthesis not blank)
      message = ExceptionUtil
          .getMessageList(validator.validate(new ClassValidator1(null)), Locale.ITALIAN).get(0);
      assertThat(message).isEqualTo("'classValidator1.str1' è messaggio di esempio");
      // German (parenthesis blank)
      message = ExceptionUtil
          .getMessageList(validator.validate(new ClassValidator1(null)), Locale.GERMAN).get(0);
      assertThat(message).isEqualTo("ClassValidator1.str1 ist Beispielnachricht");

      // class validator with multiple fields
      // Italian (parenthesis not blank)
      message = ExceptionUtil
          .getMessageList(validator.validate(new ClassValidator2(null, null)), Locale.ITALIAN)
          .get(0);
      assertThat(message).isEqualTo(
          "'classValidator2.str1' | 'classValidator2.str2' è messaggio di esempio");
      // German (parenthesis blank)
      message = ExceptionUtil
          .getMessageList(validator.validate(new ClassValidator2(null, null)), Locale.GERMAN)
          .get(0);
      assertThat(message).isEqualTo(
          "ClassValidator2.str1, classValidator2.str2 ist Beispielnachricht");
    }

    public static record FieldValidator(@NotNull @Nullable String str1) {}

    @ClassAlwaysFalse(propertyPath = "str1")
    public static record ClassValidator1(@Nullable String str1) {}

    @ClassAlwaysFalse(propertyPath = {"str1", "str2"})
    public static record ClassValidator2(@Nullable String str1, @Nullable String str2) {}
  }

  // -------------------------------------------------------------------------
  // Various places
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("various violation places")
  class VariousPlaces {

    private String getMsg(Object obj) {
      return ExceptionUtil.getMessageList(validator.validate(obj), Locale.ENGLISH, true).get(0);
    }

    @Test
    @DisplayName("message includes item path from root, child node, and child-in-list")
    void variousPlaces() {
      // normal
      String message = getMsg(new Normal(null));
      assertThat(message).isEqualTo("'normal.name' must not be null.");
      // inside child node: no ItemContainer/item_names entry exists, so the class part falls
      // back to the path segment itself ("myChild"), shown unresolved.
      message = getMsg(new InsideChildNode(new Child(null)));
      assertThat(message).isEqualTo("'myChild.name' must not be null.");
      // inside child node in list: likewise, the path segment ("myChildList") is used.
      message = getMsg(new InsideChildNodeInList(List.of(new Child(null))));
      assertThat(message).isEqualTo("'myChildList.name' must not be null.");
    }

    public static record Normal(@NotNull @Nullable String name) {}

    public static record InsideChildNode(@Valid Child myChild) {}

    public static record InsideChildNodeInList(@Valid List<Child> myChildList) {}

    public static record Child(@NotNull @Nullable String name) {}
  }

  // -------------------------------------------------------------------------
  // Non-collection values
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("item name and item name path - non-collection values")
  class NonCollectionValues {

    private String getMsg(Object obj, boolean showsItemName, boolean showsItemNamePath) {
      return ExceptionUtil.getMessageList(
          (new Violations().validate(obj)
              .withMessageParameters(p -> p.showsItemNamePath(showsItemNamePath))),
          Locale.ENGLISH, showsItemName).get(0);
    }

    @Test
    @DisplayName("field validator: item name and item name path displayed correctly")
    void itemNameAndItemNamePath() {
      String msg = null;
      final String MSG = "must not be null.";

      // normal (no itemName / itemNamePath)
      assertThat(getMsg(new SingleLayer(), false, false)).isEqualTo("must not be null");

      // Single layer

      // itemName
      assertThat(getMsg(new SingleLayer(), true, false)).isEqualTo("'test field' " + MSG);
      // itemNamePathWithoutItemName (no itemName added since {0} is needed to show itemNamePath)
      assertThat(getMsg(new SingleLayer(), false, true)).isEqualTo("must not be null");
      // itemNamePath
      assertThat(getMsg(new SingleLayer(), true, true)).isEqualTo("'test field' " + MSG);
      // itemNamePath + itemNameKeyClass
      assertThat(getMsg(new SingleLayerInkc(), true, true))
          .isEqualTo("'@ItemNameKeyClass considered field' " + MSG);
      // itemNamePath + ItemContainer(root)
      assertThat(getMsg(new SingleLayerConRoot(), true, true))
          .isEqualTo("'ItemContainer considered field' " + MSG);
      // itemNamePath + ItemContainer(child)
      assertThat(getMsg(new SingleLayerConChild(), true, true))
          .isEqualTo("'ItemContainer considered field' in 'child field' " + MSG);

      // Multiple layer

      // itemName
      assertThat(getMsg(new MultipleLayer(), true, false))
          .isEqualTo("'sample field in grandChild' " + MSG);
      // itemNamePathWithoutItemName
      assertThat(getMsg(new MultipleLayer(), false, true)).isEqualTo("must not be null");
      // itemNamePath
      assertThat(getMsg(new MultipleLayer(), true, true)).isEqualTo(
          "'sample field in grandChild' in 'grand child field' in 'child field' " + MSG);
      // itemNamePath + itemNameKeyClass: the leaf ("child.grandChild.field") and the
      // "child.grandChild" ancestor node are both nested paths, so their class parts now come
      // from the path segment itself ("grandChild" and "child" respectively), bypassing
      // GrandChild's own @ItemNameKeyClass. Only the single-segment "child" ancestor node is
      // non-nested and still honors @ItemNameKeyClass.
      msg = "'sample field in grandChild' in 'grand child field' in '@ItemNameKeyClass"
          + " considered child field' " + MSG;
      assertThat(getMsg(new MultipleLayerInkc(), true, true)).isEqualTo(msg);
      // itemNamePath + ItemContainer(root)
      msg = "'ItemContainer considered field' in 'ItemContainer considered grand child"
          + " field' in 'ItemContainer considered child field' " + MSG;
      assertThat(getMsg(new MultipleLayerConRoot(), true, true)).isEqualTo(msg);
      // itemNamePath + ItemContainer(child)
      msg = "'ItemContainer considered field' in 'ItemContainer"
          + " considered grand child field' in 'child field' " + MSG;
      assertThat(getMsg(new MultipleLayerConChild(), true, true)).isEqualTo(msg);
    }

    @Test
    @DisplayName("class validator: item name and item name path displayed correctly")
    void itemNameAndItemNamePathWithClassValidator() {
      String msg = null;
      final String MSG = " are always false.";

      assertThat(getMsg(new ClassSingleLayer(), true, true))
          .isEqualTo("'field 1', 'field 2' are always false.");
      assertThat(getMsg(new ClassSingleLayerInkc(), true, true)).isEqualTo(
          "'ItemNameKeyClass considered field 1', "
              + "'ItemNameKeyClass considered field 2' are always false.");
      assertThat(getMsg(new ClassSingleLayerConRoot(), true, true))
          .isEqualTo("'ItemContainer considered field 1', 'field 2' are always false.");
      msg = "'ItemContainer considered field 1' in 'child', 'child field 2' in 'child'" + MSG;
      assertThat(getMsg(new ClassSingleLayerConChild(), true, true)).isEqualTo(msg);

      msg = "'field 1' in 'the child' in 'grand child field' in 'child field',"
          + " 'field 2' in 'the child' in 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new ClassMultipleLayer(), true, true)).isEqualTo(msg);
      // Leaf path ("child.grandChild.theChild.field1/2") is nested, so its class part now comes
      // from the path segment ("theChild"), bypassing TheChild's own @ItemNameKeyClass -- same
      // resolution (and same text) as the non-annotated ClassMultipleLayer case above.
      msg = "'field 1' in 'the child' in 'grand child field' in"
          + " 'child field'," + " 'field 2' in 'the child' in"
          + " 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new ClassMultipleLayerInkc(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered the child field 1'"
          + " in 'the child' in 'grand child field' in 'child"
          + " field', 'field 2' in 'the child' in 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new ClassMultipleLayerConRoot(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered the child field 1'"
          + " in 'the child' in 'grand child field' in 'child"
          + " field', 'field 2' in 'the child' in 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new ClassMultipleLayerConChild(), true, true)).isEqualTo(msg);
    }

    @Test
    @DisplayName("method validator: item name and item name path displayed correctly")
    void itemNameAndItemNamePathWithMethodValidator() {
      String msg = null;
      final String MSG = " are always false.";
      assertThat(getMsg(new MethodSingleLayer(), true, true))
          .isEqualTo("'field 1', 'field 2' are always false.");
      msg = "'ItemNameKeyClass considered field 1', 'ItemNameKeyClass considered field 2'" + MSG;
      assertThat(getMsg(new MethodSingleLayerInkc(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered field 1', 'field 2'" + MSG;
      assertThat(getMsg(new MethodSingleLayerConRoot(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered field 1' in 'child', 'child field 2' in 'child'" + MSG;
      assertThat(getMsg(new MethodSingleLayerConChild(), true, true)).isEqualTo(msg);

      msg = "'field 1' in 'the child' in 'grand child field' in 'child field',"
          + " 'field 2' in 'the child' in 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new MethodMultipleLayer(), true, true)).isEqualTo(msg);
      // Leaf path ("child.grandChild.theChild.field1/2") is nested, so its class part now comes
      // from the path segment ("theChild"), bypassing TheChild's own @ItemNameKeyClass -- same
      // resolution (and same text) as the non-annotated MethodMultipleLayer case above.
      msg =
          "'field 1' in 'the child' in 'grand child field' in"
              + " 'child field', 'field 2' in 'the child'"
              + " in 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new MethodMultipleLayerInkc(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered the child field 1' in 'the child' in"
          + " 'grand child field' in 'child field', 'field 2' in 'the child' in"
          + " 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new MethodMultipleLayerConRoot(), true, true)).isEqualTo(msg);
      msg = "'ItemContainer considered the child field 1' in 'the child' in"
          + " 'grand child field' in 'child field', 'field 2' in 'the child' in"
          + " 'grand child field' in 'child field'" + MSG;
      assertThat(getMsg(new MethodMultipleLayerConChild(), true, true)).isEqualTo(msg);
    }

    public static class SingleLayer {
      @NotNull
      private @Nullable String field;
    }

    @ItemNameKeyClass("inkc")
    public static class SingleLayerInkc extends SingleLayer {}

    public static class SingleLayerConRoot extends SingleLayer implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("field").itemNameKey("icField")};
      }
    }

    public static class SingleLayerConChild {
      @Valid
      private Child child = new Child();

      public static class Child implements ItemContainer {
        @NotNull
        private @Nullable String field;

        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("field").itemNameKey("icField")};
        }
      }
    }

    public static class MultipleLayer {
      @Valid
      private Child child = new Child();

      public static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        public static class GrandChild {
          @NotNull
          private @Nullable String field;
        }
      }
    }

    @ItemNameKeyClass("inkRoot")
    public static class MultipleLayerInkc {
      @Valid
      private Child child = new Child();

      @ItemNameKeyClass("inkcChild")
      public static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        @ItemNameKeyClass("inkcGrandChild")
        public static class GrandChild {
          @NotNull
          private @Nullable String field;
        }
      }
    }

    public static class MultipleLayerConRoot extends MultipleLayer implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("child").itemNameKey("icChild"),
            new Item("child.grandChild").itemNameKey("icGrandChild"),
            new Item("child.grandChild.field").itemNameKey("icField")};
      }
    }

    public static class MultipleLayerConChild {
      @Valid
      private Child child = new Child();

      public static class Child implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("grandChild").itemNameKey("icGrandChild"),
              new Item("grandChild.field").itemNameKey("icField")};
        }

        @Valid
        private GrandChild grandChild = new GrandChild();

        public static class GrandChild {
          @NotNull
          private @Nullable String field;
        }
      }
    }

    @ClassAlwaysFalse(propertyPath = {"field1", "field2"})
    public static class ClassSingleLayer {
      @SuppressWarnings("unused")
      private @Nullable String field1;
      @SuppressWarnings("unused")
      private @Nullable String field2;
    }

    @ItemNameKeyClass("itemNameKeyClass")
    public static class ClassSingleLayerInkc extends ClassSingleLayer {}

    @ClassAlwaysFalse(propertyPath = {"field1", "field2"})
    public static class ClassSingleLayerConRoot extends ClassSingleLayer implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("field1").itemNameKey("icField1")};
      }
    }

    public static class ClassSingleLayerConChild {
      @Valid
      private Child child = new Child();

      @ClassAlwaysFalse(propertyPath = {"field1", "field2"})
      private static class Child extends ClassSingleLayer implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("field1").itemNameKey("icField1")};
        }
      }
    }

    public static class ClassMultipleLayer {
      @Valid
      private Child child = new Child();

      private static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }

    public static class ClassMultipleLayerInkc {
      @Valid
      private Child child = new Child();

      private static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          @ItemNameKeyClass("itemNameKeyClass")
          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }

    public static class ClassMultipleLayerConRoot extends ClassMultipleLayer
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("child.grandChild.theChild.field1").itemNameKey("icField1")};
      }
    }

    public static class ClassMultipleLayerConChild {
      @Valid
      private Child child = new Child();

      private static class Child implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("grandChild.theChild.field1").itemNameKey("icField1")};
        }

        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }

    public static class MethodSingleLayer {
      @SuppressWarnings("unused")
      private @Nullable String field1;
      @SuppressWarnings("unused")
      private @Nullable String field2;

      @MethodAlwaysFalse(propertyPath = {"field1", "field2"})
      public boolean isAlwaysFalse() {
        return false;
      }
    }

    @ItemNameKeyClass("itemNameKeyClass")
    public static class MethodSingleLayerInkc extends MethodSingleLayer {}

    public static class MethodSingleLayerConRoot extends MethodSingleLayer
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("field1").itemNameKey("icField1")};
      }
    }

    public static class MethodSingleLayerConChild {
      @Valid
      private Child child = new Child();

      private static class Child extends MethodSingleLayer implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("field1").itemNameKey("icField1")};
        }

        @MethodAlwaysFalse(propertyPath = {"field1", "field2"})
        public boolean isAlwaysFalse() {
          return false;
        }
      }
    }

    public static class MethodMultipleLayer {
      @Valid
      private Child child = new Child();

      private static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }

    public static class MethodMultipleLayerInkc {
      @Valid
      private Child child = new Child();

      private static class Child {
        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          @ItemNameKeyClass("itemNameKeyClass")
          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }

    public static class MethodMultipleLayerConRoot extends MethodMultipleLayer
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("child.grandChild.theChild.field1").itemNameKey("icField1")};
      }
    }

    public static class MethodMultipleLayerConChild {
      @Valid
      private Child child = new Child();

      private static class Child implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("grandChild.theChild.field1").itemNameKey("icField1")};
        }

        @Valid
        private GrandChild grandChild = new GrandChild();

        @ClassAlwaysFalse(propertyPath = {"theChild.field1", "theChild.field2"})
        private static class GrandChild {
          @SuppressWarnings("unused")
          private TheChild theChild = new TheChild();

          private static class TheChild {
            @SuppressWarnings("unused")
            private @Nullable String field1;
            @SuppressWarnings("unused")
            private @Nullable String field2;
          }
        }
      }
    }
  }

  // -------------------------------------------------------------------------
  // Basic collection types (List, Set, Map, Array of primitives/basic types)
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("item name and item name path - basic collection types")
  class BasicCollectionTypes {

    /**
     * It doesn't seem important
     *     whether the validator is {@code @NotNull} or other validators,
     *     but SingleLayer test is executed just in case.
     */
    @Test
    @DisplayName("List: the item name is capitalized only at the start of a message")
    void itemNameCapitalizedOnlyAtStartOfMessage() {
      // at the start of a message
      assertThat(validateCollection(new StringList(List.of("1", "a")), true, false))
          .startsWith("Element 2 of 'string list'");
      // in the middle of a message
      assertThat(validateCollection(new StringListItemNameInMiddle(List.of("1", "a")), true,
          false)).isEqualTo("check element 2 of 'string list'");
    }

    @Test
    @DisplayName("List: item name path includes element index and containing field name")
    void list() {
      String msg = null;
      String expected = null;
      List<String> strList = null;

      // Container (besides collection) needed to validate values.
      @Valid
      @NotNull
      List<@NotNull String> lst = new ArrayList<>();
      lst.add(null);
      assertThat(validator.validate(lst)).isEmpty();

      // List is null (propertyPath: stringList)
      msg = validateCollection(new StringListNotNull(null), true, false);
      assertThat(msg).isEqualTo("'string list' must not be null.");
      // element of List is null (propertyPath: stringList[1].<list element>)
      strList = new ArrayList<>(List.of("a"));
      strList.add(null);
      msg = validateCollection(new StringListNotNull(strList), true, false);
      assertThat(msg).isEqualTo("Element 2 of 'string list' must not be null.");

      String MSG = " must match \"[1-9]*\". (input: a)";

      // Single layer - single collection (propertyPath: strList[1].<list element>)

      // no itemName
      msg = validateCollection(new StringList(List.of("1", "a")), false, false);
      assertThat(msg).isEqualTo("must match \"[1-9]*\"");
      // itemName
      msg = validateCollection(new StringList(List.of("1", "a")), true, false);
      assertThat(msg).isEqualTo("Element 2 of 'string list'" + MSG);
      // itemNamePath
      msg = validateCollection(new StringList(List.of("1", "a")), true, true);
      assertThat(msg).isEqualTo("Element 2 of 'string list'" + MSG);
      // itemNamePath + itemNameKeyClass
      msg = validateCollection(new StringListInkc(List.of("1", "a")), true, true);
      assertThat(msg).isEqualTo(
          "Element 2 of 'ItemNameKeyClass considered string list'" + MSG);
      // itemNamePath + ItemContainer(root)
      msg = validateCollection(new StringListConRoot(List.of("1", "a")), true, true);
      assertThat(msg).isEqualTo(
          "Element 2 of 'ItemContainer considered string list'" + MSG);
      // itemNamePath + ItemContainer(child)
      StringListConChild.Child child = new StringListConChild.Child(List.of("1", "a"));
      expected =
          "Element 2 of 'ItemContainer considered string list' in 'child field'" + MSG;
      msg = validateCollection(new StringListConChild(child), true, true);
      assertThat(msg).isEqualTo(expected);

      // Multiple layer - Multiple collection
      StringMulListList strMulListList = new StringMulListList();
      msg = validateCollection(strMulListList, false, false);
      assertThat(msg).isEqualTo("must match \"[1-9]*\"");
      msg = validateCollection(strMulListList, true, false);
      assertThat(msg).isEqualTo(
          "Element 2 in element 1 of 'grand child string list list'" + MSG);
      expected = "Element 2 in element 1 of 'grand child string list list' in"
          + " 'grand child field' in 'child field'" + MSG;
      msg = validateCollection(strMulListList, true, true);
      assertThat(msg).isEqualTo(expected);
      // itemNamePath + itemNameKeyClass
      StringMulListListInkc strMulListListInkc =
          new StringMulListListInkc(new StringMulListListInkc.Child(
              new StringMulListListInkc.GrandChild(List.of(List.of("1", "a")))));
      // The leaf collection field ("child.grandChild.strListList") is nested, so its class part
      // now comes from the path segment ("grandChild"), bypassing GrandChild's own
      // @ItemNameKeyClass -- same resolution (and same text) as the non-annotated
      // StringMulListList case above.
      expected = "Element 2 in element 1 of 'grand"
          + " child string list list' in 'grand child field' in 'child field'"
          + MSG;
      msg = validateCollection(strMulListListInkc, true, true);
      assertThat(msg).isEqualTo(expected);
      // itemNamePath + ItemContainer(root)
      StringMulListListConRoot strMulListListConRoot = new StringMulListListConRoot(
          new StringMulListList.Child(
              new StringMulListList.GrandChild(List.of(List.of("1", "a")))));
      expected = "Element 2 in element 1 of 'ItemContainer considered string list list' in"
          + " 'grand child field' in 'child field'" + MSG;
      msg = validateCollection(strMulListListConRoot, true, true);
      assertThat(msg).isEqualTo(expected);
      // itemNamePath + ItemContainer(child)
      StringMulListListConChild strMulListListConChild = new StringMulListListConChild();
      expected = "Element 2 in element 1 of 'ItemContainer considered string list list' in"
          + " 'grand child field' in 'child field'" + MSG;
      msg = validateCollection(strMulListListConChild, true, true);
      assertThat(msg).isEqualTo(expected);
    }

    /**
     * It doesn't seem important
     *     whether the validator is {@code @NotNull} or other validators,
     *     but SingleLayer test is executed just in case.
     */
    @Test
    @DisplayName("Set, Map, Array (basic types): @NotNull violation message contains type context")
    void singleLayerOtherThanListNotNullValidation() {
      String msg = null;

      // Set is null (propertyPath: integerSet)
      msg = validateCollection(new ColFieldOfBasicNotNull.IntegerSet(null), true, false);
      assertThat(msg).isEqualTo("'integer set' must not be null.");
      // element of Set is null (propertyPath: integerSet[].<iterable element>)
      Set<Integer> intSet = new HashSet<>();
      intSet.add(1);
      intSet.add(null);
      msg = validateCollection(new ColFieldOfBasicNotNull.IntegerSet(intSet), true, false);
      assertThat(msg).isEqualTo("Some element of 'integer set' must not be null.");

      // Map is null (propertyPath: strDateMap)
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(null), true, false);
      assertThat(msg).isEqualTo("'string date map' must not be null.");
      // element of Map key is null (propertyPath: strDateMap<K>[].<map key>)
      Map<String, LocalDate> strDateMap = new HashMap<>();
      strDateMap.put(null, LocalDate.now());
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo(
          "Some key of 'string date map' must not be null.");
      // element of Map value is null (propertyPath: strDateMap[test].<map value>)
      strDateMap.clear();
      strDateMap.put("testKey", null);
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo(
          "Element with key 'testKey' of 'string date map' must not be null.");

      // array is null (propertyPath: blArray)
      msg = validateCollection(new ColFieldOfBasicNotNull.BooleanArray(null), true, false);
      assertThat(msg).isEqualTo("'boolean array' must not be null.");
      // element of array cannot be validated.
      assertThat(validator
          .validate(new ColFieldOfBasicNotNull.BooleanArray(new Boolean[]{true, null}))).isEmpty();
    }

    @Test
    @DisplayName("Set, Map, Array (basic types): non-null violation message contains type context")
    void singleLayerNotNonNullValidation() {
      String msg = null;

      // element of Set is not min (propertyPath: intSet[].<iterable element>)
      Set<Integer> intSet = new HashSet<>();
      intSet.add(5);
      intSet.add(2);
      msg = validateCollection(new ColFieldOfBasicOtherThanNotNull.IntegerSet(intSet), true, false);
      assertThat(msg).isEqualTo(
          "Some element of 'integer set' must be greater than or equal to 3. (input: 2)");

      // element of Map key is not regexp (propertyPath: strDateMap<K>[a].<map key>)
      Map<String, LocalDate> strDateMap = new HashMap<>();
      strDateMap.put("a", LocalDate.of(2101, 1, 1));
      msg = validateCollection(
          new ColFieldOfBasicOtherThanNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo("Some key of 'string date map' must match"
          + " \"[1-9]*\". (input: a)");

      // element of Map value is future date failure
      strDateMap.clear();
      strDateMap.put("1", LocalDate.of(2001, 1, 1));
      msg = validateCollection(
          new ColFieldOfBasicOtherThanNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo("Element with key '1' of 'string date map' "
          + "must be a future date. (input: 2001-01-01)");

      // array is null (propertyPath: blArray)
      msg = validateCollection(new ColFieldOfBasicOtherThanNotNull.BooleanArray(null), true, false);
      assertThat(msg).isEqualTo("'boolean array' must not be null.");
      assertThat(validator.validate(
          new ColFieldOfBasicOtherThanNotNull.BooleanArray(new Boolean[]{true, null}))).isEmpty();
    }

    @Test
    @DisplayName("Map key whose toString() contains '.', '[' or ']': key shown as it is")
    void mapKeyWithPropertyPathSyntaxCharacters() {
      Map<String, LocalDate> strDateMap = new HashMap<>();
      String msg = null;

      // propertyPath: strDateMap[1.5].<map value>
      strDateMap.put("1.5", null);
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo(
          "Element with key '1.5' of 'string date map' must not be null.");

      // propertyPath: strDateMap[a]b].<map value>
      strDateMap.clear();
      strDateMap.put("a]b", null);
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo(
          "Element with key 'a]b' of 'string date map' must not be null.");

      // propertyPath: strDateMap[[x]].<map value>
      strDateMap.clear();
      strDateMap.put("[x]", null);
      msg = validateCollection(new ColFieldOfBasicNotNull.StringDateMap(strDateMap), true, false);
      assertThat(msg).isEqualTo(
          "Element with key '[x]' of 'string date map' must not be null.");
    }

    @Test
    @DisplayName("nested Set and Map: item path reflects nesting depth")
    void multipleLayersOtherThanList() {
      String msg = null;
      // element of Set in Set is null
      Set<Set<Integer>> intSetSet = new HashSet<>();
      Set<Integer> intSet = new HashSet<>();
      intSet.add(1);
      intSet.add(null);
      intSetSet.add(intSet);
      msg = validateCollection(new ColFieldOfMulLayerBasic.IntegerSetSet(intSetSet), true, false);
      assertThat(msg).isEqualTo(
          "Some element in some element of 'integer set set' must not be null.");

      // element of Map key in Map key is null
      Map<Map<String, LocalDate>, Map<String, LocalDate>> strDateMapMap = new HashMap<>();
      Map<String, LocalDate> nonnullStrDateMap = new HashMap<>();
      nonnullStrDateMap.put("a", LocalDate.of(2001, 1, 1));
      Map<String, LocalDate> strDateMap = new HashMap<>();
      strDateMap.put(null, LocalDate.now());
      strDateMapMap.put(strDateMap, nonnullStrDateMap);
      msg = validateCollection(
          new ColFieldOfMulLayerBasic.StringDateMapMap(strDateMapMap), true, false);
      assertThat(msg).isEqualTo(
          "Some key in some key of 'string date"
              + " map map' must not be null.");
      // element of Map value in Map value is null
      strDateMap.clear();
      strDateMap.put("testKey", null);
      strDateMapMap.clear();
      strDateMapMap.put(nonnullStrDateMap, strDateMap);
      msg = validateCollection(
          new ColFieldOfMulLayerBasic.StringDateMapMap(strDateMapMap), true, false);
      assertThat(msg).isEqualTo("Element with key 'testKey' in element with key "
          + "'{a=2001-01-01}' of 'string date map map' must not be null.");

      // element of array in array cannot be validated.
      assertThat(validator.validate(new ColFieldOfMulLayerBasic.BooleaArraynArray(
          new Boolean[][]{new Boolean[]{true, null}}))).isEmpty();

      // mix
      Map<String, @NotNull Integer> map = new HashMap<>();
      map.put("testKey", null);
      Set<Map<String, @NotNull Integer>> setMap = Set.of(map);
      List<Set<Map<String, @NotNull Integer>>> listSetMap = List.of(setMap);
      msg = validateCollection(new ColFieldOfMulLayerBasic.ListSetMap(listSetMap), true, false);
      assertThat(msg).isEqualTo("Element with key 'testKey' in some element in"
          + " element 1 of 'list set map' must not be null.");
    }

    public static record StringListNotNull(@NotNull @Nullable List<@NotNull String> strList) {}

    public static record StringList(List<@Pattern(regexp = "[1-9]*") String> strList) {}

    @ItemNameKeyClass("stringList")
    public static record StringListItemNameInMiddle(
        List<@Pattern(regexp = "[1-9]*", message = "check {0}") String> strList) {}

    @ItemNameKeyClass("itemNameKeyClass")
    public static record StringListInkc(List<@Pattern(regexp = "[1-9]*") String> strList) {}

    public static record StringListConRoot(List<@Pattern(regexp = "[1-9]*") String> strList)
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("strList").itemNameKey("icStrList")};
      }
    }

    public static record StringListConChild(@Valid Child child) {
      private static record Child(List<@Pattern(regexp = "[1-9]*") String> strList)
          implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("strList").itemNameKey("icStrList")};
        }
      }
    }

    public static class StringMulListList {
      @Valid
      protected Child child =
          new Child(new StringMulListList.GrandChild(List.of(List.of("1", "a"))));

      static record Child(@Valid GrandChild grandChild) {}

      private static record GrandChild(
          List<List<@Pattern(regexp = "[1-9]*") String>> strListList) {}
    }

    @ItemNameKeyClass("StringMulListList")
    public static record StringMulListListInkc(@Valid Child child) {
      private static record Child(@Valid GrandChild grandChild) {}

      @ItemNameKeyClass("itemNameKeyClass")
      private static record GrandChild(
          List<List<@Pattern(regexp = "[1-9]*") String>> strListList) {}
    }

    public static class StringMulListListConRoot extends StringMulListList
        implements ItemContainer {
      public StringMulListListConRoot(
          @SuppressWarnings("exports") StringMulListList.Child child) {
        this.child = child;
      }

      @Override
      public Item[] customizedItems() {
        return new Item[]{
            new Item("child.grandChild.strListList").itemNameKey("icStrListList")};
      }
    }

    public static class StringMulListListConChild {
      @Valid
      protected Child child = new Child(new GrandChild(List.of(List.of("1", "a"))));

      static record Child(@Valid GrandChild grandChild) implements ItemContainer {
        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("grandChild.strListList").itemNameKey("icStrListList")};
        }
      }

      private static record GrandChild(
          List<List<@Pattern(regexp = "[1-9]*") String>> strListList) {}
    }

    public static class ColFieldOfBasicNotNull {
      public static record IntegerSet(@NotNull @Nullable Set<@NotNull Integer> intSet) {}

      public static record StringDateMap(
          @NotNull @Nullable Map<@NotNull String, @NotNull LocalDate> strDateMap) {}

      public static record BooleanArray(@NotNull Boolean @NotNull @Nullable [] blArray) {}
    }

    public static class ColFieldOfBasicOtherThanNotNull {
      public static record IntegerSet(Set<@Min(3) Integer> intSet) {}

      public static record StringDateMap(
          Map<@Pattern(regexp = "[1-9]*") String, @Future LocalDate> strDateMap) {}

      public static record BooleanArray(@NotNull Boolean @NotNull @Nullable [] blArray) {}
    }

    public static class ColFieldOfMulLayerBasic {
      public static record IntegerSetSet(
          @NotNull Set<@NotNull Set<@NotNull Integer>> intSetSet) {}

      public static record StringDateMapMap(
          @NotNull Map<@NotNull Map<@NotNull String, @NotNull LocalDate>,
              Map<@NotNull String, @NotNull LocalDate>> strDateMapMap) {}

      public static record BooleaArraynArray(
          @NotNull Boolean @NotNull [] @NotNull [] blArrayArray) {}

      public static record ListSetMap(
          List<Set<Map<String, @NotNull Integer>>> listSetMap) {}
    }
  }

  // -------------------------------------------------------------------------
  // Custom objects in collections
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("item name and item name path - custom objects in collections")
  class CustomObjectsInCollections {

    /**
     * It doesn't seem important
     *     whether the validator is {@code @NotNull} or other validators,
     *     but SingleLayer test is executed just in case.
     */
    @Test
    @DisplayName("List of custom objects: item path includes element index")
    void list() {
      String msg = null;
      String MSG = " must not be null.";

      List<TargetCls> targetList =
          List.of(new TargetCls[]{new TargetCls("a"), new TargetCls(null)});
      List<TargetClsInkc> targetInkcList =
          List.of(new TargetClsInkc[]{new TargetClsInkc("a"), new TargetClsInkc(null)});

      // Single layer - single collection
      msg = validateCollection(new SingleList(targetList), false, false);
      assertThat(msg).isEqualTo("must not be null");
      msg = validateCollection(new SingleList(targetList), true, false);
      assertThat(msg).isEqualTo("'target field'" + MSG);
      msg = validateCollection(new SingleList(targetList), true, true);
      assertThat(msg).isEqualTo(
          "'target field' in element 2 of 'target list'" + MSG);
      // The leaf collection field ("targetList[].field") is nested, so its class part now comes
      // from the path segment ("targetList"), bypassing TargetClsInkc's own @ItemNameKeyClass --
      // same resolution (and same text) as the plain SingleList case above.
      msg = validateCollection(new SingleListInkc(targetInkcList), true, true);
      assertThat(msg).isEqualTo(
          "'target field' in element 2 of 'target list'" + MSG);
      msg = validateCollection(new SingleListConRoot(targetList), true, true);
      assertThat(msg).isEqualTo(
          "'ItemContainer considered field' in element 2 of 'target list'" + MSG);
      SingleListConChild.Child child =
          new SingleListConChild.Child(new SingleListConChild.GrandChild[]{
              new SingleListConChild.GrandChild(null)});
      // The nested itemPropertyPath ("grandChildListList[].field") means the class part comes
      // from the path segment ("grandChildListList"), not GrandChild's reflected class name;
      // Child's own customizedItems() registration of "field" (unqualified) never matches this
      // array-element path, so it falls through to this default resolution either way.
      String expected = "'sample field in grandChild list list' in"
          + " element 1 of 'grand child list list'" + MSG;
      msg = validateCollection(child, true, true);
      assertThat(msg).isEqualTo(expected);

      // Multiple layer - Multiple collection
      MulList mulListList =
          new MulList(new MulList.Child(new MulList.GrandChild[]{new MulList.GrandChild(null)}));
      msg = validateCollection(mulListList, false, false);
      assertThat(msg).isEqualTo("must not be null");
      msg = validateCollection(mulListList, true, false);
      assertThat(msg).isEqualTo("'sample field in grandChild'" + MSG);
      expected = "'sample field in grandChild' in element 1"
          + " of 'grand child field' in 'child field'" + MSG;
      msg = validateCollection(mulListList, true, true);
      assertThat(msg).isEqualTo(expected);
      // The leaf collection field ("child.grandChildListList[].field") is nested, so its class
      // part now comes from the path segment ("grandChildListList"), bypassing GrandChild's own
      // @ItemNameKeyClass -- same resolution (and same text) as the non-annotated MulList case
      // above.
      MulListInkc mulListListInkc = new MulListInkc(
          new MulListInkc.Child(new MulListInkc.GrandChild[]{new MulListInkc.GrandChild(null)}));
      expected = "'sample field in grandChild' in element 1 of 'grand"
          + " child field' in 'child field'" + MSG;
      msg = validateCollection(mulListListInkc, true, true);
      assertThat(msg).isEqualTo(expected);
      MulListConRoot mulListListConRoot = new MulListConRoot(
          new MulListConRoot.Child(
              new MulListConRoot.GrandChild[]{new MulListConRoot.GrandChild(null)}));
      expected = "'ItemContainer considered field' in element 1"
          + " of 'grand child list list' in 'child field'" + MSG;
      msg = validateCollection(mulListListConRoot, true, true);
      assertThat(msg).isEqualTo(expected);
    }

    @Test
    @DisplayName("Set of custom objects: item path uses 'some element'")
    void set() {
      String MSG = " must not be null.";
      Set<TargetCls> targetSet = new HashSet<>();
      targetSet.add(new TargetCls("a"));
      targetSet.add(new TargetCls(null));

      assertThat(validateCollection(new SingleSet(targetSet), false, false))
          .isEqualTo("must not be null");
      assertThat(validateCollection(new SingleSet(targetSet), true, false))
          .isEqualTo("'target field'" + MSG);
      assertThat(validateCollection(new SingleSet(targetSet), true, true))
          .isEqualTo("'target field' in some element of 'target set'" + MSG);
    }

    @Test
    @DisplayName("Map value of custom objects: item path includes key")
    void mapValue() {
      String MSG = " must not be null.";
      Map<String, TargetCls> targetMapValue = new HashMap<>();
      targetMapValue.put("key1", new TargetCls(null));

      assertThat(validateCollection(new SingleMapValue(targetMapValue), false, false))
          .isEqualTo("must not be null");
      assertThat(validateCollection(new SingleMapValue(targetMapValue), true, false))
          .isEqualTo("'target field'" + MSG);
      assertThat(validateCollection(new SingleMapValue(targetMapValue), true, true))
          .isEqualTo(
              "'target field' in element with key 'key1' of 'target map value'" + MSG);
    }

    @Test
    @DisplayName("Array of custom objects: item path includes element index")
    void array() {
      String MSG = " must not be null.";
      TargetCls[] targetArray = new TargetCls[]{new TargetCls("a"), new TargetCls(null)};

      assertThat(validateCollection(new SingleArray(targetArray), false, false))
          .isEqualTo("must not be null");
      assertThat(validateCollection(new SingleArray(targetArray), true, false))
          .isEqualTo("'target field'" + MSG);
      assertThat(validateCollection(new SingleArray(targetArray), true, true))
          .isEqualTo("'target field' in element 2 of 'target array'" + MSG);
    }

    @Test
    @DisplayName("@ItemNameKeyClass at a collection field: its value is used as the class part")
    void itemNameKeyClassAtCollectionField() {
      String MSG = " must not be null.";
      List<TargetCls> targetList =
          List.of(new TargetCls[]{new TargetCls("a"), new TargetCls(null)});

      // Without the annotation the itemNameKey would be "annotatedTargetList.field",
      // which is not defined in item_names. The annotation makes it "targetCls.field".
      assertThat(validateCollection(new SingleListFieldInkc(targetList), true, false))
          .isEqualTo("'target field'" + MSG);
      assertThat(validateCollection(new SingleListFieldInkcConRoot(targetList), true, false))
          .isEqualTo("'target field'" + MSG);
    }

    @Test
    @DisplayName("itemNamePath: nested object below a collection element")
    void nestedObjectBelowCollectionElement() {
      NestedInElement obj = new NestedInElement(List.of(
          new NestedInElement.Order(new NestedInElement.Address("1")),
          new NestedInElement.Order(new NestedInElement.Address(null))));

      assertThat(validateCollection(obj, true, false)).isEqualTo("'zip code' must not be null.");
      assertThat(validateCollection(obj, true, true)).isEqualTo(
          "'zip code' in 'address' in element 2 of 'order list' must not be null.");
    }

    @Test
    @DisplayName("itemNamePath: Map value in a nested object")
    void mapValueInNestedObject() {
      Map<String, TargetCls> map = new HashMap<>();
      map.put("key1", new TargetCls(null));
      MapInChild obj = new MapInChild(new MapInChild.Child(map));

      assertThat(validateCollection(obj, true, true)).isEqualTo("'target field' in element"
          + " with key 'key1' of 'target map' in 'child field' must not be null.");
    }

    @Test
    @DisplayName("itemNamePath: field of a bean Map key")
    void mapKeyBean() {
      // toString() of the key (a record) is "TargetCls[field=null]", which contains brackets.
      SingleMapKey obj = new SingleMapKey();
      obj.targetMapKey.put(new TargetCls(null), "v");

      assertThat(validateCollection(obj, true, false)).isEqualTo("'target field' must not be null.");
      assertThat(validateCollection(obj, true, true)).isEqualTo("'target field' in some"
          + " key of 'target map key' must not be null.");
    }

    @Test
    @DisplayName("itemNamePath: List of beans in a Map value")
    void listOfBeansInMapValue() {
      MapOfList obj = new MapOfList();
      obj.targetMapList.put("key1", List.of(new TargetCls("a"), new TargetCls(null)));

      assertThat(validateCollection(obj, true, true)).isEqualTo("'target field' in element 2"
          + " in element with key 'key1' of 'target map list' must not be null.");
    }

    @Test
    @DisplayName("itemNamePath: Map key containing '.' in a nested object")
    void mapKeyWithDotInNestedObject() {
      DotKeyInChild obj = new DotKeyInChild(new DotKeyInChild.Child());
      obj.child().targetMapValue.put("1.5", new TargetCls(null));

      assertThat(validateCollection(obj, true, true)).isEqualTo("'target field' in element"
          + " with key '1.5' of 'target map value' in 'child field' must not be null.");
    }

    public static record NestedInElement(@Valid List<Order> orderList) {
      public static record Order(@Valid Address address) {}

      public static record Address(@NotNull @Nullable String zip) {}
    }

    public static record MapInChild(@Valid Child child) {
      public static record Child(@Valid Map<String, TargetCls> targetMap) {}
    }

    // The following classes are not records, since @Valid is placed on a type argument
    // (see the comment on SingleArray).
    public static class SingleMapKey {
      final Map<@Valid TargetCls, String> targetMapKey = new HashMap<>();
    }

    public static class MapOfList {
      final Map<String, List<@Valid TargetCls>> targetMapList = new HashMap<>();
    }

    public static record DotKeyInChild(@Valid Child child) {
      public static class Child {
        final Map<String, @Valid TargetCls> targetMapValue = new HashMap<>();
      }
    }

    public static record TargetCls(@NotNull @Nullable String field) {}

    @ItemNameKeyClass("itemNameKeyClass")
    public static record TargetClsInkc(@NotNull @Nullable String field) {}

    public static record SingleList(@Valid List<TargetCls> targetList) {}

    public static record SingleListInkc(@Valid List<TargetClsInkc> targetList) {}

    public static record SingleListFieldInkc(
        @Valid @ItemNameKeyClass("targetCls") List<TargetCls> annotatedTargetList) {}

    public static record SingleListFieldInkcConRoot(
        @Valid @ItemNameKeyClass("targetCls") List<TargetCls> annotatedTargetList)
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{};
      }
    }

    public static record SingleListConRoot(@Valid List<TargetCls> targetList)
        implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("targetList[].field").itemNameKey("icField")};
      }
    }

    public static record SingleListConChild(@Valid Child child) {
      private static class Child implements ItemContainer {
        @Valid
        final GrandChild[] grandChildListList;

        Child(GrandChild[] grandChildListList) {
          this.grandChildListList = grandChildListList;
        }

        @Override
        public Item[] customizedItems() {
          return new Item[]{new Item("field").itemNameKey("icField")};
        }
      }

      private static record GrandChild(@NotNull @Nullable String field) {}
    }

    public static record MulList(@Valid Child child) {
      private static class Child {
        @Valid
        final GrandChild[] grandChild;

        Child(GrandChild[] grandChild) {
          this.grandChild = grandChild;
        }
      }

      private static record GrandChild(@NotNull @Nullable String field) {}
    }

    public static record MulListInkc(@Valid Child child) {
      private static class Child {
        @Valid
        final GrandChild[] grandChild;

        Child(GrandChild[] grandChild) {
          this.grandChild = grandChild;
        }
      }

      @ItemNameKeyClass("itemNameKeyClass")
      private static record GrandChild(@NotNull @Nullable String field) {}
    }

    public static record MulListConRoot(@Valid Child child) implements ItemContainer {
      @Override
      public Item[] customizedItems() {
        return new Item[]{new Item("child.grandChildListList[].field").itemNameKey("icField")};
      }

      private static class Child {
        @Valid
        final GrandChild[] grandChildListList;

        Child(GrandChild[] grandChildListList) {
          this.grandChildListList = grandChildListList;
        }
      }

      private static record GrandChild(@NotNull @Nullable String field) {}
    }

    public static record SingleSet(@Valid Set<TargetCls> targetSet) {}

    public static record SingleMapValue(@Valid Map<String, TargetCls> targetMapValue) {}

    // Hibernate Validator emits HV000271 ("@Valid on a container is deprecated;
    // use type argument") for the field/accessor/constructor of this record.
    // @Valid is intentionally placed on the container (not the type argument)
    // throughout this nested class: this project's compiler flags
    // (-XDaddTypeAnnotationsToSymbol=true combined with the Error Prone javac
    // plugin, see root pom.xml) drop the RuntimeVisibleTypeAnnotations needed
    // for Hibernate Validator to see @Valid when placed on a record component's
    // generic type argument, which silently disables cascading validation.
    // Container-level @Valid is unaffected and is also the only spec-compliant
    // option for arrays, which have no type-argument syntax in Java.
    public static record SingleArray(@Valid TargetCls[] targetArray) {}
  }

  // -------------------------------------------------------------------------
  // jp.ecuacion.lib.core.item-name.list-index-base
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("list-index-base: how the elements of a List are numbered in item names")
  class ListIndexBase {

    private String validateWithListIndexBase(@Nullable String listIndexBase, Object object,
        Locale locale) {
      String key = MessageUtil.PROP_KEY_LIST_INDEX_BASE;
      try {
        if (listIndexBase != null) {
          // JVM system properties take precedence over application.properties.
          System.setProperty(key, listIndexBase);
        }
        Violations violations = new Violations().validate(object)
            .withMessageParameters(p -> p.showsItemName(true).showsItemNamePath(true));
        return ExceptionUtil.getMessageList(violations, locale, true).get(0);

      } finally {
        System.clearProperty(key);
      }
    }

    private final Object listElement =
        new BasicCollectionTypes.StringList(List.of("1", "a"));

    private final Object customObjectInList = new CustomObjectsInCollections.SingleList(List.of(
        new CustomObjectsInCollections.TargetCls("a"),
        new CustomObjectsInCollections.TargetCls(null)));

    @Test
    @DisplayName("not set: numbered from 1")
    void notSet() {
      assertThat(validateWithListIndexBase(null, listElement, Locale.ENGLISH))
          .startsWith("Element 2 of 'string list'");
      assertThat(validateWithListIndexBase(null, customObjectInList, Locale.ENGLISH))
          .isEqualTo("'target field' in element 2 of 'target list' must not be null.");
    }

    @Test
    @DisplayName("1: numbered from 1")
    void oneBased() {
      assertThat(validateWithListIndexBase("1", listElement, Locale.ENGLISH))
          .startsWith("Element 2 of 'string list'");
      assertThat(validateWithListIndexBase("1", customObjectInList, Locale.ENGLISH))
          .isEqualTo("'target field' in element 2 of 'target list' must not be null.");
    }

    @Test
    @DisplayName("0: shown by the index, the same as the one in the property path")
    void zeroBased() {
      assertThat(validateWithListIndexBase("0", listElement, Locale.ENGLISH))
          .startsWith("Element with index 1 of 'string list'");
      assertThat(validateWithListIndexBase("0", customObjectInList, Locale.ENGLISH)).isEqualTo(
          "'target field' in element with index 1 of 'target list' must not be null.");
      assertThat(validateWithListIndexBase("0", customObjectInList, Locale.JAPANESE))
          .contains("indexが1の要素");
    }

    @Test
    @DisplayName("other values: an exception is thrown")
    void invalidValue() {
      org.assertj.core.api.Assertions
          .assertThatThrownBy(
              () -> validateWithListIndexBase("2", customObjectInList, Locale.ENGLISH))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining(MessageUtil.PROP_KEY_LIST_INDEX_BASE);
    }
  }

  // -------------------------------------------------------------------------
  // getMessageList from Throwable
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageList from Throwable")
  class MessageListFromThrowable {

    @Test
    @DisplayName("RuntimeException: returns its message")
    void runtimeException() {
      List<String> msgs = ExceptionUtil.getMessageList(new RuntimeException("boom"));
      assertThat(msgs).containsExactly("boom");
    }

    @Test
    @DisplayName("RuntimeException with null message: returns empty list")
    void runtimeExceptionNullMessage() {
      List<String> msgs = ExceptionUtil.getMessageList(new RuntimeException());
      assertThat(msgs).isEmpty();
    }

    @Test
    @DisplayName("ViolationException: returns resolved business violation message")
    void violationException() {
      ViolationException ve =
          new ViolationException(new Violations().add(new BusinessViolation("MSG1")));
      List<String> msgs = ExceptionUtil.getMessageList(ve, Locale.ENGLISH, false);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("ConstraintViolationException: returns resolved constraint message")
    void constraintViolationException() {
      Set<ConstraintViolation<SimpleNotNullBean>> cvs =
          validator.validate(new SimpleNotNullBean(null));
      List<String> msgs =
          ExceptionUtil.getMessageList(new ConstraintViolationException(cvs), Locale.ENGLISH, false);
      assertThat(msgs).hasSize(1);
      assertThat(msgs.get(0)).contains("must not be null");
    }

    public static record SimpleNotNullBean(@NotNull @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // getMessageList from Violations
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageList from Violations")
  class MessageListFromViolations {

    @Test
    @DisplayName("single business violation: returns resolved message")
    void singleBusinessViolation() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("multiple business violations: returns all messages")
    void multipleBusinessViolations() {
      Violations v = new Violations()
          .add(new BusinessViolation("MSG1"))
          .add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs).hasSize(2);
    }

    @Test
    @DisplayName("no locale specified: defaults to ROOT locale")
    void noLocale() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v);
      assertThat(msgs).hasSize(1);
    }
  }

  // -------------------------------------------------------------------------
  // getMessageList from ViolationException
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageList from ViolationException")
  class MessageListFromViolationException {

    @Test
    @DisplayName("returns messages from the exception's violations")
    void basic() {
      ViolationException ve =
          new ViolationException(new Violations().add(new BusinessViolation("MSG1")));
      List<String> msgs = ExceptionUtil.getMessageList(ve);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("with locale: message resolved for specified locale")
    void withLocale() {
      ViolationException ve =
          new ViolationException(new Violations().add(new BusinessViolation("MSG1")));
      List<String> msgs = ExceptionUtil.getMessageList(ve, Locale.ENGLISH);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("with showsItemNameAsDefault flag: delegates correctly")
    void withFlag() {
      ViolationException ve =
          new ViolationException(new Violations().add(new BusinessViolation("MSG1")));
      List<String> msgs = ExceptionUtil.getMessageList(ve, false);
      assertThat(msgs).containsExactly("message 1.");
    }
  }

  // -------------------------------------------------------------------------
  // getMessageList delegate overloads (0% coverage)
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageList delegate overloads")
  class MessageListDelegateOverloads {

    private static record DelegateBean(@NotNull @Nullable String value) {}

    private Set<ConstraintViolation<DelegateBean>> violations() {
      return validator.validate(new DelegateBean(null));
    }

    @Test
    @DisplayName("getMessageList(Set): delegates to locale-less overload")
    void set() {
      assertThat(ExceptionUtil.getMessageList(violations())).hasSize(1);
    }

    @Test
    @DisplayName("getMessageList(Set, boolean): delegates with isWithItemNames flag")
    void setWithBoolean() {
      assertThat(ExceptionUtil.getMessageList(violations(), false)).hasSize(1);
    }

    @Test
    @DisplayName("getMessageList(Set, boolean, MessageParameters): delegates with params")
    void setWithBooleanAndParams() {
      assertThat(ExceptionUtil.getMessageList(
          violations(), false, Violations.newMessageParameters())).hasSize(1);
    }

    @Test
    @DisplayName("getMessageList(Throwable, Locale): delegates correctly")
    void throwableWithLocale() {
      List<String> msgs =
          ExceptionUtil.getMessageList(new RuntimeException("boom"), Locale.ENGLISH);
      assertThat(msgs).containsExactly("boom");
    }

    @Test
    @DisplayName("getMessageList(Throwable, boolean): delegates correctly")
    void throwableWithBoolean() {
      List<String> msgs = ExceptionUtil.getMessageList(new RuntimeException("boom"), false);
      assertThat(msgs).containsExactly("boom");
    }
  }

  // -------------------------------------------------------------------------
  // getMessageFromBusinessViolation additional branches
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageFromBusinessViolation - additional branches")
  class MessageFromBusinessViolationBranches {

    @Test
    @DisplayName("showsItemNameAsDefault=true: uses withItemName message lookup")
    void showsItemNameAsDefaultTrue() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, true);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("explicit showsItemName(false): overrides default")
    void explicitShowsItemNameFalse() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"))
          .withMessageParameters(p -> p.showsItemName(false));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, true);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("message prefix is prepended")
    void withPrefix() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"))
          .withMessageParameters(p -> p.messagePrefix("["));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs.get(0)).startsWith("[");
    }

    @Test
    @DisplayName("message postfix is appended")
    void withPostfix() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"))
          .withMessageParameters(p -> p.messagePostfix("]"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs.get(0)).endsWith("]");
    }
  }

  // -------------------------------------------------------------------------
  // getMessageList(Violations, Locale) and getMessageList(Violations, boolean) overloads
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("getMessageList(Violations) 2-arg overloads")
  class MessageListViolationsTwoArgOverloads {

    @Test
    @DisplayName("getMessageList(Violations, Locale): delegates correctly")
    void violationsWithLocale() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH);
      assertThat(msgs).containsExactly("message 1.");
    }

    @Test
    @DisplayName("getMessageList(Violations, boolean): delegates correctly")
    void violationsWithBoolean() {
      Violations v = new Violations().add(new BusinessViolation("MSG1"));
      List<String> msgs = ExceptionUtil.getMessageList(v, false);
      assertThat(msgs).containsExactly("message 1.");
    }
  }

  // -------------------------------------------------------------------------
  // ConstraintViolationExceptionWithParameters as Throwable
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("ConstraintViolationExceptionWithParameters as Throwable")
  class ConstraintViolationExceptionWithParametersAsThrowable {

    private static record NotNullBean(@NotNull @Nullable String value) {}

    @Test
    @DisplayName("getMessageList(Throwable): extracts MessageParameters from WithParameters exception")
    void withParameters_usesMessageParameters() {
      Set<ConstraintViolation<NotNullBean>> cvs = validator.validate(new NotNullBean(null));
      ConstraintViolationExceptionWithParameters ex =
          new ConstraintViolationExceptionWithParameters(cvs, Violations.newMessageParameters());
      List<String> msgs = ExceptionUtil.getMessageList(ex, Locale.ENGLISH, false);
      assertThat(msgs).hasSize(1);
      assertThat(msgs.get(0)).contains("must not be null");
    }
  }

  // -------------------------------------------------------------------------
  // Prefix and postfix for ConstraintViolation messages
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("prefix and postfix on ConstraintViolation messages")
  class ConstraintViolationPrefixPostfix {

    private static record Bean(@NotNull @Nullable String value) {}

    @Test
    @DisplayName("messagePrefix is prepended to constraint violation message")
    void prefix() {
      Violations v = new Violations().validate(new Bean(null))
          .withMessageParameters(p -> p.messagePrefix(">>"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs.get(0)).startsWith(">>");
    }

    @Test
    @DisplayName("messagePostfix is appended to constraint violation message")
    void postfix() {
      Violations v = new Violations().validate(new Bean(null))
          .withMessageParameters(p -> p.messagePostfix("<<"));
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs.get(0)).endsWith("<<");
    }
  }

  // -------------------------------------------------------------------------
  // getMessageList(Set) with empty set
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("getMessageList(Set) edge cases")
  class MessageListSetEdgeCases {

    @Test
    @DisplayName("returns an empty list when constraint violation set is empty")
    void emptySet_returnsEmptyList() {
      assertThat(ExceptionUtil.getMessageList(new HashSet<>(), Locale.ENGLISH, false,
          Violations.newMessageParameters())).isEmpty();
    }

    @Test
    @DisplayName("literal message: {0} is replaced literally, keeping quotes and braces")
    void literalMessageWithItemNamePlaceholder() {
      var set = Validation.buildDefaultValidatorFactory().getValidator()
          .validate(new LiteralMessageBean());
      assertThat(ExceptionUtil.getMessageList(set, Locale.ENGLISH))
          .singleElement().asString().endsWith(" can't be null {x}").doesNotContain("{0}");
    }
  }

  public static class LiteralMessageBean {
    @NotNull(message = "{0} can't be null {x}")
    public @Nullable String value;
  }

  // -------------------------------------------------------------------------
  // BusinessViolation with itemNameKeys
  // -------------------------------------------------------------------------

  @SuppressWarnings("null")
  @Nested
  @DisplayName("BusinessViolation with itemNameKeys")
  class BusinessViolationWithItemNameKeys {

    @Test
    @DisplayName("itemNameKeys are resolved when showsItemNameAsDefault=true")
    void itemNameKeysResolved() {
      BusinessViolation bv = new BusinessViolation(
          new String[]{"singleLayer.field"}, new String[]{}, "MSG1");
      Violations v = new Violations().add(bv);
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, true);
      assertThat(msgs).hasSize(1);
      assertThat(msgs.get(0)).isNotNull();
    }

    @Test
    @DisplayName("{item_name} is resolved and messageArgs[0] is still available via {0}")
    void itemNameDoesNotOverwriteMessageArgZero() {
      BusinessViolation bv = new BusinessViolation(new String[]{"singleLayer.field"},
          new String[]{}, "MSG_WITH_ITEM_NAME_AND_ARG", "argValue");
      Violations v = new Violations().add(bv);
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, true);
      assertThat(msgs).hasSize(1);
      // Before the fix, "{0}" in the template was hijacked by the item name (via
      // namedArgs.put("0", itemName)) before messageArgs were ever applied by MessageFormat,
      // so messageArgs[0] ("argValue") could never appear in the message.
      assertThat(msgs.get(0)).isEqualTo("'test field': argValue");
    }

    @Test
    @DisplayName("{item_name} is resolved even when showsItemNameAsDefault=false")
    void itemNameResolvedWithoutItemNameMode() {
      BusinessViolation bv = new BusinessViolation(new String[]{"singleLayer.field"},
          new String[]{}, "MSG_WITH_ITEM_NAME_AND_ARG", "argValue");
      Violations v = new Violations().add(bv);
      // showsItemNameAsDefault=false: the message is looked up in
      // messages.properties (not messages_with_item_names.properties), but {item_name} in it
      // must still be resolved, mirroring the ConstraintViolation message path where {0} is
      // replaced by the item name regardless of which message file the text came from.
      List<String> msgs = ExceptionUtil.getMessageList(v, Locale.ENGLISH, false);
      assertThat(msgs).hasSize(1);
      assertThat(msgs.get(0)).isEqualTo("'test field': argValue");
    }
  }

  // -------------------------------------------------------------------------
  // Special characters in the values of named placeholders
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("special characters in the values of named placeholders")
  class SpecialCharactersInNamedPlaceholderValues {

    @ItemNameKeyClass("SingleLayer")
    public static class PatternWithBraces {
      @Pattern(regexp = "\\d{3}")
      private String field = "O'Brien {x}";
    }

    @Test
    @DisplayName("ConstraintViolation with item names: ', { and } are displayed as they are")
    void constraintViolationWithItemName() {
      assertThat(ExceptionUtil
          .getMessageList(new Violations().validate(new PatternWithBraces()), Locale.ENGLISH,
              true)
          .get(0)).isEqualTo("'test field' must match \"\\d{3}\". (input: O'Brien {x})");
    }

    @Test
    @DisplayName("BusinessViolation with message args: ' in {item_name} is displayed as it is")
    void businessViolationWithMessageArgs() {
      BusinessViolation bv = new BusinessViolation(new String[] {"singleLayer.field"},
          new String[] {}, "MSG_WITH_ITEM_NAME_AND_ARG", "it's {0}");
      assertThat(ExceptionUtil.getMessageList(new Violations().add(bv), Locale.ENGLISH, true)
          .get(0)).isEqualTo("'test field': it's {0}");
    }
  }

  // -------------------------------------------------------------------------
  // Expression language in re-interpolated messages
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("expression language in messages interpolated again")
  class ExpressionLanguageInReinterpolation {

    @Test
    @DisplayName("${...} in the template of a custom violation is not evaluated")
    void customViolationIsNotEvaluated() {
      // The template contains user input, which Hibernate Validator itself does not evaluate.
      assertThat(ExceptionUtil
          .getMessageList(validator.validate(new UserInputForm("${1+1}", "SECRET")), Locale.ENGLISH)
          .get(0)).isEqualTo("Invalid name: ${1+1}");

      // ${validatedValue} would be the whole bean, including the field not shown on the screen.
      String message = ExceptionUtil.getMessageList(
          validator.validate(new UserInputForm("${validatedValue}", "SECRET")), Locale.ENGLISH)
          .get(0);
      assertThat(message).isEqualTo("Invalid name: ${validatedValue}");
      assertThat(message).doesNotContain("SECRET");
    }

    @Test
    @DisplayName("${...} in the message of a constraint annotation is evaluated as before")
    void constraintMessageIsEvaluated() {
      assertThat(ExceptionUtil
          .getMessageList(validator.validate(new ConstraintMessageForm(null)), Locale.ENGLISH)
          .get(0)).isEqualTo("needs 2 values");
    }

    @UserInputInTemplate(propertyPath = "name")
    public static record UserInputForm(String name, String apiToken) {}

    public static record ConstraintMessageForm(
        @NotNull(message = "needs ${1+1} values") @Nullable String value) {}
  }

  // -------------------------------------------------------------------------
  // Violations not linked to any item
  // -------------------------------------------------------------------------

  @Nested
  @DisplayName("constraint placed at the class of the root bean, not a ClassValidator")
  class ViolationWithoutItems {

    @Test
    @DisplayName("the message is built for the locale without throwing an exception")
    void messageIsBuilt() {
      assertThat(ExceptionUtil
          .getMessageList(validator.validate(new RootConstraintForm("a")), Locale.GERMAN)
          .get(0)).isEqualTo("Das Formular ist falsch.");
    }

    @Test
    @DisplayName("the message without item names is used even when showsItemName is true")
    void messageWithoutItemNamesIsUsed() {
      Violations violations = new Violations().validate(new RootConstraintForm("a"))
          .withMessageParameters(p -> p.showsItemName(true));
      assertThat(ExceptionUtil.getMessageList(violations, Locale.ENGLISH, true).get(0))
          .isEqualTo("The form is invalid.");
    }

    @RootConstraint
    public static record RootConstraintForm(String name) {}
  }

  /** A class-level constraint whose validator is not a ClassValidator. */
  @Target({ElementType.TYPE})
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = {RootConstraintValidator.class})
  public static @interface RootConstraint {
    String message() default "{jp.ecuacion.lib.core.util.ExceptionUtilTest.RootConstraint.message}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  /** The validator of {@link RootConstraint}, which is always invalid. */
  public static class RootConstraintValidator implements ConstraintValidator<RootConstraint, Object> {

    @Override
    public boolean isValid(@Nullable Object value, @Nullable ConstraintValidatorContext context) {
      return false;
    }
  }

  /** A class-level constraint which wrongly adds user input to the message template. */
  @Target({ElementType.TYPE})
  @Retention(RetentionPolicy.RUNTIME)
  @Constraint(validatedBy = {UserInputInTemplateValidator.class})
  public static @interface UserInputInTemplate {
    String[] propertyPath();

    String message() default "invalid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  /** The validator of {@link UserInputInTemplate}. */
  public static class UserInputInTemplateValidator
      extends ClassValidator<UserInputInTemplate, Object> {

    @Override
    public void initialize(@Nullable UserInputInTemplate annotation) {
      Objects.requireNonNull(annotation);
      super.initialize(annotation.message(), annotation.propertyPath());
    }

    @Override
    protected boolean internalIsValid(Object instance, Object[] valuesOfPropertyPaths,
        @Nullable ConstraintValidatorContext context) {
      Objects.requireNonNull(context).disableDefaultConstraintViolation();
      context.buildConstraintViolationWithTemplate("Invalid name: " + valuesOfPropertyPaths[0])
          .addConstraintViolation();
      return false;
    }
  }
}
