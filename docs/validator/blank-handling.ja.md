# ecuacion-libのvalidatorにおけるnull・空文字の扱い

## 概要

`ecuacion-lib-validation` のバリデータは、空の値（`null` と `""`）を次のルールで扱います。

| バリデータ | 空の値（`null` / `""`） |
| --- | --- |
| 形式や値そのものを検証するバリデータ（`@PatternWithDescription`、`@IntegerString`、`@LessThan` など） | **valid** |
| 条件付きバリデータ（`@XxxWhen`）のうち値そのものを検証するもの（`@TrueWhen` / `@FalseWhen`、`@PatternWhen`、`@StringWhen`、`@ValueOfPropertyPathWhen` と、それぞれの `Not` 版、`@NumberRangeWhen`、`@DateRangeWhen`、`@DigitsWhen`） | **valid**（条件を満たすときも、反対を検証するときも） |
| 空かどうかを検証することが目的のバリデータ（`@NotEmptyWhen` / `@EmptyWhen` / `@NotNullWhen` / `@NullWhen` / `@NotBlankWhen`、`@AllOrNoneEmpty` など） | 目的どおりに検証する |

入力を必須にしたい場合は、`@NotEmpty`（条件付きバリデータなら、同じ条件の `@NotEmptyWhen` / `@NotNullWhen`）を組み合わせてください。

条件付きバリデータの条件側では、`null` と `""` を通常の値として評価します
（[条件付きバリデータの条件側](#条件付きバリデータの条件側)を参照）。

`""` を valid として扱うのは、Jakarta Validation 標準とは異なる設計です。理由は以下のとおりです。

---

## 標準の @Pattern との違い

標準の `@Pattern` は `null` を valid とする一方、`""` は invalid 扱いです。
一方で、ecuacion-lib の独自バリデータである `@PatternWithDescription` は、`null` に加えて `""` も valid 扱いです。

| 値 | 標準 `@Pattern` | ecuacion-lib `@PatternWithDescription` |
| ---- | --------------- | ------------------------- |
| `"abc123"`<br>（正規表現一致） | ✅ valid | ✅ valid |
| `"ABC"`<br>（正規表現不一致） | ❌ invalid | ❌ invalid |
| `null` | ✅ valid | ✅ valid |
| `""` | ❌ **invalid** | ✅ **valid** |

---

## 空文字を valid にする理由

Web アプリケーションでは `null` と `""` には意味の違いがあります。

- `""` ＝ 画面に項目があり、ユーザーが未入力のまま送信した
- `null` ＝ そもそも画面に項目がない（送信データに含まれていない）

ユーザーが未入力で送信した場合に `@Pattern` が invalid を返すと、
「形式が不正です」というエラーが表示されます。
しかし、必須項目であれば本来あるべきエラーは「入力必須です」（`@NotEmpty` によるもの）ですし、
必須項目でない場合はエラーは発生しないのが正しい挙動です。

空文字で submit されてきた文字列を一括で `null` に変換することもできますが、
それでは画面に項目があっての未入力と、そもそも項目がない場合の区別がつけられません。

たとえば、送信された値のうち `null` でない項目だけを DB に反映する更新処理があるとします。
画面にない項目（権限で非表示にした項目や `disabled` の項目）の DB の値を残すための作りです。
ここで `""` を `null` に変換してしまうと、ユーザーが画面で値を消して保存しても `null` になり、更新されません。
つまり、画面で消した値が DB から消えなくなります。

そのため、書式チェック系のバリデータは未入力（`""`）に反応すべきではありません。

この方針は、画面からの入力を検証することを前提にしています。
REST API のように画面を経由しない入力では、`""` も送り手が意図して送った値なので、invalid として扱いたい場合もあります。

その場合は、`@NotEmpty` などと組み合わせれば空文字を invalid にできます。
`null` は valid のまま `""` だけを invalid にしたい場合は、`@Size(min = 1)` を組み合わせます。

```java
@Size(min = 1)
@PatternWithDescription(regexp = "[0-9]+")
private String code;  // "" → @Size の違反、null → valid
```

逆に、空文字を invalid とするバリデータを、空文字を valid としたい状況で使うことはできません。
空文字を valid としておけば、組み合わせによってどちらの状況にも対応できます。

---

## 条件付きバリデータ（@XxxWhen）

条件付きバリデータ（`@XxxWhen`）のうち値そのものを検証するものも、同じく空の値（`null` と `""`）を valid として扱います。
対象は `@TrueWhen` / `@FalseWhen`、`@PatternWhen` / `@NotPatternWhen`、`@StringWhen` / `@NotStringWhen`、`@ValueOfPropertyPathWhen` / `@NotValueOfPropertyPathWhen`、`@NumberRangeWhen`、`@DateRangeWhen`、`@DigitsWhen` です。
条件を満たすときだけでなく、`oppositeWhenConditionNotSatisfied` で反対を検証するときも同じです。
`@TrueWhen` / `@FalseWhen` が `null` を valid として扱うのは、Jakarta Validation の `@AssertTrue` / `@AssertFalse` と同じです。

条件を満たすときに入力を必須にしたい場合は、同じ条件の `@NotEmptyWhen`（`@TrueWhen` / `@FalseWhen` なら `@NotNullWhen`）を組み合わせてください。
空の入力には「…のいずれかである必要があります」ではなく、必須のメッセージが表示されます。

```java
@StringWhen(propertyPath = "accountType", string = {"ADMIN", "OPERATOR"},
    conditionPropertyPath = "role", conditionValueState = ConditionValueState.NOT_EMPTY)
@NotEmptyWhen(propertyPath = "accountType",
    conditionPropertyPath = "role", conditionValueState = ConditionValueState.NOT_EMPTY)
```

`@NotEmptyWhen` / `@EmptyWhen` などは、空かどうかを検証することが目的なので、ここには含みません。

---

## 条件付きバリデータの条件側

ここまでのルールは、検証対象の値についてのものです。
条件付きバリデータの条件側（`conditionPropertyPath`）では、`null` と `""` を特別扱い**せず**、通常の値として評価します。
条件は入力値の検証ではなく、検証を行うかどうかを決めるものなので、上の理由は当てはまらないためです。

- `conditionValueString`：`null` と `""` を通常の値として比べます。
- `conditionValueBoolean`：`null` は `true` でも `false` でもありません。
- `conditionValuePatternRegexp`：`null` はどの正規表現にも一致せず、`""` はそのまま正規表現と照合します。

空の値を条件にしたい場合は、`conditionValueState = NULL` / `EMPTY` で明示してください。
条件側の値が空のときは検証しないようにしたい場合は、`conditions` に `conditionValueState = NOT_EMPTY` の条件を追加してください。
