# propertyPathのリネーム対策

## 概要

クラスレベルバリデータ（`@XxxWhen`、`@GreaterThan`/`@LessThan`、`@AnyNotNull` など）は、
`propertyPath`・`conditionPropertyPath`・`conditionValuePropertyPath`・`baselinePropertyPath` といった
文字列属性でフィールド（またはフィールドが存在しない場合は getter）を参照します。これらの文字列はバリデーション実行時にリフレクションで解決されるため、
参照先のフィールド名が変更されてもコンパイラは検知できません。Java のアノテーション属性はコンパイル時定数
でなければならず、メソッド参照や `KProperty` のような型安全なフィールド参照をここで使うことはできません。

このページでは、それでも早期に `propertyPath` の壊れを検知するための実践的な3つの方法を紹介します。

---

## 対策1: アノテーション付与クラスごとに1件のバリデーションテストを書く

上記の文字列はすべて、フィールドの値の中身に関係なく、`validate()` 呼び出しのたびに無条件で解決されます。
`ClassValidator.internalIsValid` はバリデータ本体のロジックに渡す前に全ての `propertyPath` を解決しますし、
`ValidateWhenValidator.getSatisfiesCondition` も同様に `conditionPropertyPath`（および
`VALUE_OF_PROPERTY_PATH` 使用時の `conditionValuePropertyPath`）を解決します。これらの文字列がもはや実在
するフィールドを指していない場合、テストデータの中身とは無関係に、解決処理自体が `RuntimeException` を
throw します。

つまり、対象クラスのインスタンスに対して `Validator#validate` を1回呼ぶだけのテストを書いておけば、
リネームを検知できます。テストが通り続けている限り、そのクラスのアノテーションが参照する全ての
`propertyPath` は実在するフィールド（または getter）に解決できている、ということになります。

```java
class UserProfileValidationTest {

  @Test
  void validatorPropertyPathsResolve() {
    Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    // テストデータの中身は無関係。UserProfile のアノテーションが参照する
    // propertyPath / conditionPropertyPath / conditionValuePropertyPath を
    // 一通り解決させ、リネーム時にビルドを壊すためだけのテスト。
    validator.validate(new UserProfile());
  }
}
```

注意点:

- テストデータの値そのものに意味はなく、フィールド解決を発生させることだけが目的です。
- クラス上のアノテーションが `groups` を指定している場合、`validate()` 呼び出し時にそのグループを
  明示的に渡す必要があります。渡さないとそのアノテーションはスキップされ、`propertyPath` も解決されません。
- クラスごとに1テストで十分です。1回の `validate()` 呼び出しでそのクラスの全 `propertyPath` がまとめて
  解決されるため、アノテーションのインスタンスごとにテストを分ける必要はありません。

---

## 対策2: コンパイル時にチェックされるフィールド名定数を使う

フィールド名を生の文字列リテラルで書く代わりに、生成された定数（Lombok の `@FieldNameConstants` や、
自前で作成した定数クラスなど）経由で参照します。こうしておけば、上記のテストが実行されるより前の
コンパイル時点で、リネームによる参照切れを検知できます。

```java
@FieldNameConstants
public record UserProfile(String name, Dept dept) {}

@NotEmptyWhen(
    propertyPath = UserProfile.Fields.name,
    conditionPropertyPath = "...",
    ...
)
```

ネストしたパス（例: `"dept.name"`）の場合、定数参照にできるのは各セグメントのみで、`.` 区切り自体は
リテラルのままになります。

```java
propertyPath = UserProfile.Fields.dept + "." + Dept.Fields.name
```

なお、[ecuacion-tool-code-generator](https://github.com/ecuacion-jp/ecuacion-tool-code-generator) で生成した Entity や Record にも、
Lombok と同様の `Fields` クラスが自動生成されるので、それを使うこともできます（例: `UserRecord.Fields.USER_NAME`）。

Lombok の `@FieldNameConstants` の定数を使う場合、同じアノテーションを複数並べる（`@NotEmptyWhen` を2つ書くなど）と、
コンパイルエラーになります。これは Lombok の制約で、ecuacion-lib を使わなくても同じです。
複数並べるときは、コンテナのアノテーション（`@NotEmptyWhen` なら `@NotEmptyWhen.NotEmptyWhenList`）で囲んで書いてください。

```java
@FieldNameConstants
@NotEmptyWhenList({
    @NotEmptyWhen(propertyPath = UserProfile.Fields.name, ...),
    @NotEmptyWhen(propertyPath = UserProfile.Fields.dept, ...)})
public record UserProfile(String name, Dept dept) {}
```

---

## 対策3: アノテーションプロセッサでコンパイル時に検査する

`ecuacion-lib-validation-processor` をアノテーションプロセッサとして設定すると、`propertyPath` などの文字列を
コンパイル時に検査します。書き方は文字列のままで、存在しない項目を指していればコンパイルエラーになります。

```text
エラー: [ecuacion] property path "startDat" (propertyPath of @LessThan, relative to com.example.Project):
  no field or getter named "startDat" is found in com.example.Project.
```

Maven では、`maven-compiler-plugin` の `annotationProcessorPaths` に追加します。

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-compiler-plugin</artifactId>
  <configuration>
    <annotationProcessorPaths>
      <path>
        <groupId>jp.ecuacion.lib</groupId>
        <artifactId>ecuacion-lib-validation-processor</artifactId>
        <version>x.x.x</version>
      </path>
      <!-- Lombok など、ほかのアノテーションプロセッサを使っている場合は、それらもここに並べる -->
    </annotationProcessorPaths>
  </configuration>
</plugin>
```

Gradle では `annotationProcessor "jp.ecuacion.lib:ecuacion-lib-validation-processor:x.x.x"` を追加します。

- 依存（`<dependency>`）への追加は不要です。プロセッサはコンパイル時にだけ使い、アプリの実行時には使いません。
- 依存に追加する形では、JDK 23 以降は動きません。JDK 23 から、javac は classpath にあるアノテーションプロセッサを
  既定では動かさなくなったためです。JDK のバージョンに関係なく確実に動かすために、上のように `annotationProcessorPaths` に指定してください。
- `annotationProcessorPaths` を指定すると、classpath にあるプロセッサは使われなくなります。Lombok などを使っている場合は、
  それらも `annotationProcessorPaths` に並べてください。
- `annotationProcessorPaths` は既定では `dependencyManagement` を見ないため、`ecuacion-lib-bom` をインポートしていても
  `<version>` が必要です。`maven-compiler-plugin` 3.12.0 以降では、`<configuration>` に
  `<annotationProcessorPathsUseDepMgmt>true</annotationProcessorPathsUseDepMgmt>` を加えると省略でき、
  バージョンは `ecuacion-lib-bom` から取られます。

検査の内容:

- 実行時と同じ規則で項目を探します。そのクラスと親クラスのフィールド（private を含む）、次に getter
  （`getXxx()`、または `boolean` を返す `isXxx()`）です。`dept.name` のようなネストしたパスや、
  `depts[0].name`・`deptMap[key].name` のような配列・`Iterable`・`Map` の要素もたどります。型引数（`List<Dept>` など）も考慮します。
- クラスに付けたもの（`@LessThan` など）も、メソッドに付けたもの（`@AssertTrueWithPropertyPath`）も、
  `conditions` の中の `@Condition` も検査します。空文字（属性を使っていない）は検査しません。
- 型が実行時にしか決まらない場合は、エラーではなく警告にします。インターフェース・抽象クラス・型変数の上限に
  項目がない場合（実行時のサブクラスにはあるかもしれないため）や、raw 型の要素の型が決まらない場合です。
- 定数で書いたパス（対策2）も検査します。Lombok の `Fields` や JPA の静的メタモデルのように、
  ほかのアノテーションプロセッサが作るクラスの定数でもかまいません。
- 自作の制約アノテーションも、項目のパスを受け取る属性に `@PropertyPathAttribute` を付ければ検査の対象になります。

```java
public @interface MyConstraint {
  @PropertyPathAttribute
  String[] propertyPath();
  ...
}
```

---

## どれを使うか

| アプローチ | 検知タイミング | コスト |
| -------- | ---------------------------- | ---- |
| 対策1（バリデーションテスト） | テスト実行時（CI等） | 低 — 対象クラスごとに1テスト |
| 対策2（フィールド名定数化） | コンパイル時 | 中 — 定数化の仕組み（Lombok等）をプロジェクト全体で導入する必要あり |
| 対策3（アノテーションプロセッサ） | コンパイル時 | 低 — ビルドの設定に数行を追加するだけ。文字列の書き方はそのまま |

まずは対策3を入れるのがおすすめです。書き方を変えずに、全クラスのパスをコンパイル時に検査できます。
対策1は、実行時の型でしか確かめられないパス（警告になったもの）を確かめるのに使えます。
プロジェクトにフィールド名定数化の規約が既にある場合は、対策2を併用してもかまいません。
