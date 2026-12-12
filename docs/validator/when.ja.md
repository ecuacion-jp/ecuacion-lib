# 条件付きバリデーター

## 概要

When系アノテーションは、「`conditionPropertyPath` が特定の状態のとき、`propertyPath` は〇〇でなければならない」という条件付きルールを表現します。クラスレベルのアノテーションです。

```java
// 法人として申し込むとき（corporate が true のとき）、companyName は空でないこと
@NotEmptyWhen(
    propertyPath = "companyName",
    conditionPropertyPath = "corporate",
    conditionValueBoolean = true
)
public class ApplicationForm { ... }
```

---

## 主要属性

すべての When系アノテーションに共通する、必須の属性です。

### propertyPath — 検証対象フィールド

```java
propertyPath = "agreedToTerms"            // 単一フィールド
propertyPath = {"startDate", "endDate"}   // 複数フィールドを同じルールで検証
```

### conditionPropertyPath — 条件フィールド

条件の判定に使うフィールド名です。ネストしたフィールドも指定できます。
条件を複数指定したい場合は、代わりに `conditions`（[複数条件](#conditions--複数条件and) を参照）を使います。

```java
conditionPropertyPath = "accountType"
conditionPropertyPath = "address.country"
```

### conditionValueXxx — 条件値

`conditionPropertyPath` のフィールドがどういう状態のときにバリデーションを実行するかを、
`conditionValueXxx` という名前の属性で指定します
（`conditionPropertyPath` が `true` のときに検証したい場合は `conditionValueBoolean = true` など）。
詳細は [条件値の指定](#条件値の指定) で説明します。

---

## バリデータ一覧と使用例

### バリデータ一覧

When系アノテーションには、次のものがあります。`propertyPath` に対する検証の内容が異なります。

| アノテーション | `propertyPath` が満たすべき条件 | 固有の属性 |
| ------------- | ------------------------------- | --------- |
| `@TrueWhen` | `true` であること | なし |
| `@FalseWhen` | `false` であること | なし |
| `@NullWhen` | `null` であること | なし |
| `@NotNullWhen` | `null` でないこと | なし |
| `@EmptyWhen` | 空（null または空文字。`StringBuilder` などの `CharSequence` も長さ 0 なら空）であること | なし |
| `@NotEmptyWhen` | 空でないこと（`@NotEmpty` と同じく `CharSequence` が対象） | なし |
| `@NotBlankWhen` | 空白でないこと（`null`・空・空白文字だけを NG。`@NotBlank` と同じ） | なし |
| `@PatternWhen` | 正規表現に合致すること | `regexp`、`description` |
| `@NotPatternWhen` | 正規表現に合致しないこと | `regexp`、`description` |
| `@StringWhen` | 指定した文字列のいずれかであること | `string` |
| `@NotStringWhen` | 指定した文字列のいずれでもないこと | `string` |
| `@ValueOfPropertyPathWhen` | 別フィールドと同値であること | `valuePropertyPath` |
| `@NotValueOfPropertyPathWhen` | 別フィールドと異なること | `valuePropertyPath` |
| `@NumberRangeWhen` | 範囲内の数値であること（`@DecimalMin` / `@DecimalMax` に当たる） | `min`、`max`、`minInclusive`、`maxInclusive` |
| `@DateRangeWhen` | 範囲内の日付・時刻であること（`@Future` / `@Past` に当たる） | `min`、`max`、`minInclusive`、`maxInclusive`、`format` |
| `@DigitsWhen` | 桁数の範囲内の数値であること（`@Digits` に当たる） | `integer`、`fraction` |

`@TrueWhen` / `@FalseWhen`、`@PatternWhen` / `@NotPatternWhen`、`@StringWhen` / `@NotStringWhen`、`@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen`、
`@NumberRangeWhen`、`@DateRangeWhen`、`@DigitsWhen` は、空の値（`null` と `""`）を valid として扱います。`oppositeWhenConditionNotSatisfied` で反対を検証するときも同じです。
入力を必須にしたい場合は、同じ条件の `@NotEmptyWhen`（`@TrueWhen` / `@FalseWhen` なら `@NotNullWhen`）を組み合わせてください
（[null・空文字の扱い](blank-handling.md)を参照）。

`@NumberRangeWhen` と `@DigitsWhen` は、`CharSequence` の値を `@BigDecimalString` と同じ上限で数値として読みます（[数値文字列の上限](field.md#数値文字列の上限)を参照）。
上限を超えた値は、反対を検証するときも NG です。

### 使用例

肯定・否定で対になっているもの（`@TrueWhen` と `@FalseWhen` など）は、まとめて1つの例を示します。
否定側は、検証の内容が逆になるだけで、書き方は同じです。
条件値には、簡単な `conditionValueBoolean` / `conditionValueState` を使います（条件値の詳細は [条件値の指定](#条件値の指定) を参照）。

#### @TrueWhen / @FalseWhen

```java
// クーポンコードを入力したとき、クーポン利用規約への同意（agreedToCouponTerms）は true であること
@TrueWhen(
    propertyPath = "agreedToCouponTerms",
    conditionPropertyPath = "couponCode",
    conditionValueState = ConditionValueState.NOT_EMPTY
)
public class OrderForm { ... }
```

#### @NullWhen / @NotNullWhen

```java
// 配送を希望するとき（needsDelivery が true のとき）、配送希望日（deliveryDate）は null でないこと
@NotNullWhen(
    propertyPath = "deliveryDate",
    conditionPropertyPath = "needsDelivery",
    conditionValueBoolean = true
)
public class OrderForm { ... }
```

#### @EmptyWhen / @NotEmptyWhen / @NotBlankWhen

```java
// 個人として申し込むとき（corporate が false のとき）、companyName は空であること
@EmptyWhen(
    propertyPath = "companyName",
    conditionPropertyPath = "corporate",
    conditionValueBoolean = false
)
public class ApplicationForm { ... }
```

`@NotBlankWhen` も同じ書き方です。`@NotBlank` と同じく、空白文字だけの文字列も空白として扱います。

#### @PatternWhen / @NotPatternWhen

```java
// 国内の住所のとき（domestic が true のとき）、postalCode は7桁の数字であること
@PatternWhen(
    propertyPath = "postalCode",
    regexp = "\\d{7}",
    description = "7桁の数字",
    conditionPropertyPath = "domestic",
    conditionValueBoolean = true
)
public class AddressForm { ... }
```

`description` を指定すると、エラーメッセージに正規表現の代わりにその文言が表示されます。
文言は `ValidationMessagesPatternDescriptions.properties` から探し、キーがなければ指定した文字列をそのまま表示します。
省略した場合は、正規表現がそのまま表示されます。

`regexp` は、`@Pattern` や `@PatternWithDescription` と同じく、値全体が一致する必要があります（全体一致）。
値の一部に一致すればよい場合は、`.*` で囲んでください（`.*[0-9]+.*` など）。

`regexp` はエンドユーザー入力に由来しうる値に対してマッチングされます。ネストした量指定子（例：`(a+)+`）のような、
破滅的バックトラッキングを起こしやすいパターンは避けてください。細工した入力に対してマッチングが指数時間かかることがあります。

#### @StringWhen / @NotStringWhen

```java
// 法人として申し込むとき（corporate が true のとき）、plan は "BUSINESS" または "ENTERPRISE" であること
@StringWhen(
    propertyPath = "plan",
    string = {"BUSINESS", "ENTERPRISE"},
    conditionPropertyPath = "corporate",
    conditionValueBoolean = true
)
public class ApplicationForm { ... }
```

エラーメッセージには `string` の値が表示されます（「〜場合は「BUSINESS」、「ENTERPRISE」のいずれかにしてください」）。
`valueDisplayStringPropertyPath` を指定すると、[conditionValueDisplayStringPropertyPath](#conditionvaluedisplaystringpropertypath--条件値の表示名)
と同じく、代わりにそのフィールドの値が表示されます（`string` の値が、画面ではラベルを表示しているコード値の場合などに使います）。

#### @ValueOfPropertyPathWhen / @NotValueOfPropertyPathWhen

```java
// パスワードを変更するとき（changesPassword が true のとき）、confirmPassword は newPassword と同じ値であること
@ValueOfPropertyPathWhen(
    propertyPath = "confirmPassword",
    valuePropertyPath = "newPassword",
    conditionPropertyPath = "changesPassword",
    conditionValueBoolean = true
)
public class AccountSettingsForm { ... }
```

エラーメッセージには `valuePropertyPath` の値が表示されます（「〜場合は「管理者」にしてください」）。
`valueDisplayStringPropertyPath` を指定すると、[conditionValueDisplayStringPropertyPath](#conditionvaluedisplaystringpropertypath--条件値の表示名)
と同じく、代わりにそのフィールドの値が表示されます（画面ではラベルを表示しているコード値の場合などに使います）。
`valuePropertyPath` のフィールドが `hideValue()` されている場合（パスワードなど）は、値の代わりに項目名が表示されます
（「〜場合は「新しいパスワード」と同じ値にしてください」。[Item](../item/item.md) を参照）。

#### @NumberRangeWhen

```java
// 分割払いのとき（installment が true のとき）、支払回数は 2 以上 24 以下であること
@NumberRangeWhen(
    propertyPath = "numberOfPayments",
    min = "2",
    max = "24",
    conditionPropertyPath = "installment",
    conditionValueBoolean = true
)
public class PaymentForm { ... }
```

`min` / `max` は `new BigDecimal(String)` で読みます。片方だけでも、両方でも指定できます。
既定では境界の値を含みます。含めない場合は `minInclusive = false` / `maxInclusive = false` を指定します。
対象のフィールドは数値（`BigDecimal`・`BigInteger`・`Long`・`Integer`・`Short`・`Byte`・`Double`・`Float`）か `CharSequence` です。
`CharSequence` は `@DecimalMin` と同じく数値として読み（カンマは取り除きません）、読めない値は NG です。
`oppositeWhenConditionNotSatisfied` を指定すると、条件が成立しないときは範囲外であることを検証します。

#### @DateRangeWhen

```java
// 予約するとき（reserves が true のとき）、予約日は明日以降であること
@DateRangeWhen(
    propertyPath = "reservationDate",
    min = "now+P1D",
    conditionPropertyPath = "reserves",
    conditionValueBoolean = true
)
public class ReservationForm { ... }
```

`min` / `max` には、ISO 8601 形式の日付・時刻（`"2025-04-01"`、`"2025-04-01T09:00:00"` など）か `"now"` を指定します。
`"now"` は、`LocalDate` なら今日、`LocalTime` なら現在時刻、それ以外は現在日時です。`@Future` と同じく、Jakarta Validation の `ClockProvider` から取ります。
`"now"` には ISO 8601 形式の期間を足せます（`"now+P1D"`：明日、`"now-P18Y"`：18年前、`"now+PT1H"`：1時間後）。

| 標準の制約 | `@DateRangeWhen` での書き方 |
| ---------- | ------------------------- |
| `@Future` | `min = "now", minInclusive = false` |
| `@FutureOrPresent` | `min = "now"` |
| `@Past` | `max = "now", maxInclusive = false` |
| `@PastOrPresent` | `max = "now"` |

対象のフィールドは `LocalDate`・`LocalDateTime`・`LocalTime`・`OffsetDateTime`・`ZonedDateTime`・`Instant`・`CharSequence` です。
`CharSequence` は `format`（既定は `yyyy-MM-dd`。`@DateString` と同じく厳密に読みます）で読み、書式に時刻があれば `LocalDateTime` として読みます。
この場合も、`min` / `max` は ISO 8601 形式で書きます。

`"now"` から片側だけの範囲の場合、メッセージは `@Future` などと同じ文になります（「〜場合は未来の日付にしてください」）。
期間付きの `"now"`（`"now+P1D"` など）は、計算した日時で表示します。日時は `T` を使わずに表示します（「2025-04-01 11:00:00」）。

#### @DigitsWhen

```java
// 外貨で支払うとき（foreignCurrency が true のとき）、金額は整数 7 桁以内、小数 2 桁以内であること
@DigitsWhen(
    propertyPath = "amount",
    integer = 7,
    fraction = 2,
    conditionPropertyPath = "foreignCurrency",
    conditionValueBoolean = true
)
public class PaymentForm { ... }
```

判定は `@Digits` と同じです（小数部の末尾の 0 は数えません）。対象のフィールドは `Number` か `CharSequence` です。

### 標準の制約との対応

Jakarta Validation の標準の制約に対応する When 系アノテーションは、次のとおりです。

| 標準の制約 | When 系アノテーション |
| ---------- | ------------------- |
| `@Null` / `@NotNull` | `@NullWhen` / `@NotNullWhen` |
| `@NotEmpty` | `@NotEmptyWhen`（反対は `@EmptyWhen`） |
| `@NotBlank` | `@NotBlankWhen` |
| `@AssertTrue` / `@AssertFalse` | `@TrueWhen` / `@FalseWhen` |
| `@Pattern` | `@PatternWhen` / `@NotPatternWhen` |
| `@Min` / `@Max` / `@DecimalMin` / `@DecimalMax` / `@Positive` / `@PositiveOrZero` / `@Negative` / `@NegativeOrZero` | `@NumberRangeWhen` |
| `@Future` / `@FutureOrPresent` / `@Past` / `@PastOrPresent` | `@DateRangeWhen` |
| `@Digits` | `@DigitsWhen` |
| `@Size` | なし（下記を参照） |
| `@Email` | なし（下記を参照） |

範囲は条件側でも使えます（[conditionValueRange](#conditionvaluerange--範囲) を参照）。

次のものは、意図して用意していません。

- **`@Email`**：正しいメールアドレスの基準はアプリによって異なり、`@PatternWhen` で書けるため。
- **`@Size`**：今のところ用意していません。文字列なら `@PatternWhen`（`regexp = ".{2,10}"` など）で書けます。
- **`@AssertTrueWithPropertyPath` の `false` 版**：`@FalseWhen` で書けるため。
- **条件側の桁数（`@Digits`）**：桁数で検証するかどうかを決める場面が考えにくいため。
- **複数項目の `@NotBlank`（`@AnyNotBlank` など）**：`@AnyNotEmpty` などで書けるため。要望があれば追加を検討します。

---

## 条件値の指定

`conditionPropertyPath` のフィールドがどういう状態のときにバリデーションを実行するかを、
次の属性のうちどれか1つで指定します。

| 条件 | 指定する属性 |
| ---- | ----------- |
| `null` であること | `conditionValueState = ConditionValueState.NULL` |
| `null` でないこと | `conditionValueState = ConditionValueState.NOT_NULL` |
| 空（null または空文字。`StringBuilder` などの `CharSequence` も長さ 0 なら空）であること | `conditionValueState = ConditionValueState.EMPTY` |
| 空でないこと | `conditionValueState = ConditionValueState.NOT_EMPTY` |
| `true` であること | `conditionValueBoolean = true` |
| `false` であること | `conditionValueBoolean = false` |
| 指定文字列のいずれかであること | `conditionValueString` |
| 正規表現に合致すること | `conditionValuePatternRegexp` |
| 別フィールドと同値であること | `conditionValuePropertyPath` |
| 数値・日付の範囲内であること | `conditionValueRange` |

これらの属性を複数同時に設定した場合や、いずれも設定しなかった場合はエラーになります。

### conditionValueState — null・空かどうか

```java
// note が空のとき、noteReason は空であること
@EmptyWhen(
    propertyPath = "noteReason",
    conditionPropertyPath = "note",
    conditionValueState = ConditionValueState.EMPTY
)
```

### conditionValueBoolean — true・false

`conditionPropertyPath` のフィールドは `boolean` / `Boolean` である必要があります。
`Boolean` の `null` は、`true` でも `false` でもない値として扱います（`conditionValueBoolean = true` なら条件を満たさず、
`conditionOperator = NOT_EQUAL_TO` を組み合わせると条件を満たします）。`null` であることを条件にする場合は `conditionValueState = ConditionValueState.NULL` を使います。

型が配列なのは「未指定」を表すためだけで、値は1つだけ指定します（`{true, false}` のように2つ以上指定するとエラーになります）。
`true` か `false`（`null` でない）であることを条件にする場合は `conditionValueState = ConditionValueState.NOT_NULL` を使います。

```java
// sendsMail が true のとき、mailAddress は空でないこと
@NotEmptyWhen(
    propertyPath = "mailAddress",
    conditionPropertyPath = "sendsMail",
    conditionValueBoolean = true
)
```

### conditionValueString — 指定文字列

指定した文字列と一致したときに条件が成立します。複数の文字列を指定すると、いずれかに一致したときに成立します。
`conditionPropertyPath` のフィールドは文字列（`String` などの `CharSequence`）である必要があります。

```java
// role が "ADMIN" のとき、adminCode は空でないこと
@NotEmptyWhen(
    propertyPath = "adminCode",
    conditionPropertyPath = "role",
    conditionValueString = "ADMIN"
)

// role が "ADMIN" または "OPERATOR" のとき、adminCode は空でないこと
@NotEmptyWhen(
    propertyPath = "adminCode",
    conditionPropertyPath = "role",
    conditionValueString = {"ADMIN", "OPERATOR"}
)
```

### conditionValuePatternRegexp — 正規表現

`conditionPropertyPath` のフィールドは文字列（`String` などの `CharSequence`）である必要があります。
値全体が正規表現に一致する必要があります（全体一致）。値の一部に一致すればよい場合は、`.*` で囲んでください。

`null` と `""` は通常の値として評価します。`null` はどの正規表現にも一致せず、`""` はそのまま正規表現と照合します。
そのため `conditionOperator = NOT_EQUAL_TO` では、値が `null` のときに条件を満たします
（[null・空文字の扱い](blank-handling.md)を参照）。

```java
// phone が携帯電話番号のとき、smsConsentAgreed は true であること
@TrueWhen(
    propertyPath = "smsConsentAgreed",
    conditionPropertyPath = "phone",
    conditionValuePatternRegexp = "^(070|080|090).*",
    conditionValuePatternDescription = "携帯電話番号"
)
// → 「電話番号」が「携帯電話番号」に合致する場合は〜
```

`conditionValuePatternDescription` には、エラーメッセージに正規表現の代わりに表示する利用者向けの説明文を指定します。
省略すると正規表現がそのまま表示されます（上の例なら「電話番号」が「^(070|080|090).*」に合致する場合は〜）。
役割は `@PatternWithDescription` の `description` と同じで、
`ValidationMessagesPatternDescriptions.properties` に定義したキーを指定すると、ロケールに応じた説明文が表示されます。
キーが存在しない場合は、指定した文字列がそのまま表示されます
（[@PatternWithDescription](pattern-with-description.md) を参照）。
`item_names.properties` のキーは使われません。

`regexp` と同じく、破滅的バックトラッキングを起こしやすいパターンは避けてください
（[@PatternWhen / @NotPatternWhen](#patternwhen--notpatternwhen) を参照）。

### conditionValuePropertyPath — 別フィールドの値

別のフィールドの値と一致したときに条件が成立します。別のフィールドが配列の場合は、いずれかの要素と一致したときに成立します。

```java
// 利用開始日（startDate）が申込日（applicationDate）と同じとき（申込当日から利用を開始するとき）、
// 即日開始への同意（agreedToSameDayStart）は true であること
@TrueWhen(
    propertyPath = "agreedToSameDayStart",
    conditionPropertyPath = "startDate",
    conditionValuePropertyPath = "applicationDate"
)
```

エラーメッセージには、別のフィールドの値が表示されます。
別のフィールドが `hideValue()` されている場合（パスワードなど）は、代わりに項目名が表示されます（[Item](../item/item.md) を参照）。

### conditionValueRange — 範囲

`@ConditionRange` で指定した範囲内のときに条件が成立します（`conditionOperator = NOT_EQUAL_TO` なら範囲外のとき）。
`min`・`max` のどちらか、または両方を指定します。既定では境界の値を含みます（`minInclusive` / `maxInclusive`）。

```java
// 年齢が 18 以上 65 未満のとき、職業は空でないこと
@NotEmptyWhen(
    propertyPath = "occupation",
    conditionPropertyPath = "age",
    conditionValueRange = @ConditionRange(min = "18", max = "65", maxInclusive = false)
)

// 生年月日が 18 年前以前のとき（成人のとき）、保護者の同意は不要（null）であること
@NullWhen(
    propertyPath = "parentConsent",
    conditionPropertyPath = "birthDate",
    conditionValueRange = @ConditionRange(max = "now-P18Y")
)
```

数値の範囲か日付の範囲かは、`conditionPropertyPath` のフィールドの型で決まります。範囲の書き方は `@NumberRangeWhen` / `@DateRangeWhen` と同じです（`"now"` も使えます）。
`CharSequence` のフィールドは、範囲が数値なら数値として、そうでなければ ISO 8601 形式の日付（日時）として読みます。
`conditionValuePatternRegexp` と同じく、`null` と読めない値（`""` など）は範囲内ではないので、`NOT_EQUAL_TO` では `null` のときに条件が成立します。
[上限](field.md#数値文字列の上限)を超えた数値文字列（`1E999999999` など）も読めない値です。
メッセージでは、`"now"`（期間付きを含む）は計算した日時で表示します（「「生年月日」が2007-04-01以前の場合は〜」）。

---

## その他の機能

### conditionOperator — 条件の反転

| `ConditionOperator` | 意味 |
| ------------------- | ---- |
| `EQUAL_TO`（デフォルト） | 条件が成立するとき validate する |
| `NOT_EQUAL_TO` | 条件が成立しないとき validate する |

```java
// confirmed が true でないとき、reason は空でないこと
@NotEmptyWhen(
    propertyPath = "reason",
    conditionPropertyPath = "confirmed",
    conditionValueBoolean = true,
    conditionOperator = ConditionOperator.NOT_EQUAL_TO
)
```

### oppositeWhenConditionNotSatisfied — 条件不成立時に反対の検証を行う

`oppositeWhenConditionNotSatisfied` を `true` にすると、条件が成立しないときに、反対の内容を検証します。
デフォルトは `false` で、条件が成立しないときは検証しません。

| アノテーション | 条件が成立しないときの検証 |
| ------------- | -------------------------- |
| `@TrueWhen` | `false` であること |
| `@FalseWhen` | `true` であること |
| `@NullWhen` | `null` でないこと |
| `@NotNullWhen` | `null` であること |
| `@EmptyWhen` | 空でないこと |
| `@NotEmptyWhen` | 空であること |
| `@PatternWhen` | 正規表現に合致しないこと |
| `@NotPatternWhen` | 正規表現に合致すること |
| `@StringWhen` | 指定文字列のいずれでもないこと |
| `@NotStringWhen` | 指定文字列のいずれかであること |
| `@ValueOfPropertyPathWhen` | 別フィールドと異なること |
| `@NotValueOfPropertyPathWhen` | 別フィールドと同値であること |

```java
// sendsMail が true のとき mailAddress は空でなく、それ以外のときは空であること
@NotEmptyWhen(
    propertyPath = "mailAddress",
    conditionPropertyPath = "sendsMail",
    conditionValueBoolean = true,
    oppositeWhenConditionNotSatisfied = true
)
// → 「メールアドレス」は、「メール送信」がtrueの場合は空欄以外、それ以外の値の場合は空欄にしてください。
```

### conditions — 複数条件（AND）

条件を2つ以上指定したい場合は、`conditionPropertyPath` などの `condition*` 属性の代わりに
`conditions` に `@Condition` を並べて指定します。**すべての条件が成立したとき**（AND）にバリデーションが実行されます。

```java
@NotEmptyWhen(propertyPath = "otherTypeDetail", conditions = {
    @Condition(propertyPath = "type", valueString = "OTHER"),
    @Condition(propertyPath = "status", valueState = ConditionValueState.NOT_EMPTY)})
// → 「種別」が「OTHER」で、かつ「ステータス」が空欄以外の場合は空欄以外にしてください
```

`@Condition` の属性は、`condition` 接頭辞を外した名前で When系アノテーションの同名属性と同じ意味を持ちます
（`propertyPath`、`operator`、`valueString`、`valuePatternRegexp`、`valuePatternDescription`、
`valuePropertyPath`、`valueBoolean`、`valueState`、`valueDisplayStringPropertyPath`）。

- `conditions` と `conditionPropertyPath` などの `condition*` 属性を同時に指定するとエラーになります。
  いずれも指定しなかった場合もエラーです。
- OR 条件は指定できません（Java のアノテーションは自分自身を入れ子にできないため、任意の論理式は表現できません）。
  OR にしたい場合は、When系アノテーションを複数付けてください。
- `oppositeWhenConditionNotSatisfied` を `true` にした場合、「すべての条件が成立した」以外のとき
  （いずれか1つでも不成立のとき）に反対の内容を検証します。

### conditionValueDisplayStringPropertyPath — 条件値の表示名

`conditionValueString` / `conditionValuePropertyPath` を使う場合に、エラーメッセージに表示する条件値の代わりに、
別のフィールドの値を表示します。省略すると、条件値（指定した文字列や別フィールドの値）がそのまま表示されます。

表示する値は、`messages` / `item_names` / `enum_names` / `constants` の properties ファイルからキーとして探し、
キーがなければ値をそのまま表示します。

```java
@NotEmptyWhen(
    propertyPath = "cancelReason",
    conditionPropertyPath = "status",
    conditionValueString = "9",
    conditionValueDisplayStringPropertyPath = "cancelledStatusName"  // 値は "取消"
)
// 省略時 → 「ステータス」が「9」の場合は〜
// 指定時 → 「ステータス」が「取消」の場合は〜
```

条件値が複数ある場合は、表示名のフィールドを条件値と同じ数・同じ順番の配列にします。
複数の条件値をまとめた表示名を 1 つだけ表示したい場合は、配列にせず 1 つの値にすることもできます。
表示名の数が条件値の数とも 1 とも異なる場合は、設定の誤りとして、エラーメッセージを作るときに例外になります
（表示名と条件値の対応、つまり順番まではチェックできません）。
`@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen`、`@StringWhen` / `@NotStringWhen` の `valueDisplayStringPropertyPath` も同じです。
