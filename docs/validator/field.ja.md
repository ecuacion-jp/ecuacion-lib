# その他のフィールドバリデーター

## 概要

フィールドレベルで個別のフィールドに付与するバリデーターです。

---

## 文字列フォーマット系

文字列として保持された値が特定の型に変換可能かを検証します。

| アノテーション | 検証内容 |
| ------------- | -------- |
| `@IntegerString` | `int` の範囲内の整数文字列であること |
| `@LongString` | `long` の範囲内の整数文字列であること |
| `@BigDecimalString` | `BigDecimal` に変換可能な数値文字列であること（小数も可） |
| `@DateString` | `format` で指定した形式（デフォルト `yyyy-MM-dd`）の日付文字列であること |
| `@BooleanString` | `true` / `false` に変換可能な文字列であること |

```java
public class SearchForm {
    @IntegerString
    private String page;

    @BigDecimalString
    private String price;

    @DateString(format = "yyyy/MM/dd")
    private String orderDate;

    @BooleanString
    private String includeArchived;
}
```

数値系のバリデーターは、カンマを取り除いてからチェックするので、`1,234` も有効です（カンマの位置はチェックしません）。

### 数値文字列の上限

`@BigDecimalString` は、`new BigDecimal(String)` で読める文字列（`1.5`、`-0.5`、`+1`、`1E3` など）を、次の上限の範囲で受け付けます。

| 上限 | 値 | 無効になる値の例 |
| ---- | ---- | ---- |
| 文字数（カンマを取り除いた後） | 1,000 文字まで | 1,001 桁の数値 |
| スケールの絶対値 | 1,000 まで | `1E1001`、`1E-1001`、`1E999999999` |

値はエンドユーザーが送るもので、長い数値文字列の読み込みには長さの2乗に比例した時間がかかります（数十万桁で数秒）。
`1E999999999` のように指数が大きい数値は読み込み自体は速いものの、検証後にアプリで変換すると（`toPlainString()` や `setScale(2)` など）メモリや時間を使い切ります。
上限は、こうした値を受け付けないためのものです。実用上の数値よりはるかに大きいので、設定では変えられません。

同じ上限は、文字列を数値として読むすべての箇所に適用されます。
[比較バリデーター](comparison.md)の `typeConversionFromString = NUMBER`、[条件付きバリデーター](when.md)の `@NumberRangeWhen`・`@DigitsWhen`・`conditionValueRange` です。
上限を超えた値は、数値でない値と同じ扱いになります。

なお、Jakarta Validation（Hibernate Validator）の `@DecimalMin` / `@DecimalMax` / `@Digits` には、`CharSequence` に対するこのような上限はありません。
これらを使う場合は、リクエストのサイズを制限してください（Spring Boot の `server.tomcat.max-http-form-post-size` など）。

`@DateString` は日付を厳密に解釈します。`2026-02-30` や `2026-13-01` のように存在しない日付は無効です。
`format` は `DateTimeFormatter` のパターンで、年は `yyyy` と `uuuu` のどちらでも指定できます。

---

## SizeString — 文字列長

文字列の長さが指定範囲内であることを検証します（標準の `@Size` の文字列版）。

```java
@SizeString(min = 1, max = 100)
private String name;
```

| 属性 | 説明 | デフォルト |
| ---- | ---- | ---------- |
| `min` | 最小文字数 | `0` |
| `max` | 最大文字数 | `Integer.MAX_VALUE` |

---

## EnumElement — Enum 値チェック

指定した Enum の要素として有効な値（`name()`）であることを検証します。

```java
@EnumElement(enumClass = StatusEnum.class)
private String status;
```

`"ACTIVE"`, `"INACTIVE"` などの文字列が `StatusEnum` に定義されているかを確認します。

---

## パス存在チェック系 — ファイル／ディレクトリの存在確認

`String`、`java.io.File`、`java.nio.file.Path` の値が、実際にファイルシステム上に存在するパスを指しているかを検証します。

| アノテーション | 検証内容 |
| ------------- | -------- |
| `@FileExists` | 既存の通常ファイルを指していること（ディレクトリの場合はNG） |
| `@DirExists` | 既存のディレクトリを指していること（通常ファイルの場合はNG） |
| `@PathExists` | 既存のファイルまたはディレクトリを指していること（どちらでもOK） |

```java
public class ImportForm {
    @FileExists
    private String sourceFilePath;

    @DirExists
    private Path outputDir;
}
```

**信頼できない（エンドユーザー由来の）入力を受けるフィールドには付与しないでください。** 検証の成否がリクエストごとに観測可能なため、攻撃者はこれをオラクルとして使い、サーバーのファイルシステム上に存在するパスを列挙できてしまいます（例：`/etc/passwd` や内部アプリケーションパスの探索）。設定値や管理者が入力したパスなど、信頼できる入力にのみ使用してください——上記の `ImportForm` の例も、`sourceFilePath` / `outputDir` が運用担当者由来の値である場合にのみ現実的な使い方であり、一般公開のアップロードフォームからの値には使うべきではありません。

---

## FileExtension — ファイル拡張子チェック

`String`、`java.io.File`、`java.nio.file.Path` の値のファイル名の拡張子が、指定したものと一致するかを検証します。

```java
@FileExtension("xlsx")
private String uploadedFileName;
```

- 拡張子は先頭のドットありなしどちらでも指定可能です（`"xlsx"` と `".xlsx"` は同じ扱い）。
- 大文字小文字は区別しません（`@FileExtension("xlsx")` に対して `"report.XLSX"` は一致扱い）。
- 拡張子が存在しないファイル名（例：`"report"`）はNGです。

---

## ElementsNotEmpty — 配列・コレクションの非空チェック

配列・`Collection`・`Map` のフィールドが1件以上の要素を持つことを検証します。

```java
@ElementsNotEmpty
private List<String> tags;
```

`null`、および要素数 `0` の配列・`Collection`・`Map` は、いずれも NG です。

判定は `@NotEmpty` でもできますが、`@NotEmpty` のメッセージは文字列と共通です。
`@ElementsNotEmpty` は、配列・コレクション向けのメッセージを出すために用意しています。
`ecuacion-lib-validation-business-messages` を使う場合、`@NotEmpty` は入力欄向けの文言（「入力必須です」）、
`@ElementsNotEmpty` は一覧向けの文言（「最低1件は必須です」）になります。
文字列には `@NotEmpty`、配列・コレクション・`Map` には `@ElementsNotEmpty` を使ってください。
