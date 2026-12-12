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

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Is the key to sort violations in the order of the declarations of the fields
 * (see {@link ConstraintViolationUtil#sortByDeclarationOrder(java.util.Collection)}).
 *
 * <p>A property path is converted to a list of tokens, one or two for each level:
 *     the position of the property among the fields of the class of the value at that level
 *     ({@link Integer#MAX_VALUE} when it's not a field), followed by the index ({@link Integer})
 *     or the key ({@link String}) when the level has {@code [...]}.
 *     The keys are compared token by token; an {@link Integer} comes before a {@link String},
 *     and a key which is a prefix of another comes first.</p>
 *
 * <p>The path is followed only through fields: the value of a field is read
 *     to obtain the class of the next level, and no getter is called,
 *     since a getter may have side effects (like lazy loading of a JPA entity).
 *     The value of the last level is not read.
 *     A level which is not a field (like a getter-only property) gets
 *     {@link Integer#MAX_VALUE} for itself and the levels after it.</p>
 */
final class DeclarationOrderKey implements Comparable<DeclarationOrderKey> {

  /**
   * Caches the names of the instance fields of each class.
   *
   * <p>{@code ClassValue} is used instead of a static {@code Map} keyed by {@code Class},
   *     so that the cache does not keep the classes of an application (and its class loader)
   *     after the application is undeployed.</p>
   */
  private static final ClassValue<List<@NonNull String>> FIELD_NAMES = new ClassValue<>() {
    @Override
    protected List<@NonNull String> computeValue(@Nullable Class<?> cls) {
      List<Class<?>> hierarchy = new ArrayList<>();
      for (Class<?> h = cls; h != null && h != Object.class; h = h.getSuperclass()) {
        hierarchy.add(h);
      }
      Collections.reverse(hierarchy);

      List<@NonNull String> names = new ArrayList<>();
      for (Class<?> h : hierarchy) {
        for (Field field : h.getDeclaredFields()) {
          if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
            names.add(field.getName());
          }
        }
      }
      return List.copyOf(names);
    }
  };

  private final List<@NonNull Object> tokens;

  private DeclarationOrderKey(List<@NonNull Object> tokens) {
    this.tokens = tokens;
  }

  /**
   * Creates the key of a property path, or returns {@code null} if it cannot be created.
   *
   * <p>Sorting must never prevent the messages from being built, so any failure
   *     (like an exception thrown by {@code toString()} of a key of a map in the application,
   *     or a class which cannot be loaded) results in {@code null}, which places the violation
   *     after the others.</p>
   *
   * @param rootBean the bean the property path starts from
   * @param propertyPath the property path like {@code address.zipCode} or {@code rooms[0].type}
   * @return the key, or {@code null}
   */
  static @Nullable DeclarationOrderKey ofOrNull(Object rootBean, String propertyPath) {
    return ofOrNull(rootBean, propertyPath, new ElementLookup());
  }

  /**
   * Creates the key of a property path in the same way as
   *     {@link #ofOrNull(Object, String)}, sharing {@code lookup} among the keys
   *     created in a sort.
   *
   * @param rootBean the bean the property path starts from
   * @param propertyPath the property path
   * @param lookup the lookup of the elements of collections, shared in a sort
   * @return the key, or {@code null}
   */
  static @Nullable DeclarationOrderKey ofOrNull(Object rootBean, String propertyPath,
      ElementLookup lookup) {
    try {
      return of(rootBean, propertyPath, lookup);
    } catch (RuntimeException | LinkageError ex) {
      return null;
    }
  }

  private static DeclarationOrderKey of(Object rootBean, String propertyPath,
      ElementLookup lookup) {
    List<@NonNull Object> tokens = new ArrayList<>();
    List<Segment> segments = Segment.parse(propertyPath);
    @Nullable Object current = rootBean;
    for (int s = 0; s < segments.size(); s++) {
      Segment segment = segments.get(s);
      // The value is needed only to obtain the class of the next level.
      boolean isLast = s == segments.size() - 1;
      @Nullable Object next = null;
      if (current == null) {
        tokens.add(Integer.MAX_VALUE);
      } else {
        int position =
            Objects.requireNonNull(FIELD_NAMES.get(current.getClass())).indexOf(segment.name());
        tokens.add(position < 0 ? Integer.MAX_VALUE : position);
        if (!isLast && position >= 0) {
          next = getFieldValue(current, segment.name());
        }
      }

      String index = segment.index();
      if (index != null) {
        if (index.matches("\\d{1,9}")) {
          int i = Integer.parseInt(index);
          tokens.add(i);
          next = isLast ? null : lookup.element(next, i);
        } else {
          tokens.add(index);
          next = isLast ? null : lookup.mapValue(next, index);
        }
      }
      current = next;
    }
    return new DeclarationOrderKey(List.copyOf(tokens));
  }

  /*
   * Returns the value of a field. The caller has checked that the field exists,
   * so ReflectionUtil#getBeanProperty, which looks for a field before a getter,
   * reads the field and never calls a getter.
   */
  private static @Nullable Object getFieldValue(Object bean, String fieldName) {
    try {
      return ReflectionUtil.getBeanProperty(bean.getClass(), fieldName).getValue(bean);
    } catch (RuntimeException ex) {
      // The order is decided as far as the path can be followed.
      return null;
    }
  }

  /**
   * Looks up the elements of collections, used during a sort.
   *
   * <p>An element of a {@code Map} is found by the string of its key
   *     ({@code String.valueOf(key)}, as in a property path),
   *     and an element of an {@code Iterable} which is not a {@code List} by its position.
   *     Both need to go through the collection, so an index of each collection
   *     (identified by its identity) is created the first time and reused,
   *     so that a sort of violations of many elements of a collection
   *     takes time in proportion to the number of the elements, not its square.</p>
   *
   * <p>It's not thread-safe, and is created for each sort.</p>
   */
  static final class ElementLookup {

    private final IdentityHashMap<Object, Map<String, @Nullable Object>> mapIndexes =
        new IdentityHashMap<>();
    private final IdentityHashMap<Object, List<@Nullable Object>> iterableIndexes =
        new IdentityHashMap<>();

    @Nullable
    Object element(@Nullable Object container, int index) {
      if (container instanceof List<?> list) {
        return index < list.size() ? list.get(index) : null;
      }
      if (container != null && container.getClass().isArray()) {
        return index < Array.getLength(container) ? Array.get(container, index) : null;
      }
      if (container instanceof Iterable<?> iterable) {
        List<@Nullable Object> elements = Objects.requireNonNull(
            iterableIndexes.computeIfAbsent(iterable, k -> toList(iterable)));
        return index < elements.size() ? elements.get(index) : null;
      }
      return null;
    }

    @Nullable
    Object mapValue(@Nullable Object container, String key) {
      if (container instanceof Map<?, ?> map) {
        Map<String, @Nullable Object> index =
            Objects.requireNonNull(mapIndexes.computeIfAbsent(map, k -> toIndex(map)));
        return index.get(key);
      }
      return null;
    }

    private static List<@Nullable Object> toList(Iterable<?> iterable) {
      List<@Nullable Object> list = new ArrayList<>();
      iterable.forEach(list::add);
      return list;
    }

    private static Map<String, @Nullable Object> toIndex(Map<?, ?> map) {
      Map<String, @Nullable Object> rtn = new HashMap<>();
      // The first entry is used when the strings of keys are the same.
      for (Map.Entry<?, ?> entry : map.entrySet()) {
        rtn.putIfAbsent(String.valueOf(entry.getKey()), entry.getValue());
      }
      return rtn;
    }
  }

  @Override
  public int compareTo(DeclarationOrderKey other) {
    int size = Math.min(tokens.size(), other.tokens.size());
    for (int i = 0; i < size; i++) {
      int result = compareTokens(tokens.get(i), other.tokens.get(i));
      if (result != 0) {
        return result;
      }
    }
    return Integer.compare(tokens.size(), other.tokens.size());
  }

  private static int compareTokens(Object token1, Object token2) {
    if (token1 instanceof Integer i1 && token2 instanceof Integer i2) {
      return Integer.compare(i1, i2);
    }
    if (token1 instanceof String s1 && token2 instanceof String s2) {
      return s1.compareTo(s2);
    }
    return token1 instanceof Integer ? -1 : 1;
  }

  @Override
  public boolean equals(@Nullable Object obj) {
    return obj instanceof DeclarationOrderKey other && tokens.equals(other.tokens);
  }

  @Override
  public int hashCode() {
    return tokens.hashCode();
  }

  @Override
  public String toString() {
    return tokens.toString();
  }

  /** Is a level of a property path, like {@code rooms[0]} ({@code name} and {@code index}). */
  private record Segment(String name, @Nullable String index) {

    private static List<Segment> parse(String propertyPath) {
      List<Segment> segments = new ArrayList<>();
      int i = 0;
      while (i < propertyPath.length()) {
        int end = i;
        while (end < propertyPath.length() && propertyPath.charAt(end) != '.'
            && propertyPath.charAt(end) != '[') {
          end++;
        }
        String name = propertyPath.substring(i, end);
        String index = null;
        if (end < propertyPath.length() && propertyPath.charAt(end) == '[') {
          int close = propertyPath.indexOf(']', end);
          if (close < 0) {
            close = propertyPath.length();
          }
          index = propertyPath.substring(end + 1, close);
          end = Math.min(close + 1, propertyPath.length());
        }
        segments.add(new Segment(name, index));
        // Skips the "." after the level.
        i = end < propertyPath.length() && propertyPath.charAt(end) == '.' ? end + 1 : end;
      }
      return segments;
    }
  }
}
