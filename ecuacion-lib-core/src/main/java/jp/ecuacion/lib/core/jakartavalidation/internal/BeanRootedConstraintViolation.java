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
package jp.ecuacion.lib.core.jakartavalidation.internal;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.validation.ValidationException;
import jakarta.validation.metadata.ConstraintDescriptor;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * Provides a violation of method or constructor validation converted to the form of a violation
 *     of bean validation. This is an internal class.
 *
 * <p>In method validation ({@code ExecutableValidator}), the root bean of a violation is
 *     the object the method belongs to, and its property path starts with the method
 *     and the parameter (or the return value), like {@code register.form.checkIn}.
 *     ecuacion-lib resolves the items of a violation by walking its property path from
 *     its root bean, so the violation is converted as follows.</p>
 *
 * <ul>
 * <li>A violation in a bean of a parameter or the return value
 *     (validated by {@code @Valid}): the bean is the root bean,
 *     and the property path is relative to it (like {@code checkIn}).
 *     When the bean is an element of a container (like {@code List<@Valid Form>}),
 *     the element is the root bean.</li>
 * <li>A violation of a constraint placed at a parameter itself (like {@code @NotBlank String note})
 *     : the object the method belongs to is the root bean, and the property path is the name
 *     of the parameter (like {@code note}). So the {@code itemNameKey} is like
 *     {@code bookingService.note}.</li>
 * <li>The others (like a constraint placed at the return value itself, a cross-parameter
 *     constraint, an element of a container of values like {@code List<@NotBlank String>}
 *     or a parameter of a constructor): the property path is empty,
 *     that is, the violation is not linked to any item.</li>
 * </ul>
 *
 * <p>The others than the root bean and the property path are the same as the original violation.
 *     {@code getExecutableParameters()} and {@code getExecutableReturnValue()} return {@code null}
 *     as a violation of bean validation does.</p>
 */
public final class BeanRootedConstraintViolation implements ConstraintViolation<Object> {

  private final ConstraintViolation<?> violation;
  private final Object rootBean;
  private final Path propertyPath;

  private BeanRootedConstraintViolation(ConstraintViolation<?> violation, Object rootBean,
      Path propertyPath) {
    this.violation = violation;
    this.rootBean = rootBean;
    this.propertyPath = propertyPath;
  }

  /**
   * Converts a violation of method or constructor validation to the form of a violation
   *     of bean validation.
   *
   * @param cv the violation
   * @return the converted violation, or {@code cv} itself when it is not a violation of
   *     method or constructor validation
   */
  public static ConstraintViolation<?> of(ConstraintViolation<?> cv) {
    List<Path.Node> nodes = new ArrayList<>();
    cv.getPropertyPath().forEach(nodes::add);

    if (nodes.size() < 2 || (nodes.get(0).getKind() != ElementKind.METHOD
        && nodes.get(0).getKind() != ElementKind.CONSTRUCTOR)) {
      return cv;
    }

    Path.Node executableNode = nodes.get(1);
    List<Path.Node> restNodes = nodes.subList(2, nodes.size());

    // The value of the parameter or the return value.
    Object value;
    if (executableNode.getKind() == ElementKind.PARAMETER) {
      // The node of a parameter implements Path.ParameterNode in Hibernate Validator.
      // instanceof is used instead of Path.Node#as, whose return type (a type variable)
      // is not annotated for null analysis.
      if (!(executableNode instanceof Path.ParameterNode parameterNode)) {
        return notLinkedToItems(cv);
      }

      Object[] params = Objects.requireNonNull(cv.getExecutableParameters());
      value = params[parameterNode.getParameterIndex()];

    } else if (executableNode.getKind() == ElementKind.RETURN_VALUE) {
      value = cv.getExecutableReturnValue();

    } else {
      // Like a cross-parameter constraint.
      return notLinkedToItems(cv);
    }

    // In a bean of the parameter or the return value.
    if (!restNodes.isEmpty() && (restNodes.get(0).getKind() == ElementKind.BEAN
        || restNodes.get(0).getKind() == ElementKind.PROPERTY)) {
      Path.Node firstNode = restNodes.get(0);
      Object bean = firstNode.isInIterable() ? getElement(value, firstNode) : value;
      if (bean != null) {
        String relativePath = getRelativePath(cv, nodes, firstNode.isInIterable());
        if (relativePath != null) {
          return new BeanRootedConstraintViolation(cv, bean,
              new RelativePath(restNodes, relativePath));
        }
      }
    }

    // A constraint placed at the parameter itself.
    // The parameter of a constructor is not linked to items
    // since there's no object the constructor belongs to.
    if (restNodes.isEmpty() && executableNode.getKind() == ElementKind.PARAMETER
        && cv.getRootBean() != null) {
      return new BeanRootedConstraintViolation(cv, cv.getRootBean(),
          new RelativePath(List.of(executableNode),
              Objects.requireNonNull(executableNode.getName())));
    }

    return notLinkedToItems(cv);
  }

  /*
   * Returns the violation not linked to any item.
   * The root bean is the object the method belongs to, or the created object
   * for the return value of a constructor. When it's null (the parameters of a constructor),
   * the array of the parameters is used, which is not used to resolve items
   * since the property path is empty.
   */
  private static ConstraintViolation<?> notLinkedToItems(ConstraintViolation<?> cv) {
    Object rootBean = cv.getRootBean() != null ? cv.getRootBean()
        : Objects.requireNonNullElse(cv.getExecutableParameters(), new Object[0]);
    return new BeanRootedConstraintViolation(cv, rootBean, new RelativePath(List.of(), ""));
  }

  /*
   * Returns the element of the container value designated by the index or the key of node,
   * or null when it cannot be obtained.
   */
  private static @Nullable Object getElement(@Nullable Object container, Path.Node node) {
    Integer index = node.getIndex();
    Object key = node.getKey();

    if (container instanceof Map<?, ?> map && key != null) {
      return map.get(key);

    } else if (index != null && container != null && container.getClass().isArray()) {
      return index < Array.getLength(container) ? Array.get(container, index) : null;

    } else if (index != null && container instanceof List<?> list) {
      return index < list.size() ? list.get(index) : null;

    } else if (index != null && container instanceof Iterable<?> iterable) {
      int i = 0;
      for (Object element : iterable) {
        if (i++ == index) {
          return element;
        }
      }
    }

    return null;
  }

  /*
   * Returns the property path string relative to the bean, like "checkIn" for
   * "register.form.checkIn" or "register.forms[0].checkIn",
   * in the same format as Hibernate Validator, or null when it cannot be obtained.
   */
  private static @Nullable String getRelativePath(ConstraintViolation<?> cv,
      List<Path.Node> nodes, boolean isInIterable) {
    String prefix = nodes.get(0).getName() + "." + nodes.get(1).getName();
    String path = cv.getPropertyPath().toString();
    if (!path.startsWith(prefix)) {
      return null;
    }

    String relativePath = path.substring(prefix.length());
    if (isInIterable) {
      int closingBracketPos = relativePath.indexOf(']');
      if (!relativePath.startsWith("[") || closingBracketPos < 0) {
        return null;
      }

      relativePath = relativePath.substring(closingBracketPos + 1);
    }

    return relativePath.startsWith(".") ? relativePath.substring(1) : relativePath;
  }

  @Override
  public String getMessage() {
    return violation.getMessage();
  }

  @Override
  public String getMessageTemplate() {
    return violation.getMessageTemplate();
  }

  @Override
  public Object getRootBean() {
    return rootBean;
  }

  @SuppressWarnings("unchecked")
  @Override
  public Class<Object> getRootBeanClass() {
    return (Class<Object>) rootBean.getClass();
  }

  @Override
  public @Nullable Object getLeafBean() {
    return violation.getLeafBean();
  }

  @Override
  public Object @Nullable [] getExecutableParameters() {
    return null;
  }

  @Override
  public @Nullable Object getExecutableReturnValue() {
    return null;
  }

  @Override
  public Path getPropertyPath() {
    return propertyPath;
  }

  @Override
  public @Nullable Object getInvalidValue() {
    return violation.getInvalidValue();
  }

  @Override
  public ConstraintDescriptor<?> getConstraintDescriptor() {
    return violation.getConstraintDescriptor();
  }

  /*
   * The parameter is @Nullable to override the unannotated method
   * without Eclipse null analysis errors.
   */
  @Override
  public <U> U unwrap(@Nullable Class<U> type) {
    if (type == null) {
      // Jakarta Validation spec (ConstraintViolation#unwrap) requires ValidationException
      // when the type is not supported.
      throw new ValidationException("Unwrapping to null is not supported.");
    }

    return type.isInstance(this) ? type.cast(this) : violation.unwrap(type);
  }

  /** Is a property path relative to the bean. */
  private static final class RelativePath implements Path {

    private final List<Path.Node> nodes;
    private final String string;

    private RelativePath(List<Path.Node> nodes, String string) {
      this.nodes = List.copyOf(nodes);
      this.string = string;
    }

    @Override
    public Iterator<Path.Node> iterator() {
      return nodes.iterator();
    }

    @Override
    public String toString() {
      return string;
    }
  }
}
