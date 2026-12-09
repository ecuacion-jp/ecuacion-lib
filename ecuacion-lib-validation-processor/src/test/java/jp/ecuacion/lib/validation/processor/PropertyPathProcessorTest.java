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
package jp.ecuacion.lib.validation.processor;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests for {@link PropertyPathProcessor}. */
@DisplayName("PropertyPathProcessor")
class PropertyPathProcessorTest {

  /** Is the result of a compilation: the messages of errors and warnings by the processor. */
  private record Result(List<String> errors, List<String> warnings) {
  }

  private static final String IMPORTS = """
      package sample;
      import java.util.*;
      import jp.ecuacion.lib.core.annotation.PropertyPathAttribute;
      import jp.ecuacion.lib.validation.constraints.*;
      import jp.ecuacion.lib.validation.constraints.enums.*;
      """;

  /** Returns a new temporary directory for the sources created by processors. */
  private static String generatedSourceDir() {
    try {
      return Files.createTempDirectory("processor-test").toString();
    } catch (IOException ex) {
      throw new UncheckedIOException(ex);
    }
  }

  /** Compiles the source of the class {@code sample.Sample} with the processor. */
  private static Result compile(String body) {
    return compile(body, List.of());
  }

  /**
   * Compiles the source of the class {@code sample.Sample} with the processor
   *     and other processors.
   */
  private static Result compile(String body, List<Processor> otherProcessors) {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    JavaFileObject source = new SimpleJavaFileObject(
        URI.create("string:///sample/Sample.java"), JavaFileObject.Kind.SOURCE) {
      @Override
      public CharSequence getCharContent(boolean ignoreEncodingErrors) {
        return IMPORTS + body;
      }
    };

    JavaCompiler.CompilationTask task = compiler.getTask(null, null, diagnostics,
        List.of("-proc:only", "-s", generatedSourceDir(), "-classpath",
            Objects.requireNonNull(System.getProperty("java.class.path"))),
        null,
        List.of(source));
    List<Processor> processors = new ArrayList<>(otherProcessors);
    processors.add(new PropertyPathProcessor());
    task.setProcessors(processors);
    task.call();

    List<Diagnostic<? extends JavaFileObject>> list = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getMessage(Locale.ENGLISH).contains("[ecuacion]")).toList();
    return new Result(
        list.stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
            .map(d -> d.getMessage(Locale.ENGLISH)).toList(),
        list.stream().filter(d -> d.getKind() == Diagnostic.Kind.WARNING)
            .map(d -> d.getMessage(Locale.ENGLISH)).toList());
  }

  @Nested
  @DisplayName("valid property paths: no errors and no warnings")
  class Valid {

    @Test
    @DisplayName("field, getter, boolean getter, record component and private field in parent")
    void fieldsAndGetters() {
      Result result = compile("""
          class Parent { private String parentField; }
          @LessThan(propertyPath = "start", baselinePropertyPath = "end")
          @AnyNotNull(propertyPath = {"onlyGetter", "flag", "parentField"})
          class Sample extends Parent {
            String start; String end;
            public String getOnlyGetter() { return ""; }
            public boolean isFlag() { return true; }
          }
          @NotEmptyWhen(propertyPath = "a", conditionPropertyPath = "b",
              conditionValueBoolean = true)
          record Rec(String a, boolean b) {}
          """);

      assertThat(result.errors()).isEmpty();
      assertThat(result.warnings()).isEmpty();
    }

    @Test
    @DisplayName("nested path, element of List / Map / array and type arguments")
    void nestedAndElements() {
      Result result = compile("""
          class Dept { String name; }
          class Holder<T> { T value; }
          @AnyNotNull(propertyPath = {"dept.name", "depts[0].name", "deptMap[key].name",
              "deptArray[0].name", "holder.value.name"})
          class Sample {
            Dept dept; List<Dept> depts; Map<String, Dept> deptMap; Dept[] deptArray;
            Holder<Dept> holder;
          }
          """);

      assertThat(result.errors()).isEmpty();
      assertThat(result.warnings()).isEmpty();
    }

    @Test
    @DisplayName("empty string (not used) is not checked")
    void emptyString() {
      Result result = compile("""
          @NotEmptyWhen(propertyPath = "a", conditionPropertyPath = "b",
              conditionValueBoolean = true, conditionValuePropertyPath = "")
          class Sample { String a; boolean b; }
          """);

      assertThat(result.errors()).isEmpty();
    }
  }

  @Nested
  @DisplayName("property paths not found: errors")
  class NotFound {

    @Test
    @DisplayName("typo in propertyPath of a class-level annotation")
    void typo() {
      Result result = compile("""
          @LessThan(propertyPath = "strat", baselinePropertyPath = "end")
          class Sample { String start; String end; }
          """);

      assertThat(result.errors()).singleElement().asString()
          .contains("\"strat\"", "propertyPath of @LessThan", "sample.Sample");
    }

    @Test
    @DisplayName("each element of String[] and each annotation repeated are checked")
    void arrayAndRepeated() {
      Result result = compile("""
          @LessThan(propertyPath = {"a", "x"}, baselinePropertyPath = "b")
          @LessThan(propertyPath = "a", baselinePropertyPath = "y")
          class Sample { String a; String b; }
          """);

      assertThat(result.errors()).hasSize(2);
      assertThat(String.join("\n", result.errors())).contains("\"x\"", "\"y\"");
    }

    @Test
    @DisplayName("@Condition in conditions is checked")
    void condition() {
      Result result = compile("""
          @NotEmptyWhen(propertyPath = "a", conditions = {
              @Condition(propertyPath = "b", operator = ConditionOperator.EQUAL_TO,
                  valueBoolean = true),
              @Condition(propertyPath = "c", operator = ConditionOperator.EQUAL_TO,
                  valueBoolean = true)})
          class Sample { String a; boolean b; }
          """);

      assertThat(result.errors()).singleElement().asString()
          .contains("\"c\"", "propertyPath of @Condition");
    }

    @Test
    @DisplayName("nested path, element and a property of a primitive")
    void nested() {
      Result result = compile("""
          class Dept { String name; }
          @AnyNotNull(propertyPath = {"dept.nmae", "depts[0].nmae", "dept[0].name", "age.x"})
          class Sample { Dept dept; List<Dept> depts; int age; }
          """);

      assertThat(result.errors()).hasSize(4);
    }

    @Test
    @DisplayName("annotation placed on a method: relative to the declaring class")
    void onMethod() {
      Result result = compile("""
          class Sample {
            String a;
            @AssertTrueWithPropertyPath(propertyPath = "b")
            public boolean isValid() { return true; }
          }
          """);

      assertThat(result.errors()).singleElement().asString().contains("\"b\"");
    }

    @Test
    @DisplayName("your own constraint annotation with @PropertyPathAttribute")
    void ownAnnotation() {
      Result result = compile("""
          @interface MyConstraint {
            @PropertyPathAttribute
            String target();
            String notPath() default "";
          }
          @MyConstraint(target = "x", notPath = "y")
          class Sample { String a; }
          """);

      assertThat(result.errors()).singleElement().asString().contains("\"x\"");
    }
  }

  @Nested
  @DisplayName("types decided only at runtime: warnings")
  class Uncertain {

    @Test
    @DisplayName("not found in an interface, an abstract class or a type variable bound")
    void interfaceAbstractAndTypeVariable() {
      Result result = compile("""
          interface Named { String getName(); }
          abstract class Base { }
          @AnyNotNull(propertyPath = {"named.name", "named.code", "base.code", "value.code"})
          class Sample<T extends Named> { Named named; Base base; T value; }
          """);

      assertThat(result.errors()).isEmpty();
      assertThat(result.warnings()).hasSize(3);
    }

    @Test
    @DisplayName("raw type: the element type cannot be decided")
    void rawType() {
      Result result = compile("""
          @AnyNotNull(propertyPath = "list[0].name")
          class Sample { @SuppressWarnings("rawtypes") List list; }
          """);

      assertThat(result.errors()).isEmpty();
      assertThat(result.warnings()).hasSize(1);
    }
  }

  /**
   * Creates the class {@code sample.Names} with constants of field names in the first round,
   *     like Lombok's {@code @FieldNameConstants} or a JPA static metamodel.
   */
  @SupportedAnnotationTypes("*")
  private static class NamesGenerator extends AbstractProcessor {

    private boolean isGenerated;

    @Override
    public SourceVersion getSupportedSourceVersion() {
      return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(@Nullable Set<? extends TypeElement> annotations,
        @Nullable RoundEnvironment roundEnv) {
      if (isGenerated) {
        return false;
      }

      isGenerated = true;
      try (Writer writer = processingEnv.getFiler().createSourceFile("sample.Names").openWriter()) {
        writer.write("""
            package sample;
            public class Names {
              public static final String A = "a";
              public static final String DEPT = "dept";
              public static final String NAME = "name";
              public static final String TYPO = "typo";
            }
            """);
      } catch (IOException ex) {
        throw new UncheckedIOException(ex);
      }

      return false;
    }
  }

  @Nested
  @DisplayName("constants of a class created by another processor")
  class GeneratedConstants {

    @Test
    @DisplayName("valid property paths: no errors")
    void valid() {
      Result result = compile("""
          class Dept { String name; }
          @AnyNotNull(propertyPath = {Names.A, Names.DEPT + "." + Names.NAME})
          class Sample { String a; Dept dept; }
          """, List.of(new NamesGenerator()));

      assertThat(result.errors()).isEmpty();
      assertThat(result.warnings()).isEmpty();
    }

    @Test
    @DisplayName("property path not found: one error with the resolved value")
    void notFound() {
      Result result = compile("""
          @AnyNotNull(propertyPath = {Names.A, Names.TYPO})
          class Sample { String a; }
          """, List.of(new NamesGenerator()));

      assertThat(result.errors()).hasSize(1);
      assertThat(result.errors().get(0)).contains("\"typo\"");
    }
  }

  @Test
  @DisplayName("splitPath and countBrackets")
  void parsing() {
    assertThat(PropertyPathProcessor.splitPath("a.b[x.y].c")).containsExactly("a", "b[x.y]", "c");
    assertThat(PropertyPathProcessor.countBrackets("[0][key]")).isEqualTo(2);
    assertThat(PropertyPathProcessor.countBrackets("[0")).isEqualTo(-1);
  }
}
