# 比較バリデーター

## 概要

比較系アノテーションは、2つのフィールドの大小関係を検証します。クラスレベルのアノテーションです。

```java
@LessThan(
    propertyPath = "startDate",
    baselinePropertyPath = "endDate"
)
public class PeriodForm { ... }
```

どちらかのフィールドが null / empty のときは検証をスキップします。

---

## アノテーション一覧

| アノテーション | 関係 |
| ------------- | ---- |
| `@GreaterThan` | `propertyPath` > `baselinePropertyPath` |
| `@GreaterThanOrEqualTo` | `propertyPath` >= `baselinePropertyPath` |
| `@LessThan` | `propertyPath` < `baselinePropertyPath` |
| `@LessThanOrEqualTo` | `propertyPath` <= `baselinePropertyPath` |

---

## 主要属性

### propertyPath — 比較元フィールド

```java
propertyPath = "startDate"
```

配列で複数指定すると、各フィールドを `baselinePropertyPath` と比較します。

### baselinePropertyPath — 基準フィールド

```java
baselinePropertyPath = "endDate"
```

### typeConversionFromString — 文字列からの型変換

フィールドの値が文字列として保持されている場合、比較前に型変換を行います。

| `TypeConversionFromString` | 意味 |
| --------------------------- | ---- |
| `NONE`（デフォルト） | 変換なし（数値型・日付型をそのまま比較） |
| `NUMBER` | 文字列を数値に変換してから比較 |
| `DATE` | 文字列を日付に変換してから比較 |

変換できない値（`NUMBER` での `"abc"`、`DATE` での `"2026-13-99"` など）の場合は、比較を行わず、変換できなかった項目に形式エラーを出します。
メッセージは `@BigDecimalString`（`NUMBER`）や `@DateString`（`DATE`）と同じで、受け付ける文字列も同じなので、これらのバリデーターを項目に付ける必要はありません。
整数に限定したい場合は、項目に `@IntegerString` を付けることもできます。その場合、数値でない値には両方のメッセージが出ます。

1,000 文字を超える数値文字列や、`1E999999999` のように指数が大きい数値も変換できません（[数値文字列の上限](field.md#数値文字列の上限)を参照）。
日付は厳密に解釈するので、`2026-02-30` のように存在しない日付は変換できません。

```java
@LessThan(
    propertyPath = "startDateStr",
    baselinePropertyPath = "endDateStr",
    typeConversionFromString = TypeConversionFromString.DATE,
    typeConversionDateFormat = "yyyy/MM/dd"
)
```

### typeConversionDateFormat

`typeConversionFromString = DATE` のとき使用するフォーマット。デフォルトは `"yyyy-MM-dd"`。

---

## 対応する型

数値型: `Long`, `Integer`, `Short`, `Byte`, `Double`, `Float`, `BigInteger`, `BigDecimal`

日付・時刻型: `LocalDate`, `LocalDateTime`, `LocalTime`, `OffsetDateTime`, `OffsetTime`, `ZonedDateTime`, `Instant`, `Year`, `YearMonth`, `MonthDay`, `java.util.Date`, `java.util.Calendar`, `JapaneseDate` などの `ChronoLocalDate`（`@Future` / `@Past` が対象とする型と同じ）

数値・日付・時刻の比較は、`equals` ではなく大小の順序で行います。
`BigDecimal` の `1.0` と `1.00` や、オフセットが違っても同じ時点を表す `OffsetDateTime` は、等しい値として扱います。

文字列（`String`・`StringBuilder` などの `CharSequence`）: Unicode のコードポイント順で比較（UTF-8 のバイトを符号なしの値として比較するのと同じ）。ある文字列は、それで始まるより長い文字列より小さいとみなします（例: `"a"` < `"ab"`）。

---

## 使用例

### 日付の前後チェック

```java
@LessThan(
    propertyPath = "startDate",
    baselinePropertyPath = "endDate"
)
public class EventForm { ... }
```

### 数値の範囲チェック

```java
@LessThanOrEqualTo(
    propertyPath = "minPrice",
    baselinePropertyPath = "maxPrice"
)
public class PriceRangeForm { ... }
```

### 文字列で保持された日付の比較

```java
@LessThan(
    propertyPath = "startDateStr",
    baselinePropertyPath = "endDateStr",
    typeConversionFromString = TypeConversionFromString.DATE
)
public class SearchForm { ... }
```
