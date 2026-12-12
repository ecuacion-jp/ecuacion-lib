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

import jakarta.validation.ConstraintViolation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import jp.ecuacion.lib.core.jakartavalidation.internal.BeanRootedConstraintViolation;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Provides utility methods for {@link ConstraintViolation}.
 */
public final class ConstraintViolationUtil {

  private ConstraintViolationUtil() {}

  /**
   * Converts a violation of method or constructor validation
   *     ({@code jakarta.validation.executable.ExecutableValidator},
   *     used by method validation like Spring's {@code @Validated})
   *     to the form of a violation of bean validation.
   *
   * <p>The root bean of a violation of method validation is the object the method belongs to,
   *     and its property path starts with the method and the parameter (or the return value),
   *     like {@code register.form.checkIn}. ecuacion-lib resolves the items of a violation
   *     from its root bean and property path, so such a violation is converted as follows.
   *     {@link ExceptionUtil} converts violations by this method,
   *     so you don't need to call it before passing violations to {@link ExceptionUtil}.</p>
   *
   * <ul>
   * <li>A violation in a bean of a parameter or the return value (validated by {@code @Valid}):
   *     the bean (or the element of a container like {@code List<@Valid Form>})
   *     is the root bean, and the property path is relative to it (like {@code checkIn}).</li>
   * <li>A violation of a constraint placed at a parameter itself
   *     (like {@code @NotBlank String note}): the object the method belongs to
   *     is the root bean, and the property path is the name of the parameter
   *     (like {@code note}), so the {@code itemNameKey} is like {@code bookingService.note}.
   *     The name of the parameter is like {@code arg1} unless the class is compiled
   *     with {@code -parameters}.</li>
   * <li>The others (like a constraint placed at the return value itself,
   *     a cross-parameter constraint, an element of a container of values
   *     like {@code List<@NotBlank String>} or a parameter of a constructor)
   *     : the property path is empty, that is, the violation is not linked to any item.</li>
   * </ul>
   *
   * @param cv the violation
   * @return the converted violation, or {@code cv} itself when it's not a violation of
   *     method or constructor validation
   */
  public static ConstraintViolation<?> toBeanViolation(ConstraintViolation<?> cv) {
    return BeanRootedConstraintViolation.of(cv);
  }

  /**
   * Returns the violations sorted in the order of the declarations of the fields
   *     they are linked to.
   *
   * <p>Jakarta Validation returns violations in a {@code Set} whose order is not decided
   *     (Hibernate Validator uses a {@code HashSet}), so the order may change with the input
   *     values or the locale of the messages. This method sorts them so that they follow
   *     the order of the fields on the screen in most cases.
   *     {@link ExceptionUtil} sorts violations by this method before building messages,
   *     so you don't need to call it before passing violations to {@link ExceptionUtil}.</p>
   *
   * <ul>
   * <li>The fields a violation is linked to are obtained by
   *     {@link ItemUtil#getItemPropertyPaths(ConstraintViolation)}
   *     after {@link #toBeanViolation(ConstraintViolation)}.
   *     So a violation of a class-level validator like {@code @LessThan} is placed at
   *     the field designated by {@code propertyPath}, and one linked to more than one field
   *     (like {@code @AnyNotEmpty}) at the first of them.</li>
   * <li>The property path of a field (like {@code address.zipCode} or {@code rooms[0].type})
   *     is compared level by level: a property by the order of the declarations of the fields
   *     in the class of the value at that level (the fields of superclasses first),
   *     an element of a list or an array by its index, and an element of a map by its key
   *     as a string. A property without a field (only with a getter) comes after the fields
   *     at that level, and the levels after it are not distinguished.
   *     The path is followed by reading the values of the fields: no getter is called,
   *     since a getter may have side effects (like lazy loading of a JPA entity).</li>
   * <li>Violations not linked to any field, and those whose position cannot be decided
   *     (like an exception while following the path), come last.
   *     Sorting never drops a violation.</li>
   * <li>Violations at the same position (including those placed last) are sorted by
   *     the property paths of the fields and then by the message templates,
   *     so the violations of the same field are always next to each other
   *     and the order is the same every time.</li>
   * <li>Violations of different root beans (like those of two objects validated
   *     one after another) are not mixed: they are grouped by the root bean,
   *     in the order the root beans first appear, and sorted in each group.</li>
   * </ul>
   *
   * <p>The order of the fields is obtained by {@link Class#getDeclaredFields()}, which returns
   *     them in the order of the declarations in the major JVMs, though the Java specification
   *     does not guarantee it.</p>
   *
   * @param <T> the type of the violations
   * @param violations the violations
   * @return a new list of the violations, sorted
   */
  public static <T extends ConstraintViolation<?>> List<T> sortByDeclarationOrder(
      Collection<T> violations) {
    IdentityHashMap<Object, Integer> groups = new IdentityHashMap<>();
    // Shared in this sort, so that the elements of a collection are not searched
    // from the beginning for each violation.
    DeclarationOrderKey.ElementLookup lookup = new DeclarationOrderKey.ElementLookup();
    List<SortEntry<T>> entries = new ArrayList<>();
    for (T violation : violations) {
      entries.add(SortEntry.of(violation, groups, lookup));
    }
    entries.sort(SortEntry.COMPARATOR);
    return entries.stream().map(SortEntry::violation).toList();
  }

  /**
   * Is a violation with what is needed to sort it.
   *
   * @param violation the violation
   * @param group the order in which the root bean of the violation first appears
   * @param key the key of the first field, or {@code null} when it's not linked to any field
   *     or the key cannot be created
   * @param fields the fields the violation is linked to, joined with commas
   */
  record SortEntry<T extends ConstraintViolation<?>>(T violation, int group,
      @Nullable DeclarationOrderKey key, String fields) {

    /**
     * Sorts by the root bean, the key (the violations without keys last),
     *     then by the fields and the message template.
     */
    static final Comparator<SortEntry<?>> COMPARATOR = Comparator
        .<SortEntry<?>>comparingInt(SortEntry::group)
        .thenComparing(SortEntry::key, Comparator.nullsLast(Comparator.naturalOrder()))
        .thenComparing(SortEntry::fields)
        .thenComparing(entry -> String.valueOf(entry.violation().getMessageTemplate()));

    static <T extends ConstraintViolation<?>> SortEntry<T> of(T violation,
        IdentityHashMap<Object, Integer> groups, DeclarationOrderKey.ElementLookup lookup) {
      ConstraintViolation<?> bean;
      List<@NonNull String> fields;
      try {
        bean = toBeanViolation(violation);
        fields = Arrays.asList(ItemUtil.getItemPropertyPaths(bean));
      } catch (RuntimeException ex) {
        // Sorting never prevents the messages from being built.
        return new SortEntry<>(violation, group(groups, violation.getRootBean()), null, "");
      }

      Object rootBean = bean.getRootBean();
      @Nullable
      DeclarationOrderKey key = fields.stream()
          .map(field -> DeclarationOrderKey.ofOrNull(rootBean, field, lookup))
          .filter(Objects::nonNull).map(Objects::requireNonNull)
          .min(Comparator.naturalOrder()).orElse(null);
      return new SortEntry<>(violation, group(groups, rootBean), key, String.join(",", fields));
    }

    private static int group(IdentityHashMap<Object, Integer> groups, @Nullable Object rootBean) {
      // A violation without a root bean is put in the group of the root bean "null".
      Object groupKey = rootBean == null ? groups : rootBean;
      return Objects.requireNonNull(groups.computeIfAbsent(groupKey, k -> groups.size()));
    }
  }
}
