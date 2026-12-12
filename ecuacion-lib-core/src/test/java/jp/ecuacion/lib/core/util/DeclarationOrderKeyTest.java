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

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests {@link DeclarationOrderKey}. */
@DisplayName("DeclarationOrderKey")
class DeclarationOrderKeyTest {

  private static DeclarationOrderKey key(String propertyPath) {
    return Objects.requireNonNull(
        DeclarationOrderKey.ofOrNull(new ConstraintViolationUtilSortTest.Form(), propertyPath));
  }

  @Test
  @DisplayName("a path which cannot be followed: a key is created, after the fields")
  void pathNotFollowed() {
    assertThat(key("unknown.x[0].y")).isGreaterThan(key("note"));
    assertThat(key("rooms[5].type")).isGreaterThan(key("rooms[1].adults"));
    assertThat(key("address.unknown")).isGreaterThan(key("address.city"))
        .isLessThan(key("rooms[0].type"));
  }

  @Test
  @DisplayName("an index too large for int: treated as a key of a map, not an exception")
  void largeIndex() {
    assertThat(key("rooms[99999999999].type")).isGreaterThan(key("rooms[1].adults"));
  }

  @Test
  @DisplayName("an empty path and a path of only an index: keys are created")
  void unusualPaths() {
    assertThat(DeclarationOrderKey.ofOrNull(new ConstraintViolationUtilSortTest.Form(), "")).isNotNull();
    assertThat(DeclarationOrderKey.ofOrNull(new ConstraintViolationUtilSortTest.Form(), "[0]")).isNotNull();
  }

  @Test
  @DisplayName("no getter is called: the path is followed through fields only")
  void noGetterCalled() {
    GetterCountingBean bean = new GetterCountingBean();
    // through a field which has a getter, and the last level which has a getter
    assertThat(DeclarationOrderKey.ofOrNull(bean, "child.name")).isNotNull();
    assertThat(DeclarationOrderKey.ofOrNull(bean, "child")).isNotNull();
    // through a getter-only property
    assertThat(DeclarationOrderKey.ofOrNull(bean, "computed.name")).isNotNull();
    assertThat(bean.getterCalls.get()).isZero();

    // the order of the fields in the child is still decided by following the field
    assertThat(Objects.requireNonNull(DeclarationOrderKey.ofOrNull(bean, "child.name")))
        .isLessThan(Objects.requireNonNull(DeclarationOrderKey.ofOrNull(bean, "child.code")));
    // a getter-only property comes after the fields
    assertThat(Objects.requireNonNull(DeclarationOrderKey.ofOrNull(bean, "computed.name")))
        .isGreaterThan(Objects.requireNonNull(DeclarationOrderKey.ofOrNull(bean, "child.code")));
  }

  @Test
  @DisplayName("ElementLookup: an index of a map is created once and shared in a sort")
  void mapIndexShared() {
    CountingMap map = new CountingMap();
    for (int i = 0; i < 1000; i++) {
      map.put("k" + i, new ConstraintViolationUtilSortTest.Room());
    }
    MapHolder holder = new MapHolder(map);

    DeclarationOrderKey.ElementLookup lookup = new DeclarationOrderKey.ElementLookup();
    for (int i = 0; i < 1000; i++) {
      assertThat(DeclarationOrderKey.ofOrNull(holder, "rooms[k" + i + "].type", lookup))
          .isNotNull();
    }
    assertThat(map.entrySetCalls.get()).isEqualTo(1);

    // the value is found: "type" is a field of Room, so it comes before "adults"
    assertThat(Objects.requireNonNull(
        DeclarationOrderKey.ofOrNull(holder, "rooms[k1].type", lookup)))
        .isLessThan(Objects.requireNonNull(
            DeclarationOrderKey.ofOrNull(holder, "rooms[k1].adults", lookup)));
  }

  @Test
  @DisplayName("ElementLookup: an element of an Iterable which is not a List is found by position")
  void iterableElement() {
    Set<Object> set = new LinkedHashSet<>(List.of("a", new ConstraintViolationUtilSortTest.Room()));
    DeclarationOrderKey.ElementLookup lookup = new DeclarationOrderKey.ElementLookup();
    assertThat(lookup.element(set, 1)).isInstanceOf(ConstraintViolationUtilSortTest.Room.class);
    assertThat(lookup.element(set, 0)).isEqualTo("a");
    assertThat(lookup.element(set, 2)).isNull();
  }

  /** Counts the calls of the getters, which must not be called. */
  @SuppressWarnings("unused")
  static class GetterCountingBean {
    final AtomicInteger getterCalls = new AtomicInteger();

    private final Child child = new Child();

    public Child getChild() {
      getterCalls.incrementAndGet();
      return child;
    }

    public Child getComputed() {
      getterCalls.incrementAndGet();
      return child;
    }
  }

  /** Is a child bean, whose fields are declared in the order of name and code. */
  @SuppressWarnings("unused")
  static class Child {
    private final String name = "";
    private final String code = "";
  }

  /** Holds a map. */
  @SuppressWarnings("unused")
  static class MapHolder {
    private final Map<String, ConstraintViolationUtilSortTest.Room> rooms;

    MapHolder(Map<String, ConstraintViolationUtilSortTest.Room> rooms) {
      this.rooms = rooms;
    }
  }

  /** Counts the calls of entrySet(). */
  @SuppressWarnings("serial")
  static class CountingMap extends HashMap<String, ConstraintViolationUtilSortTest.Room> {
    final transient AtomicInteger entrySetCalls = new AtomicInteger();

    @Override
    public Set<Map.Entry<String, ConstraintViolationUtilSortTest.Room>> entrySet() {
      entrySetCalls.incrementAndGet();
      return super.entrySet();
    }
  }
}
