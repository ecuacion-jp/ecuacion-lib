# LocaleUtil・ロケール未指定時の扱い

`LocaleUtil`（`jp.ecuacion.lib.core.util.LocaleUtil`）は、ロケールが指定されなかったときに使うロケール（フォールバックロケール）を返すユーティリティクラスです。
このページでは、ecuacion-lib の各 API でロケールを省略したり `null` を渡したりしたときの扱いをまとめます。

---

## ロケール未指定時のルール

| 対象 | ロケールを省略・`null` にしたとき | 例 |
| ---- | ---- | ---- |
| ユーザーに見えうる値 | `LocaleUtil.getFallbackLocale()` | `PropertiesFileUtil` の `getXxx(...)`（ファイルの選択・引数のフォーマット・`#{...}` の参照の解決）、`ExceptionUtil#getMessageList`、`EnumUtil#getEnumInfo` / `getListForHtmlSelect` の表示名 |
| ログ出力専用の値 | `Locale.ROOT` | `ExceptionLogUtil`、`LogUtil` などのエラーログ |
| ロケールを持たないもの | ロケールは使わない | `application.properties`、`hasXxx(...)` によるキーの存在確認 |

ログ出力専用の値は、どのロケールの環境で動かしても同じ文言になるよう、`Locale.ROOT`（`messages.properties` のようなロケールなしのファイル）に固定しています。
特定の言語（英語など）に固定しないのは、ロケールなしのファイルに何語を書くかを利用者が決められるようにするためです。

なお、`StringUtil#toNumberWithGroupingSeparators(String)` のように、ロケールを取らないオーバーロードが `Locale.ROOT` 固定であることを明示している API もあります。
これは `null` の扱いではなく、実行環境のロケールに結果が左右されないよう、あえて固定しているものです。
ロケールに合わせたい場合は、ロケールを引数に取るオーバーロードを使ってください。

---

## getFallbackLocale — フォールバックロケール

```java
Locale locale = LocaleUtil.getFallbackLocale();
```

既定では `Locale.getDefault()`（JVM のデフォルトロケール）を返します。
これは、ロケールを省略すると JVM のデフォルトロケールを使う、という Java の標準 API（`ResourceBundle.getBundle(String)` など）の慣習に合わせたものです。

`application.properties` に次の設定をすると、`Locale.ROOT` を返します。

```properties
jp.ecuacion.locale.use-root=true
```

| アプリケーションの種類 | 推奨する設定 | 理由 |
| ---- | ---- | ---- |
| クライアント側で動くアプリケーション | 設定しない（`false`） | JVM のデフォルトロケールが、そのまま利用者のロケールになるため |
| サーバー側で動くアプリケーション（Web・バッチなど） | `true` | サーバーのロケールは利用者のロケールと関係がなく、OS の設定や `-Duser.language` によって表示が変わってしまうため |

サーバー側のアプリケーションで利用者のロケールに合わせて表示したい場合は、リクエストなどから得たロケールを明示的に渡してください。
