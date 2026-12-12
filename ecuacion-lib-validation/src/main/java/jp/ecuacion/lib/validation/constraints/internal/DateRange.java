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
package jp.ecuacion.lib.validation.constraints.internal;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * Holds a range of dates or times and decides where a value is relative to the range.
 *
 * <p>The bounds are kept as strings and read in the ISO 8601 format of the datatype
 *     of the value, since the datatype is known only when a value is given.
 *     {@code OffsetDateTime} and {@code ZonedDateTime} are compared as instants on the
 *     time-line, so the same instant with a different offset is equal.</p>
 *
 * <p>A {@code CharSequence} value is read with the specified format, or, when no format is
 *     specified, as a {@code LocalDate} when the bounds are {@code LocalDate}s, and as
 *     a {@code LocalDateTime} when they are {@code LocalDateTime}s.</p>
 *
 * <p>When {@code allowsNow} is {@code true}, {@code "now"} can be specified as a bound,
 *     with an amount added in the ISO 8601 format (like {@code "now+P1D"}, {@code "now-P18Y"}
 *     or {@code "now+PT1H"}).
 *     It means the current date for {@code LocalDate} (and a {@code CharSequence} read as
 *     a {@code LocalDate}), the current time for {@code LocalTime}, and the current date and
 *     time for the other datatypes, obtained from the specified clock.</p>
 */
public class DateRange {

  /** The bound which means the current date and time. */
  public static final String NOW = "now";

  private final String annotationName;
  private final boolean allowsNow;
  private final String min;
  private final boolean minInclusive;
  private final String max;
  private final boolean maxInclusive;

  /**
   * Constructs a new instance.
   *
   * @param annotationName the annotation name shown in the exception message
   * @param min the lower bound, or an empty string for no lower bound
   * @param minInclusive whether the lower bound is inclusive
   * @param max the upper bound, or an empty string for no upper bound
   * @param maxInclusive whether the upper bound is inclusive
   * @param allowsNow whether {@code "now"} can be specified as a bound
   * @throws IllegalArgumentException when neither bound is specified
   */
  public DateRange(String annotationName, String min, boolean minInclusive, String max,
      boolean maxInclusive, boolean allowsNow) {
    if (min.isEmpty() && max.isEmpty()) {
      throw new IllegalArgumentException(
          "At least one of 'min' and 'max' must be specified in " + annotationName + ".");
    }

    this.annotationName = annotationName;
    this.allowsNow = allowsNow;

    // A misconfigured amount (like "now+1D") is reported here, not when validated.
    for (String bound : new String[] {min, max}) {
      if (allowsNow && isNow(bound)) {
        amountOfNow(bound);
      }
    }
    this.min = min;
    this.minInclusive = minInclusive;
    this.max = max;
    this.maxInclusive = maxInclusive;
  }

  /**
   * Returns whether the datatype is one of the date and time datatypes this class supports.
   *
   * @param value the value
   * @return {@code true} if it is supported
   */
  public static boolean isSupportedDate(Object value) {
    return value instanceof LocalDate || value instanceof LocalDateTime
        || value instanceof LocalTime || value instanceof OffsetDateTime
        || value instanceof ZonedDateTime || value instanceof Instant;
  }

  /**
   * Returns where the value is relative to the range.
   *
   * @param value the value, one of the supported datatypes or {@code CharSequence}
   * @return {@code -1} if below the range, {@code 1} if above, {@code 0} if within,
   *     or {@code null} if a {@code CharSequence} value cannot be read
   * @throws RuntimeException when the datatype is not supported
   * @throws IllegalArgumentException when a bound cannot be read
   */
  public @Nullable Integer position(Object value) {
    return position(value, Clock.system(ZoneId.systemDefault()), null);
  }

  /**
   * Returns where the value is relative to the range, with the clock used for {@code "now"}
   *     and the format used to read a {@code CharSequence} value.
   *
   * @param value the value, one of the supported datatypes or {@code CharSequence}
   * @param clock the clock used to obtain the current date and time for {@code "now"}
   * @param formatter the format to read a {@code CharSequence} value
   *     as a {@code LocalDate} or a {@code LocalDateTime}, or {@code null} to read it
   *     in the ISO 8601 format of the bounds
   * @return {@code -1} if below the range, {@code 1} if above, {@code 0} if within,
   *     or {@code null} if a {@code CharSequence} value cannot be read
   * @throws RuntimeException when the datatype is not supported
   * @throws IllegalArgumentException when a bound cannot be read
   */
  public @Nullable Integer position(Object value, Clock clock,
      @Nullable DateTimeFormatter formatter) {
    return switch (value) {
      case LocalDate v -> position(v, bound(LocalDate::parse, nowDate(clock)));
      case LocalDateTime v -> position(v, bound(LocalDateTime::parse, nowDateTime(clock)));
      case LocalTime v -> position(v, bound(LocalTime::parse, nowTime(clock)));
      case OffsetDateTime v -> position(v.toInstant(),
          bound(s -> OffsetDateTime.parse(s).toInstant(), nowInstant(clock)));
      case ZonedDateTime v -> position(v.toInstant(),
          bound(s -> ZonedDateTime.parse(s).toInstant(), nowInstant(clock)));
      case Instant v -> position(v, bound(Instant::parse, nowInstant(clock)));
      case CharSequence cs -> formatter == null ? positionOfIsoString(cs, clock)
          : positionOfFormattedString(cs, clock, formatter);
      default -> throw new RuntimeException("The data type must be one of LocalDate, "
          + "LocalDateTime, LocalTime, OffsetDateTime, ZonedDateTime, Instant "
          + "and CharSequence: " + value.getClass());
    };
  }

  private <T extends Comparable<? super T>> int position(T value,
      Function<String, T> parser) {
    if (!min.isEmpty()) {
      int cmp = value.compareTo(parseBound("min", min, parser));
      if (cmp < 0 || (cmp == 0 && !minInclusive)) {
        return -1;
      }
    }

    if (!max.isEmpty()) {
      int cmp = value.compareTo(parseBound("max", max, parser));
      if (cmp > 0 || (cmp == 0 && !maxInclusive)) {
        return 1;
      }
    }

    return 0;
  }

  private @Nullable Integer positionOfIsoString(CharSequence cs, Clock clock) {
    String bound = min.isEmpty() ? max : min;
    boolean isDate = readable(bound, bound(LocalDate::parse, nowDate(clock)));
    if (!isDate && !readable(bound, bound(LocalDateTime::parse, nowDateTime(clock)))) {
      throw new IllegalArgumentException("The bounds of " + annotationName + " must be "
          + "numbers, or dates or date-times in the ISO 8601 format when the data type "
          + "is CharSequence: " + bound);
    }

    try {
      return isDate ? position(LocalDate.parse(cs), bound(LocalDate::parse, nowDate(clock)))
          : position(LocalDateTime.parse(cs),
              bound(LocalDateTime::parse, nowDateTime(clock)));

    } catch (DateTimeParseException e) {
      return null;
    }
  }

  private @Nullable Integer positionOfFormattedString(CharSequence cs, Clock clock,
      DateTimeFormatter formatter) {
    TemporalAccessor parsed;
    try {
      parsed = formatter.parseBest(cs, LocalDateTime::from, LocalDate::from);

    } catch (DateTimeParseException e) {
      return null;
    }

    return parsed instanceof LocalDateTime ldt
        ? position(ldt, bound(LocalDateTime::parse, nowDateTime(clock)))
        : position((LocalDate) parsed, bound(LocalDate::parse, nowDate(clock)));
  }

  /**
   * Returns the parser of the bounds, which returns {@code now} for {@code "now"}
   *     when it is allowed.
   */
  private <T> Function<String, T> bound(Function<String, T> parser,
      Function<TemporalAmount, T> nowPlus) {
    return s -> allowsNow && isNow(s) ? nowPlus.apply(amountOfNow(s)) : parser.apply(s);
  }

  private static Function<TemporalAmount, LocalDate> nowDate(Clock clock) {
    return a -> {
      if (a instanceof Duration d && !d.isZero()) {
        throw new IllegalArgumentException("Only a date-based amount (like 'now+P1D') can be "
            + "added to 'now' when the data type is LocalDate: " + a);
      }

      return a instanceof Period p ? LocalDate.now(clock).plus(p) : LocalDate.now(clock);
    };
  }

  private static Function<TemporalAmount, LocalDateTime> nowDateTime(Clock clock) {
    return a -> LocalDateTime.now(clock).plus(a);
  }

  private static Function<TemporalAmount, LocalTime> nowTime(Clock clock) {
    return a -> {
      if (a instanceof Period p && !p.isZero()) {
        throw new IllegalArgumentException("Only a time-based amount (like 'now+PT1H') can be "
            + "added to 'now' when the data type is LocalTime: " + a);
      }

      return a instanceof Duration d ? LocalTime.now(clock).plus(d) : LocalTime.now(clock);
    };
  }

  private static Function<TemporalAmount, Instant> nowInstant(Clock clock) {
    // Added in the time-zone of the clock, so that months and years can be added.
    return a -> ZonedDateTime.now(clock).plus(a).toInstant();
  }

  /**
   * Returns whether the bound is {@code "now"}, with or without an amount
   *     (like {@code "now+P1D"} or {@code "now-PT1H"}).
   *
   * @param bound the bound
   * @return {@code true} if it is {@code "now"}
   */
  public static boolean isNow(String bound) {
    return bound.equals(NOW) || bound.startsWith(NOW + "+") || bound.startsWith(NOW + "-");
  }

  /**
   * Returns the amount added to {@code "now"}.
   *
   * <p>The amount is in the ISO 8601 format: {@code Period} (like {@code P1D}, {@code P1M},
   *     {@code P18Y}) when it has no time part, and {@code Duration} (like {@code PT1H})
   *     when it has.</p>
   *
   * @param bound the bound which {@link #isNow(String)} returns {@code true}
   * @return the amount, {@code Period.ZERO} for {@code "now"}
   * @throws IllegalArgumentException when the amount cannot be read
   */
  public static TemporalAmount amountOfNow(String bound) {
    if (bound.equals(NOW)) {
      return Period.ZERO;
    }

    // "+P1D" is read as "P1D", "-P1D" as it is.
    String amount = bound.substring(NOW.length());
    amount = amount.startsWith("+") ? amount.substring(1) : amount;

    try {
      return amount.contains("T") ? Duration.parse(amount) : Period.parse(amount);

    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("The amount added to 'now' must be in the ISO 8601 "
          + "format (like 'now+P1D' or 'now-PT1H'): " + bound, e);
    }
  }

  /**
   * Returns the string shown in the message for the bound.
   *
   * <p>A bound with an amount (like {@code "now+P1D"}) is shown as the date and time
   *     it means at the time, and a date-time written directly is shown with a space
   *     instead of {@code T} (like {@code 2025-04-01 09:00:00}), since it is easier for
   *     people to read. The time is shown down to seconds.</p>
   *
   * @param bound the bound, not {@code "now"} without an amount
   * @param value the value of the validated field, which decides the datatype.
   *     {@code "now"} is shown as a date when it is {@code null}
   * @param clock the clock
   * @param formatter the format to read a {@code CharSequence} value
   * @return the string shown in the message
   */
  public static String displayString(String bound, @Nullable Object value, Clock clock,
      @Nullable DateTimeFormatter formatter) {
    if (!isNow(bound)) {
      // "2025-04-01T09:00:00+09:00" -> "2025-04-01 09:00:00+09:00"
      return bound.replaceFirst("^(\\d{4}-\\d{2}-\\d{2})T", "$1 ");
    }

    TemporalAmount amount = amountOfNow(bound);
    DateTimeFormatter dateTime = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    if (value == null || value instanceof LocalDate || (value instanceof CharSequence cs
        && !(parseOrNull(cs, formatter) instanceof LocalDateTime))) {
      return nowDate(clock).apply(amount).toString();

    } else if (value instanceof LocalTime) {
      return nowTime(clock).apply(amount).format(DateTimeFormatter.ofPattern("HH:mm:ss"));

    } else if (value instanceof LocalDateTime || value instanceof CharSequence) {
      return LocalDateTime.now(clock).plus(amount).format(dateTime);

    } else {
      return ZonedDateTime.now(clock).plus(amount).format(dateTime);
    }
  }

  private static @Nullable TemporalAccessor parseOrNull(CharSequence cs,
      @Nullable DateTimeFormatter formatter) {
    if (formatter == null) {
      return null;
    }

    try {
      return formatter.parseBest(cs, LocalDateTime::from, LocalDate::from);

    } catch (DateTimeParseException e) {
      return null;
    }
  }

  private static boolean readable(String value, Function<String, ?> parser) {
    return tryParse(value, parser) != null;
  }

  private static @Nullable Object tryParse(String value, Function<String, ?> parser) {
    try {
      return parser.apply(value);

    } catch (DateTimeParseException e) {
      return null;
    }
  }

  private <T> T parseBound(String attributeName, String bound, Function<String, T> parser) {
    try {
      return parser.apply(bound);

    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("'" + attributeName + "' of " + annotationName
          + " cannot be read in the ISO 8601 format of the data type of the value: " + bound,
          e);
    }
  }
}
