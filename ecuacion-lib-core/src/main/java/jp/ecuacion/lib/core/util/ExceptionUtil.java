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
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.MessageInterpolator;
import jakarta.validation.Path;
import jakarta.validation.Validation;
import jakarta.validation.metadata.ConstraintDescriptor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import jp.ecuacion.lib.core.exception.ConstraintViolationExceptionWithParameters;
import jp.ecuacion.lib.core.exception.ViolationException;
import jp.ecuacion.lib.core.item.Item;
import jp.ecuacion.lib.core.jakartavalidation.constraints.ValidatorMessageParameterCreator;
import jp.ecuacion.lib.core.jakartavalidation.internal.ConstraintViolationBean;
import jp.ecuacion.lib.core.util.PropertiesFileUtil.Arg;
import jp.ecuacion.lib.core.violation.BusinessViolation;
import jp.ecuacion.lib.core.violation.Violations;
import jp.ecuacion.lib.core.violation.Violations.MessageParameters;
import org.apache.commons.lang3.StringUtils;
import org.hibernate.validator.messageinterpolation.ExpressionLanguageFeatureLevel;
import org.hibernate.validator.messageinterpolation.HibernateMessageInterpolatorContext;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Provides available utilities for Exceptions including AppExceptions.
 *
 * <p>The messages of a {@code Set} of {@code ConstraintViolation}s (including those of
 *     {@code ConstraintViolationException}) are returned in the order of the declarations
 *     of the fields the violations are linked to
 *     (see {@link ConstraintViolationUtil#sortByDeclarationOrder(java.util.Collection)}),
 *     since the order of a {@code Set} is not decided.
 *     The messages of {@link Violations} are returned in the order of its list as it is,
 *     since the order in which violations were added may be intended
 *     ({@link Violations#addAll(java.util.Set)} and {@link Violations#validate(Object)} add
 *     the violations of a {@code Set} in the order of the declarations).
 *     The messages of {@code BusinessViolation}s follow them in the order they were added.</p>
 */
public class ExceptionUtil {

  public static final String SYSTEM_ERROR_OCCURED_SIGN =
      "=============== system error occurred ===============";

  private static volatile @Nullable MessageInterpolator defaultInterpolator;

  /**
   * Prevents other classes from instantiating it.
   */
  private ExceptionUtil() {}

  private static MessageInterpolator getDefaultInterpolator() {
    if (defaultInterpolator == null) {
      synchronized (ExceptionUtil.class) {
        if (defaultInterpolator == null) {
          defaultInterpolator = Validation.buildDefaultValidatorFactory().getMessageInterpolator();
        }
      }
    }
    return Objects.requireNonNull(defaultInterpolator);
  }

  /**
   * The context used to interpolate the message template of a violation again.
   *
   * <p>It implements {@code HibernateMessageInterpolatorContext} so that the expression language
   *     feature level is decided in the same way as Hibernate Validator does.
   *     With a context which is not a {@code HibernateMessageInterpolatorContext},
   *     Hibernate Validator evaluates {@code ${...}} at {@code VARIABLES} level
   *     even for a custom violation, whose template is not evaluated by default
   *     because it may contain user input
   *     (like {@code buildConstraintViolationWithTemplate("Invalid name: " + name)}).
   *     {@code ${validatedValue}} would then expose the whole bean
   *     with a class-level constraint.</p>
   *
   * <ul>
   * <li>A custom violation, that is, a violation whose template differs from the message
   *     of the constraint annotation: {@code NONE}, the default of Hibernate Validator
   *     for custom violations.</li>
   * <li>Otherwise: {@code BEAN_PROPERTIES}, the default of Hibernate Validator
   *     for constraints. The template is written by the developer.</li>
   * </ul>
   */
  private static class DefaultMessageContext implements HibernateMessageInterpolatorContext {
    private final ConstraintViolation<?> cv;
    private final @Nullable Object value;
    private final ExpressionLanguageFeatureLevel expressionLanguageFeatureLevel;

    DefaultMessageContext(ConstraintViolation<?> cv, @Nullable Object value) {
      this.cv = cv;
      this.value = value;

      boolean isCustomViolation =
          !cv.getMessageTemplate().equals(cv.getConstraintDescriptor().getMessageTemplate());
      this.expressionLanguageFeatureLevel = isCustomViolation ? ExpressionLanguageFeatureLevel.NONE
          : ExpressionLanguageFeatureLevel.BEAN_PROPERTIES;
    }

    @Override
    public ConstraintDescriptor<?> getConstraintDescriptor() {
      return cv.getConstraintDescriptor();
    }

    @Override
    public @Nullable Object getValidatedValue() {
      return value;
    }

    @Override
    public Class<?> getRootBeanType() {
      return cv.getRootBeanClass();
    }

    @Override
    public Map<String, Object> getMessageParameters() {
      return Map.of();
    }

    @Override
    public Map<String, Object> getExpressionVariables() {
      return Map.of();
    }

    @Override
    public Path getPropertyPath() {
      return cv.getPropertyPath();
    }

    @Override
    public ExpressionLanguageFeatureLevel getExpressionLanguageFeatureLevel() {
      return expressionLanguageFeatureLevel;
    }

    @Override
    public <C> C getConstraintValidatorPayload(@Nullable Class<C> type) {
      // The payload is for constraint validators and not used by the message interpolators of
      // Hibernate Validator. It's not supported, instead of returning null, since the return type
      // is a type variable without a nullness annotation, which cannot be null in both
      // Eclipse null analysis and NullAway.
      throw new UnsupportedOperationException("Constraint validator payload is not supported.");
    }

    @Override
    public <T> T unwrap(@Nullable Class<T> type) {
      // Jakarta Validation spec (ConstraintViolation#unwrap) requires ValidationException here.
      throw new jakarta.validation.ValidationException("Unwrapping is not supported.");
    }
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   *
   * @param constraintViolations constraintViolations
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations) {
    return getMessageList(constraintViolations, null, false, Violations.newMessageParameters());
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   *
   * @param constraintViolations constraintViolations
   * @param locale locale, may be {@code null} which is treated as the fallback locale
   *     (see {@link LocaleUtil#getFallbackLocale()}).
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations, @Nullable Locale locale) {
    return getMessageList(constraintViolations, locale, false, Violations.newMessageParameters());
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param constraintViolations constraintViolations
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations,
      boolean showsItemNameAsDefault) {
    return getMessageList(constraintViolations, null, showsItemNameAsDefault);
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param constraintViolations constraintViolations
   * @param locale locale, may be {@code null} which is treated as the fallback locale
   *     (see {@link LocaleUtil#getFallbackLocale()}).
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations, @Nullable Locale locale,
      boolean showsItemNameAsDefault) {

    return getMessageList(constraintViolations, locale, showsItemNameAsDefault,
        Violations.newMessageParameters());
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param constraintViolations constraintViolations
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @param messageParameters messageParameters
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations, boolean showsItemNameAsDefault,
      MessageParameters messageParameters) {

    return getMessageList(constraintViolations, null, showsItemNameAsDefault,
        messageParameters);
  }

  /**
   * Returns message list from {@code ConstraintViolation}s.
   *
   * <p>An empty list is returned when {@code constraintViolations} is empty.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param constraintViolations constraintViolations
   * @param locale locale, may be {@code null} which is treated as the fallback locale
   *     (see {@link LocaleUtil#getFallbackLocale()}).
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @param messageParameters messageParameters
   * @return a list of messages
   */
  public static <T> List<@NonNull String> getMessageList(
      Set<ConstraintViolation<T>> constraintViolations, @Nullable Locale locale,
      boolean showsItemNameAsDefault, MessageParameters messageParameters) {

    Locale nonNullLocale = locale == null ? LocaleUtil.getFallbackLocale() : locale;
    List<@NonNull String> result = new ArrayList<>();
    for (ConstraintViolation<T> cv
        : ConstraintViolationUtil.sortByDeclarationOrder(constraintViolations)) {
      result.add(getMessageFromConstraintViolation(nonNullLocale, showsItemNameAsDefault, cv,
          messageParameters));
    }
    return result;
  }

  /**
   * Returns exception message for 1 exception.
   * 
   * <p>This method covers all the exceptions including Java standard exceptions, 
   * ConstraintViolationException used in Jakarta Validation
   * and AppExceptions defined in this library.</p>
   * 
   * <p>One exception normally has one message, 
   * but one ConstraintViolationException can have multiple messages 
   * so the return type is not a {@code String}, but a {@code List<@NonNull String>}.</p>
   *
   * @param throwable throwable
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Throwable throwable) {
    return getMessageList(throwable, null, false);
  }

  /**
   * Returns exception message for 1 exception.
   * 
   * <p>This method covers all the exceptions including Java standard exceptions, 
   * ConstraintViolationException used in Jakarta Validation
   * and AppExceptions defined in this library.</p>
   * 
   * <p>One exception normally has one message, 
   * but one ConstraintViolationException can have multiple messages 
   * so the return type is not a {@code String}, but a {@code List<@NonNull String>}.</p>
   *
   * @param throwable throwable
   * @param locale locale, may be {@code null} 
   *     which is treated as the fallback locale (see {@link LocaleUtil#getFallbackLocale()}).
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Throwable throwable, @Nullable Locale locale) {
    return getMessageList(throwable, locale, false);
  }

  /**
   * Returns exception message for 1 exception.
   * 
   * <p>This method covers all the exceptions including Java standard exceptions, 
   * ConstraintViolationException used in Jakarta Validation
   * and AppExceptions defined in this library.</p>
   * 
   * <p>One exception normally has one message, 
   * but one ConstraintViolationException can have multiple messages 
   * so the return type is not a {@code String}, but a {@code List<@NonNull String>}.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param throwable throwable
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Throwable throwable,
      boolean showsItemNameAsDefault) {
    return getMessageList(throwable, null, showsItemNameAsDefault);
  }

  /**
   * Returns exception message for 1 exception.
   * 
   * <p>This method covers all the exceptions including Java standard exceptions, 
   * ConstraintViolationException used in Jakarta Validation
   * and AppExceptions defined in this library.</p>
   * 
   * <p>One exception normally has one message, 
   * but one ConstraintViolationException can have multiple messages 
   * so the return type is not a {@code String}, but a {@code List<@NonNull String>}.</p>
   * 
   * <p>{@code showsItemNameAsDefault} is the system default value.
   *     When {@link MessageParameters#showsItemName()} is not {@code null}
   *     (= explicitly specified for each validation), it takes priority over
   *     {@code showsItemNameAsDefault}.</p>
   *
   * @param throwable throwable
   * @param locale locale, may be {@code null} 
   *     which is treated as the fallback locale (see {@link LocaleUtil#getFallbackLocale()}).
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Throwable throwable, @Nullable Locale locale,
      boolean showsItemNameAsDefault) {
    Objects.requireNonNull(throwable);
    Locale nonNullLocale = locale == null ? LocaleUtil.getFallbackLocale() : locale;

    // Handle ViolationException first.
    if (throwable instanceof ViolationException ve) {
      return getMessageList(ve.getViolations(), locale, showsItemNameAsDefault);
    }

    List<@NonNull String> rtnList = new ArrayList<>();

    // jakarta.validation.ConstraintViolationException can be thrown from unassumed locations.
    // In that case messages are built directly from ConstraintViolation.
    if (throwable instanceof ConstraintViolationException cve) {
      MessageParameters params = cve instanceof ConstraintViolationExceptionWithParameters cvewp
          ? cvewp.getMessageParameters()
          : Violations.newMessageParameters();

      for (ConstraintViolation<?> cv
          : ConstraintViolationUtil.sortByDeclarationOrder(cve.getConstraintViolations())) {
        rtnList.add(
            getMessageFromConstraintViolation(nonNullLocale, showsItemNameAsDefault, cv, params));
      }
      return rtnList;
    }

    if (throwable.getMessage() != null) {
      rtnList.add(Objects.requireNonNull(throwable.getMessage()));
    }

    return rtnList;
  }

  /**
   * Returns message list from {@link Violations}.
   *
   * @param violations violations
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Violations violations) {
    return getMessageList(violations, null, false);
  }

  /**
   * Returns message list from {@link Violations}.
   *
   * @param violations violations
   * @param locale locale, may be {@code null} which is treated as the fallback locale
   *     (see {@link LocaleUtil#getFallbackLocale()}).
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Violations violations,
      @Nullable Locale locale) {
    return getMessageList(violations, locale, false);
  }

  /**
   * Returns message list from {@link Violations}.
   *
   * @param violations violations
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Violations violations,
      boolean showsItemNameAsDefault) {
    return getMessageList(violations, null, showsItemNameAsDefault);
  }

  /**
   * Returns message list from {@link Violations}.
   *
   * <p>{@link MessageParameters} stored in {@code violations} is used
   *     for {@link ConstraintViolation} message resolution.</p>
   *
   * @param violations violations
   * @param locale locale, may be {@code null} which is treated as the fallback locale
   *     (see {@link LocaleUtil#getFallbackLocale()}).
   * @param showsItemNameAsDefault true when item names are shown in messages by default.
   * @return a list of messages
   */
  public static List<@NonNull String> getMessageList(Violations violations, @Nullable Locale locale,
      boolean showsItemNameAsDefault) {
    List<@NonNull String> result = new ArrayList<>();
    Locale nonNullLocale = locale == null ? LocaleUtil.getFallbackLocale() : locale;

    // Not sorted: the order of the list is kept (Violations sorts a Set when it's added).
    for (ConstraintViolation<?> cv : violations.getConstraintViolations()) {
      result.add(getMessageFromConstraintViolation(nonNullLocale, showsItemNameAsDefault,
          cv, violations.messageParameters()));
    }

    for (BusinessViolation bv : violations.getBusinessViolations()) {
      result.add(getMessageFromBusinessViolation(nonNullLocale, showsItemNameAsDefault,
          bv, violations.messageParameters()));
    }

    return result;
  }

  /*
   * Returns the message of a ConstraintViolation.
   * A violation of method or constructor validation is converted to the form of
   * a violation of bean validation first, so that its items can be resolved.
   */
  private static String getMessageFromConstraintViolation(Locale locale,
      boolean showsItemNameAsDefault, ConstraintViolation<?> originalCv,
      MessageParameters messageParameters) {
    ConstraintViolation<?> cv = ConstraintViolationUtil.toBeanViolation(originalCv);
    ConstraintViolationBean<?> bean = ConstraintViolationBean.createConstraintViolationBean(cv);
    String message = null;
    try {
      final Map<@NonNull String, @Nullable Object> map = new HashMap<>(bean.getEmbeddedParamMap());

      // Put Arg-based parameters directly into the map (resolved by getValidationMessage).
      addArgBasedParamsToMap(bean, map);

      // Merge external validator params (Arg and ItemNameParam values).
      map.putAll(getExternalMessageParams(cv, bean));

      // Resolve ItemNameParam (item names) before formatWithArgs.
      resolveItemNameParams(locale, map, messageParameters.showsItemNamePath());

      // The message without item names is used when the violation is not linked to any item
      // (like a constraint placed at the class of the root bean),
      // since the item name part would be empty.
      boolean showsItemName = resolveShowsItemName(messageParameters, showsItemNameAsDefault)
          && !bean.getItemList().isEmpty();

      String messageKey = bean.getMessageTemplate().replace("{", "").replace("}", "");
      boolean isMessageDefined =
          showsItemName ? PropertiesFileUtil.hasValidationMessageWithItemName(messageKey)
              : PropertiesFileUtil.hasValidationMessage(locale, messageKey);
      // The item names are kept to capitalize the message when it starts with them.
      final String[] itemNames = new String[1];
      Supplier<String> itemNamesSupplier = () -> {
        if (itemNames[0] == null) {
          itemNames[0] = MessageUtil.getItemNames(locale, bean.getItemList(),
              messageParameters.showsItemNamePath(), bean.getRootBean());
        }
        return Objects.requireNonNull(itemNames[0]);
      };
      if (isMessageDefined) {
        // {0} is replaced to itemName in it.
        message = PropertiesFileUtil.getValidationMessage(locale, messageKey, map, showsItemName,
            itemNamesSupplier);
      } else {
        // No entry in ecuacion-lib properties files; re-interpolate for the target locale.
        message = getDefaultInterpolator().interpolate(bean.getMessageTemplate(),
            new DefaultMessageContext(cv, bean.getInvalidValueObject()),
            locale);

        // Replace {0} to itemName.
        // The interpolated message is not a MessageFormat pattern,
        // so it is replaced literally (MessageFormat would remove "'" and fail with "{").
        if (message.contains("{0}")) {
          message = message.replace("{0}", itemNamesSupplier.get());
        }
      }

      message = capitalizeIfStartsWithItemNames(message, itemNames[0]);
      message = applyPrefixAndPostfix(message, locale, messageParameters);

    } catch (MissingResourceException ignored) {
      message = bean.getMessage();
    }
    return message;
  }

  /**
   * Resolves whether the message should be built with the item name, giving priority to
   * {@link MessageParameters#showsItemName()} when it is explicitly specified over
   * {@code showsItemNameAsDefault}.
   */
  private static boolean resolveShowsItemName(MessageParameters messageParameters,
      boolean showsItemNameAsDefault) {
    return messageParameters.showsItemName() != null
        ? Objects.requireNonNull(messageParameters.showsItemName())
        : showsItemNameAsDefault;
  }

  /**
   * Prepends {@code messageParameters}' {@code messagePrefix} and appends its
   * {@code messagePostfix} to {@code message}, when each is specified.
   */
  private static String applyPrefixAndPostfix(String message, Locale locale,
      MessageParameters messageParameters) {
    if (messageParameters.getMessagePrefix() != null) {
      message = Objects.requireNonNull(messageParameters.getMessagePrefix()).resolveAsString(locale)
          + message;
    }

    if (messageParameters.getMessagePostfix() != null) {
      message = message
          + Objects.requireNonNull(messageParameters.getMessagePostfix()).resolveAsString(locale);
    }

    return message;
  }

  private static void addArgBasedParamsToMap(ConstraintViolationBean<?> cvBean,
      Map<@NonNull String, @Nullable Object> map) {
    List<Item> beanList = cvBean.getItemList();

    if (!beanList.isEmpty() && !beanList.get(0).getShowsValue()) {
      String key = "jp.ecuacion.lib.core.jakartavalidation.validator.displayStringForHiddenValue";
      map.put("invalidValue", Arg.message(key));
    }
  }

  private static Map<@NonNull String, @Nullable Object> getExternalMessageParams(
      ConstraintViolation<?> cv, ConstraintViolationBean<?> cvBean) {
    Map<@NonNull String, @Nullable Object> rtnMap = new HashMap<>();

    String className = cvBean.getValidatorClass() + "MessageParameterCreator";
    if (ReflectionUtil.classExists(className)) {
      rtnMap.putAll(((ValidatorMessageParameterCreator) ReflectionUtil.newInstance(className))
          .create(cv, cvBean.getEmbeddedParamMap()));
    }

    return rtnMap;
  }

  private static void resolveItemNameParams(@Nullable Locale locale,
      final Map<@NonNull String, @Nullable Object> map, boolean showsItemNamePath) {
    Map<@NonNull String, @Nullable Object> updates = new HashMap<>();
    for (Map.Entry<@NonNull String, @Nullable Object> entry : map.entrySet()) {
      if (entry.getValue() instanceof ValidatorMessageParameterCreator.ItemNameParam
          || entry.getValue() instanceof Arg) {
        updates.put(entry.getKey(),
            resolveItemNameParam(locale, entry.getValue(), showsItemNamePath));
      }
    }
    map.putAll(updates);
  }

  /**
   * Resolves {@code ItemNameParam} to the item names, including the ones nested
   * as arguments of an {@code Arg}.
   */
  private static @Nullable Object resolveItemNameParam(@Nullable Locale locale,
      @Nullable Object value, boolean showsItemNamePath) {
    if (value instanceof ValidatorMessageParameterCreator.ItemNameParam lep) {
      return MessageUtil.getItemNames(locale, lep.items(), showsItemNamePath,
          Objects.requireNonNull(lep.rootBean()));
    }

    if (value instanceof Arg arg) {
      @Nullable Object[] args = Arrays.stream(arg.getMessageArgs())
          .map(a -> resolveItemNameParam(locale, a, showsItemNamePath)).toArray();
      String argValue = Objects.requireNonNull((String) arg.getArgValue());

      return arg.getArgKind() == Arg.ArgKind.MESSAGE_ID
          ? Arg.fromFileKinds(arg.getFileKinds(), argValue, args)
          : Arg.formattedString(argValue, args);
    }

    return value;
  }

  private static String getMessageFromBusinessViolation(Locale locale,
      boolean showsItemNameAsDefault, BusinessViolation violation,
      MessageParameters messageParameters) {
    boolean showsItemName =
        resolveShowsItemName(messageParameters, showsItemNameAsDefault);

    String msgKey = violation.getMessageId();
    Object[] msgArgs = (Object[]) violation.getMessageArgs();

    // {item_name} is resolved regardless of showsItemName, the same as the
    // ConstraintViolation message path, where {0}-to-itemName substitution runs
    // unconditionally once the resolved message contains the placeholder. This lets a message
    // embed {item_name} directly in messages.properties without requiring a separate
    // messages_with_item_names.properties entry just to use it.
    Map<@NonNull String, @Nullable Object> namedArgs = new HashMap<>();
    String[] itemNameKeys = violation.getItemNameKeys();
    if (itemNameKeys.length > 0) {
      List<@NonNull Item> itemList =
          Arrays.stream(itemNameKeys).map(key -> new Item(key).itemNameKey(key)).toList();
      String itemName = MessageUtil.getItemNames(locale, itemList, false, new Object());
      namedArgs.put("item_name", itemName);
    }

    String message = showsItemName
        ? PropertiesFileUtil.getMessageWithItemName(locale, msgKey, namedArgs, msgArgs)
        : PropertiesFileUtil.getMessage(locale, msgKey, namedArgs, msgArgs);

    message = capitalizeIfStartsWithItemNames(message, (String) namedArgs.get("item_name"));
    return applyPrefixAndPostfix(message, locale, messageParameters);
  }

  /**
   * Capitalizes the first letter of the message when the message starts with the item names.
   *
   * <p>The item names are not capitalized by {@link MessageUtil#getItemNames}
   *     since they may be placed in the middle of a sentence
   *     (like {@code "Значение {0} ..."} in Russian),
   *     and the message without item names keeps the case of its first letter
   *     (like {@code "must not be null"}).</p>
   */
  private static String capitalizeIfStartsWithItemNames(String message,
      @Nullable String itemNames) {
    return itemNames != null && !itemNames.isEmpty() && message.startsWith(itemNames)
        ? StringUtils.capitalize(message)
        : message;
  }
}
