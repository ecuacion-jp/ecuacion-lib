# itemNamePath

A feature that appends information about which nesting level a validation error occurred at
to the item name when an error occurs in a nested object.

Without itemNamePath:

```text
'zipCode' must not be null.
```

With itemNamePath:

```text
'zipCode' in 'Address' must not be null.
```

For details on how to set up the display of itemNamePath (`showsItemNamePath`), see [MessageParameters > showsItemNamePath](../validation/message-parameters.md#showsitemnamepath--displaying-the-item-name-path).

---

## How It Works

When `itemPropertyPath` is `"address.zipCode"`, the rightmost `zipCode` is resolved as the item name,
and the remaining `address` is processed as the itemNamePath.

Each is converted to a name from `item_names.properties`,
and joined using the `jp.ecuacion.lib.core.common.itemNamePath.string` template.

Default template (English):

```properties
jp.ecuacion.lib.core.common.itemNamePath.string.default={0} in {1}
# {0} = item name ('zipCode')
# {1} = path ('Address')
```

---

## Setup Example

```java
public class UserForm implements ItemContainer {

    @Valid
    private AddressRecord address;

    @Override
    public Item[] customizedItems() { return new Item[] {}; }
}

public class AddressRecord implements ItemContainer {

    @NotNull
    private String zipCode;

    @Override
    public Item[] customizedItems() { return new Item[] {}; }
}
```

```properties
# item_names.properties
userForm.address=Address
addressRecord.zipCode=Zip Code
```

When a `@NotNull` violation occurs at `address.zipCode`:

```text
'Zip Code' in 'Address' must not be null.
```

---

## Multiple Levels of Nesting

For 3 or more levels of nesting, the levels in the path are joined one by one, from the outermost one,
with `jp.ecuacion.lib.core.common.itemNamePath.join`.
It takes the outer level as `{0}` and the inner level as `{1}`, so each language can put them
in its natural order (from the innermost one in English, from the outermost one in Japanese).

| Key | Default Value (en) | Description |
| --- | --- | --- |
| `...itemNamePath.string` | `{0} in {1}` | Format for the item name (`{0}`) and the path (`{1}`) |
| `...itemNamePath.join` | `{1} in {0}` | Format for joining an outer level (`{0}`) and an inner level (`{1}`) in the path |

Example: For `company.department.name` (3 levels):

```text
'Name' in 'Department' in 'Company' must not be null.
```

The levels of nested collections (like `List<List<T>>`) are joined with the same key
(like `element 2 in element 1 of 'Matrix'`).
