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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import javax.tools.Diagnostic;
import org.jspecify.annotations.Nullable;

/**
 * Checks the property paths of constraint annotations at compile time.
 *
 * <p>The attributes of annotations marked with
 *     {@code jp.ecuacion.lib.core.annotation.PropertyPathAttribute}
 *     (like {@code propertyPath} of {@code @LessThan}) are checked.
 *     Each property path is resolved from the class the annotation is placed on
 *     (or the class which declares the element, when it's placed on a method or a field)
 *     in the same way as ecuacion-lib does at runtime:
 *     a field of the name first, and then a getter ({@code getXxx()}, or {@code isXxx()}
 *     returning {@code boolean}), including the inherited ones.
 *     An index or a key (like {@code items[0].name} or {@code map[key].name})
 *     designates an element of an array, an {@code Iterable} or a {@code Map}.</p>
 *
 * <ul>
 * <li>An error is reported when a property is not found.</li>
 * <li>A warning is reported when it cannot be decided at compile time,
 *     since the actual type is known only at runtime: a property not found in an interface,
 *     an abstract class or the bound of a type variable (it may exist in the subclass),
 *     or a type which cannot be resolved (like a raw type).</li>
 * </ul>
 *
 * <p>Annotations inside annotations (like {@code @Condition} in {@code conditions},
 *     or the container of repeated annotations) are also checked.
 *     Empty strings are not checked since they mean that the attribute is not used.</p>
 */
@SupportedAnnotationTypes("*")
public class PropertyPathProcessor extends AbstractProcessor {

  /** Is the name of the annotation which marks the attributes to check. */
  static final String PROPERTY_PATH_ATTRIBUTE =
      "jp.ecuacion.lib.core.annotation.PropertyPathAttribute";

  /** Are the names of the root classes of all the rounds, checked in the last round. */
  private final Set<String> rootTypeNames = new LinkedHashSet<>();

  /**
   * Constructs a new instance.
   */
  public PropertyPathProcessor() {}

  /**
   * Returns the latest supported source version, since this processor uses no features
   *     depending on the version.
   *
   * @return the latest supported source version
   */
  @Override
  public SourceVersion getSupportedSourceVersion() {
    return SourceVersion.latestSupported();
  }

  /**
   * Checks the property paths of the annotations in the root elements.
   *
   * <p>The root classes are only recorded in each round, and checked in the last round.
   *     A property path may be a constant of a class which another processor creates
   *     (like the {@code Fields} class of Lombok's {@code @FieldNameConstants},
   *     or a JPA static metamodel), which cannot be resolved until the class is created.</p>
   *
   * <p>The parameters are {@code @Nullable} to override the unannotated method
   *     without Eclipse null analysis errors. They are never {@code null} at runtime.</p>
   *
   * @param annotations the annotation types requested to be processed, may be {@code null}
   * @param roundEnv the environment for this round, may be {@code null}
   *     (nothing is checked)
   * @return {@code false} so that the annotations are not claimed
   */
  @Override
  public boolean process(@Nullable Set<? extends TypeElement> annotations,
      @Nullable RoundEnvironment roundEnv) {
    if (roundEnv == null) {
      return false;
    }

    for (Element root : roundEnv.getRootElements()) {
      if (root instanceof TypeElement typeElement) {
        rootTypeNames.add(typeElement.getQualifiedName().toString());
      }
    }

    if (roundEnv.processingOver()) {
      for (String name : rootTypeNames) {
        TypeElement typeElement = processingEnv.getElementUtils().getTypeElement(name);
        if (typeElement != null) {
          scan(typeElement);
        }
      }
    }

    return false;
  }

  /** Checks the annotations on the element and its enclosed elements. */
  private void scan(Element element) {
    TypeElement baseType = element instanceof TypeElement te ? te : enclosingType(element);
    if (baseType != null) {
      for (AnnotationMirror annotation : element.getAnnotationMirrors()) {
        checkAnnotation(element, baseType, annotation);
      }
    }

    // Classes, methods, fields and record components in a class.
    if (element instanceof TypeElement) {
      for (Element enclosed : element.getEnclosedElements()) {
        scan(enclosed);
      }
    }
  }

  private static @Nullable TypeElement enclosingType(Element element) {
    Element enclosing = element.getEnclosingElement();
    while (enclosing != null && !(enclosing instanceof TypeElement)) {
      enclosing = enclosing.getEnclosingElement();
    }

    return (TypeElement) enclosing;
  }

  /** Checks the attributes of the annotation, and the annotations inside it. */
  private void checkAnnotation(Element element, TypeElement baseType,
      AnnotationMirror annotation) {
    for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : annotation
        .getElementValues().entrySet()) {
      ExecutableElement attribute = entry.getKey();
      AnnotationValue annotationValue = entry.getValue();
      Object value = annotationValue.getValue();

      if (isPropertyPathAttribute(attribute)) {
        for (String path : toStrings(value)) {
          if (!path.isEmpty()) {
            new PathCheck(element, baseType, annotation, attribute, annotationValue, path).run();
          }
        }

      } else if (value instanceof AnnotationMirror nested) {
        checkAnnotation(element, baseType, nested);

      } else if (value instanceof List<?> list) {
        for (Object item : list) {
          if (item instanceof AnnotationValue av
              && av.getValue() instanceof AnnotationMirror nested) {
            checkAnnotation(element, baseType, nested);
          }
        }
      }
    }
  }

  private static boolean isPropertyPathAttribute(ExecutableElement attribute) {
    return attribute.getAnnotationMirrors().stream().anyMatch(am -> PROPERTY_PATH_ATTRIBUTE
        .equals(((TypeElement) am.getAnnotationType().asElement()).getQualifiedName().toString()));
  }

  private static List<String> toStrings(Object value) {
    List<String> result = new ArrayList<>();
    if (value instanceof String s) {
      result.add(s);

    } else if (value instanceof List<?> list) {
      for (Object item : list) {
        if (item instanceof AnnotationValue av && av.getValue() instanceof String s) {
          result.add(s);
        }
      }
    }

    return result;
  }

  /**
   * Checks one property path.
   */
  private final class PathCheck {

    private final Element element;
    private final TypeElement baseType;
    private final AnnotationMirror annotation;
    private final ExecutableElement attribute;
    private final AnnotationValue annotationValue;
    private final String path;

    private PathCheck(Element element, TypeElement baseType, AnnotationMirror annotation,
        ExecutableElement attribute, AnnotationValue annotationValue, String path) {
      this.element = element;
      this.baseType = baseType;
      this.annotation = annotation;
      this.attribute = attribute;
      this.annotationValue = annotationValue;
      this.path = path;
    }

    private void run() {
      TypeMirror current = baseType.asType();
      // true when the type may differ at runtime (like an interface or a type variable).
      boolean isUncertain = false;

      for (String segment : splitPath(path)) {
        int bracketPos = segment.indexOf('[');
        String name = bracketPos < 0 ? segment : segment.substring(0, bracketPos);
        int bracketCount = bracketPos < 0 ? 0 : countBrackets(segment.substring(bracketPos));
        if (name.isEmpty() || bracketCount < 0) {
          error("\"" + segment + "\" is not a valid node of a property path.");
          return;
        }

        // A type variable or a wildcard is checked with its bound.
        if (current.getKind() == TypeKind.TYPEVAR || current.getKind() == TypeKind.WILDCARD) {
          isUncertain = true;
        }
        TypeMirror resolved = upperBound(current);

        if (!(resolved instanceof DeclaredType declaredType)) {
          if (resolved.getKind().isPrimitive() || resolved.getKind() == TypeKind.ARRAY) {
            error("\"" + name + "\" cannot be obtained from " + resolved + ".");
          } else {
            warning("the type before \"" + name + "\" cannot be decided at compile time.");
          }
          return;
        }

        TypeElement typeElement = (TypeElement) declaredType.asElement();
        if (typeElement.getKind() == ElementKind.INTERFACE
            || typeElement.getModifiers().contains(Modifier.ABSTRACT)) {
          isUncertain = true;
        }

        TypeMirror propertyType = findProperty(declaredType, typeElement, name);
        if (propertyType == null) {
          String message = "no field or getter named \"" + name + "\" is found in "
              + typeElement.getQualifiedName() + ".";
          if (isUncertain) {
            warning(message + " It cannot be checked at compile time since the class may be "
                + "a subclass at runtime.");
          } else {
            error(message);
          }
          return;
        }

        current = propertyType;
        for (int i = 0; i < bracketCount; i++) {
          TypeMirror elementType = elementTypeOf(upperBound(current));
          if (elementType == null) {
            if (upperBound(current) instanceof DeclaredType || current.getKind().isPrimitive()) {
              error("\"" + segment + "\" designates an element, but " + current
                  + " is not an array, an Iterable or a Map.");
            } else {
              warning("the element type of \"" + segment
                  + "\" cannot be decided at compile time.");
            }
            return;
          }
          current = elementType;
        }
      }
    }

    /*
     * Returns the type of the field, or the return type of the getter,
     * as a member of declaredType (with its type arguments), or null if not found.
     *
     * It's searched in the same way as ecuacion-lib does at runtime (ReflectionUtil):
     * the fields declared in the class and its superclasses (including private ones) first,
     * and then the getters declared in them.
     * For an interface, the getters declared in it and its superinterfaces are searched,
     * since they are implemented by the class of the object at runtime.
     */
    private @Nullable TypeMirror findProperty(DeclaredType declaredType,
        TypeElement typeElement, String name) {
      List<TypeElement> hierarchy = hierarchyOf(typeElement);

      for (TypeElement type : hierarchy) {
        for (var field : ElementFilter.fieldsIn(type.getEnclosedElements())) {
          if (field.getSimpleName().contentEquals(name)) {
            return memberType(declaredType, field, field.asType());
          }
        }
      }

      String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
      for (TypeElement type : hierarchy) {
        for (ExecutableElement method : ElementFilter.methodsIn(type.getEnclosedElements())) {
          if (!method.getParameters().isEmpty()
              || method.getModifiers().contains(Modifier.STATIC)) {
            continue;
          }

          String methodName = method.getSimpleName().toString();
          TypeKind returnKind = method.getReturnType().getKind();
          boolean isGetter = (methodName.equals("get" + capitalized) && returnKind != TypeKind.VOID)
              || (methodName.equals("is" + capitalized) && returnKind == TypeKind.BOOLEAN);
          if (isGetter) {
            TypeMirror memberType = memberType(declaredType, method, method.asType());
            return memberType instanceof ExecutableType executableType
                ? executableType.getReturnType()
                : method.getReturnType();
          }
        }
      }

      return null;
    }

    /*
     * Returns the class and its superclasses (except java.lang.Object),
     * or the interface and its superinterfaces.
     */
    private List<TypeElement> hierarchyOf(TypeElement typeElement) {
      List<TypeElement> result = new ArrayList<>();
      List<TypeElement> queue = new ArrayList<>(List.of(typeElement));
      while (!queue.isEmpty()) {
        TypeElement type = queue.remove(0);
        if (result.contains(type) || type.getQualifiedName().contentEquals("java.lang.Object")) {
          continue;
        }
        result.add(type);

        if (type.getSuperclass() instanceof DeclaredType superclass) {
          queue.add((TypeElement) superclass.asElement());
        }
        if (type.getKind() == ElementKind.INTERFACE) {
          for (TypeMirror superinterface : type.getInterfaces()) {
            if (superinterface instanceof DeclaredType declared) {
              queue.add((TypeElement) declared.asElement());
            }
          }
        }
      }
      return result;
    }

    /* Returns the type of the member with the type arguments of declaredType. */
    private TypeMirror memberType(DeclaredType declaredType, Element member,
        TypeMirror fallback) {
      try {
        return processingEnv.getTypeUtils().asMemberOf(declaredType, member);
      } catch (IllegalArgumentException ex) {
        return fallback;
      }
    }

    /*
     * Returns the element type of an array, an Iterable or a Map (its value),
     * or null if it's none of them.
     * For a raw type, whose element type cannot be decided, NoType (TypeKind.NONE) is returned,
     * so that the next node is reported as a warning.
     */
    private @Nullable TypeMirror elementTypeOf(TypeMirror type) {
      if (type instanceof ArrayType arrayType) {
        return arrayType.getComponentType();
      }

      DeclaredType map = findSupertype(type, "java.util.Map");
      if (map != null) {
        return map.getTypeArguments().size() == 2 ? map.getTypeArguments().get(1) : unknownType();
      }

      DeclaredType iterable = findSupertype(type, "java.lang.Iterable");
      if (iterable != null) {
        return iterable.getTypeArguments().size() == 1 ? iterable.getTypeArguments().get(0)
            : unknownType();
      }

      return null;
    }

    private TypeMirror unknownType() {
      return processingEnv.getTypeUtils().getNoType(TypeKind.NONE);
    }

    /* Returns the supertype (with its type arguments) of the name, or null. */
    private @Nullable DeclaredType findSupertype(TypeMirror type, String qualifiedName) {
      if (type instanceof DeclaredType declaredType && ((TypeElement) declaredType.asElement())
          .getQualifiedName().contentEquals(qualifiedName)) {
        return declaredType;
      }

      for (TypeMirror supertype : processingEnv.getTypeUtils().directSupertypes(type)) {
        DeclaredType found = findSupertype(supertype, qualifiedName);
        if (found != null) {
          return found;
        }
      }

      return null;
    }

    private void error(String detail) {
      print(Diagnostic.Kind.ERROR, detail);
    }

    private void warning(String detail) {
      print(Diagnostic.Kind.WARNING, detail);
    }

    private void print(Diagnostic.Kind kind, String detail) {
      String annotationName =
          ((TypeElement) annotation.getAnnotationType().asElement()).getSimpleName().toString();
      String message = "[ecuacion] property path \"" + path + "\" (" + attribute.getSimpleName()
          + " of @" + annotationName + ", relative to " + baseType.getQualifiedName() + "): "
          + detail;
      processingEnv.getMessager().printMessage(kind, message, element, annotation,
          annotationValue);
    }
  }

  /* Returns the upper bound of a type variable or a wildcard, or the type itself. */
  private static TypeMirror upperBound(TypeMirror type) {
    TypeMirror result = type;
    for (int i = 0; i < 10; i++) {
      if (result instanceof TypeVariable typeVariable) {
        result = typeVariable.getUpperBound();
      } else if (result instanceof WildcardType wildcardType
          && wildcardType.getExtendsBound() != null) {
        result = wildcardType.getExtendsBound();
      } else {
        break;
      }
    }

    return result;
  }

  /* Splits a property path by dots outside brackets. */
  static List<String> splitPath(String path) {
    List<String> result = new ArrayList<>();
    int depth = 0;
    int start = 0;
    for (int i = 0; i < path.length(); i++) {
      char c = path.charAt(i);
      if (c == '[') {
        depth++;
      } else if (c == ']') {
        depth--;
      } else if (c == '.' && depth == 0) {
        result.add(path.substring(start, i));
        start = i + 1;
      }
    }
    result.add(path.substring(start));
    return result;
  }

  /* Returns the number of brackets like "[0][key]", or -1 if it's not in that form. */
  static int countBrackets(String brackets) {
    int count = 0;
    int i = 0;
    while (i < brackets.length()) {
      if (brackets.charAt(i) != '[') {
        return -1;
      }
      int closing = brackets.indexOf(']', i);
      if (closing < 0) {
        return -1;
      }
      count++;
      i = closing + 1;
    }
    return count;
  }
}
