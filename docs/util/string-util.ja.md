# StringUtil

`StringUtil`（`jp.ecuacion.lib.core.util.StringUtil`）は文字列操作のユーティリティクラスです。
Apache Commons Lang の `StringUtils` が提供するメソッドとは重複しないものを実装しています。
`StringUtils` にない操作が必要な場合はこちらを使用してください。

null や空文字の扱いは、基本的に `StringUtils` と同様の挙動を目指しています（空文字を渡すと空文字を返す、など）。
ただし、ecuacion-lib は JSpecify を導入し `@NullMarked` を基本としているため、戻り値に `null` は返しません。
そのため、`StringUtils` では `null` を返すような場合でも、`StringUtil` では引数に `null` を渡すと `NullPointerException` になります。

---

## ケース変換

### snake_case → lowerCamelCase / UpperCamelCase

```java
StringUtil.getLowerCamelFromSnake("user_name");              // "userName"
StringUtil.getLowerCamelFromSnake("VALIDATION_MESSAGES_JA"); // "validationMessagesJa"
StringUtil.getUpperCamelFromSnake("user_name");              // "UserName"
```

`getLowerCamelFromSnake` は以下の入力形式に対応します。

| 入力例 | 出力例 |
| --- | --- |
| `user_name` | `userName` |
| `VALIDATION_MESSAGES_JA` | `validationMessagesJa` |
| `ValidationMessages_ja` | `validationMessagesJa` |

先頭または末尾に `_` がある文字列、`__`（連続アンダースコア）を含む文字列は
`RuntimeException` をスローします。

### camelCase → lower_snake_case

```java
StringUtil.getLowerSnakeFromCamel("userName"); // "user_name"
StringUtil.getLowerSnakeFromCamel("UserName"); // "user_name"
```

---

## 数値フォーマット

数値の文字列に桁区切りを付けます。

```java
StringUtil.toNumberWithGroupingSeparators("1234567");    // "1,234,567"
StringUtil.toNumberWithGroupingSeparators("1234567.50"); // "1,234,567.50"

StringUtil.toNumberWithGroupingSeparators("1234567.50", Locale.GERMANY); // "1.234.567,50"
```

ロケールを指定しない場合は、デフォルトロケールによらず、桁区切りは `,`、小数点は `.` になります。
ロケールを省略したときの一般的なルール（[`LocaleUtil.getFallbackLocale()` を使う](locale-util.md)）とは異なり、実行環境によって結果が変わらないよう、あえて `Locale.ROOT` に固定しています。
ロケールを指定すると、そのロケールの桁区切り・小数点を使います。

整数・小数のどちらも扱え、桁数の上限はありません。小数点以下の桁数は入力のまま保持します（丸めません）。

---

## 区切り文字列の生成

複数の文字列を区切り文字で結合します。

```java
List<String> items = List.of("apple", "banana", "cherry");

// 区切り文字のみ
StringUtil.getSeparatedValuesString(items, ", ");
// → "apple, banana, cherry"

// 各要素を囲む文字を指定
StringUtil.getSeparatedValuesString(items, ", ", "'");
// → "'apple', 'banana', 'cherry'"

// 左右で異なる囲み文字
StringUtil.getSeparatedValuesString(items, ", ", "[", "]");
// → "[apple], [banana], [cherry]"
```

配列（`String[]`）を引数に取るオーバーロードも同様のシグネチャで使用できます。

区切り文字・囲み文字に `null` を渡したり、要素に `null` が含まれていたりすると `NullPointerException` になります
（`StringUtils#join` のように `null` の要素を空文字として結合したりはしません。データの欠落に気づけなくなるためです）。
区切り文字・囲み文字が不要な場合は `""` を渡し、`null` の要素を空として扱いたい場合は、呼び出す前に
`x == null ? "" : x` のように明示的に変換してください。`getCsv` / `getCsvWithSpace` も同様です。

### CSV

```java
StringUtil.getCsv("a", "b", "c");          // "a,b,c"
StringUtil.getCsvWithSpace("a", "b", "c"); // "a, b, c"
```

`getCsvWithSpace` はログ出力やコード生成など、読みやすさが重要な場面向けです。

---

## null / 空文字判定

```java
StringUtil.isObjectNullOrEmpty(null);   // true
StringUtil.isObjectNullOrEmpty("");     // true
StringUtil.isObjectNullOrEmpty("abc"); // false
StringUtil.isObjectNullOrEmpty(new StringBuilder()); // true
StringUtil.isObjectNullOrEmpty(123);   // false（CharSequence 以外の型は常に false）
```

`Object` 型の値が `null` または長さ 0 の `CharSequence`（空文字列など）かを確認します。
`@NotEmpty` と同じく、`String` に限らず `CharSequence` を対象とします。
リフレクションで取得したフィールド値の判定など、型が `Object` の場合に使います。
