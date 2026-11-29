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
package jp.ecuacion.lib.validation.constraints;

import jakarta.validation.ConstraintViolation;
import java.util.Map;
import jp.ecuacion.lib.validation.constraints.internal.ValidateWhenValidatorMessageParameterCreator;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Is a kind of ValidatorMessageParameterCreator.
 *
 * <p>In addition to the parameters of the {@code When} validators, it creates
 *     {@code valueDescription}, which describes the value of {@code valuePropertyPath}.</p>
 */
public class NotValueOfPropertyPathWhenMessageParameterCreator
    extends ValidateWhenValidatorMessageParameterCreator {

  @Override
  public Map<@NonNull String, @Nullable Object> create(ConstraintViolation<?> cv,
      Map<@NonNull String, @Nullable Object> paramMap) {
    Map<@NonNull String, @Nullable Object> result = super.create(cv, paramMap);
    result.put("valueDescription", valueDescription(cv, paramMap));
    return result;
  }
}
