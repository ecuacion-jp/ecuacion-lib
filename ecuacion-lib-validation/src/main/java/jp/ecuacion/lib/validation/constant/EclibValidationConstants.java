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
package jp.ecuacion.lib.validation.constant;

/**
 * Provides Constants.
 */
public class EclibValidationConstants {
  
  public static final String PKG = "jp.ecuacion.lib.validation";

  /**
   * Constants used when annotation parameter value is null 
   * because parameter cannot be null value.
   *
   * <p>It's used only to interpret annotation parameters, and never compared with the values
   *     of the validated object. Otherwise a user input {@code "[null]"} would be regarded
   *     as {@code null}.</p>
   */
  public static final String VALIDATOR_PARAMETER_NULL = "[null]";

}
