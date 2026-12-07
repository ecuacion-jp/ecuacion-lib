# ConstraintViolation

## 概要

`ConstraintViolation` は、Jakarta Validation（旧 Bean Validation）によるバリデーション結果を表すクラスです。
Jakarta Validation アノテーション（`@NotNull`、`@Size` など）を付与したオブジェクトを検証すると、
違反ごとに `ConstraintViolation` が生成されます。

ecuacion-lib では `violations.addAll()` でこの結果を `Violations` に追加します。

---

## violations.addAll() — ConstraintViolation の追加

Jakarta Validation で検証すると `Set<ConstraintViolation<T>>` が返されます。
これを `violations.addAll()` で追加します。

```java
Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
violations.addAll(validator.validate(someForm));
```

バリデーショングループを指定する場合:

```java
violations.addAll(validator.validate(someForm, GroupA.class, GroupB.class));
```

---

## Violations.validate() — ショートハンド

上記の検証と追加をまとめたショートハンドです。

```java
// 標準の書き方
violations.addAll(validator.validate(someObject));

// 同等のショートハンド
violations.validate(someObject);
violations.validate(someObject, GroupA.class);  // グループ指定
```

---

## メソッドバリデーションの違反

Jakarta Validation には、Bean の検証のほかに、メソッドやコンストラクタの引数・戻り値の検証
（メソッドバリデーション、`ExecutableValidator`）があります。Spring の `@Validated` を付けたサービスや、
Spring MVC の controller の引数の検証は、この仕組みを使っています。

```java
@Validated
@Service
public class BookingService {
  public void register(@Valid BookingForm form, @NotBlank String note) { ... }
}
```

メソッドバリデーションの違反は、root bean がメソッドを持つオブジェクト（上の例では `BookingService`）で、
パスが「メソッド名.引数名.項目」（`register.form.checkIn` など）になります。
ecuacion-lib はこの違反も、Bean の検証の違反と同じように扱います。
`ExceptionUtil.getMessageList` には、Spring の `ConstraintViolationException` や違反の `Set` をそのまま渡せます。

```java
try {
  bookingService.register(form, note);
} catch (ConstraintViolationException ex) {
  List<String> messages = ExceptionUtil.getMessageList(ex, locale, true);
}
```

違反は、次のように項目に結び付けられます。

| 違反の場所 | 項目 | 項目名のキー（`itemNameKey`）の例 |
| --- | --- | --- |
| `@Valid` を付けた引数・戻り値の Bean の中（`List<@Valid Form>` などの要素も含む） | その Bean の項目（Bean の検証と同じ） | `bookingForm.checkIn` |
| 引数そのものに付けた制約（`@NotBlank String note`） | その引数 | `bookingService.note` |
| 上記以外（戻り値そのもの、複数の引数にまたがる制約、`List<@NotBlank String>` などの値の要素、コンストラクタの引数） | なし（項目名なしのメッセージになる） | — |

引数名は、クラスを `-parameters` 付きでコンパイルしたときだけ取得できます。付けていない場合は `arg1` のような名前になり、
項目名のキーは `bookingService.arg1` になります（Spring Boot の `spring-boot-starter-parent` を使っている場合は、
`-parameters` が付いています）。

違反を自分で Bean の検証の形に変換したい場合は、`ConstraintViolationUtil.toBeanViolation` を使います。
