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
package jp.ecuacion.lib.core.annotation;

import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Marks an attribute of a constraint annotation which designates a property
 *     by its property path (like {@code propertyPath} or {@code conditionPropertyPath}).
 *
 * <p>The value of the attribute (a {@code String} or a {@code String[]}) is a property path
 *     relative to the class the constraint annotation is placed on
 *     (or the class which declares the method, when it's placed on a method),
 *     like {@code "name"} or {@code "dept.name"}.
 *     An empty string means that the attribute is not used.</p>
 *
 * <p>The property paths of the attributes with this annotation are checked
 *     by {@code ecuacion-lib-validation-processor} at compile time,
 *     so that a property path which does not exist (like a typo or a renamed field)
 *     is detected before the validation is executed.
 *     You can also put it on the attributes of your own constraint annotations
 *     to have them checked.</p>
 *
 * <pre>{@code
 * public @interface MyConstraint {
 *   @PropertyPathAttribute
 *   String[] propertyPath();
 *   ...
 * }
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RUNTIME)
@Documented
public @interface PropertyPathAttribute {
}
