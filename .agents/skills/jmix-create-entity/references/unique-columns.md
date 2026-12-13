# Unique columns

Part of `jmix-create-entity`. Read this when a column or a set of columns must be unique.

For a single-column natural key, add `unique = true` to the `@Index` and mirror it with
`unique="true"` on the `<createIndex>`:

```java
@Table(name = "DEPARTMENT", indexes = @Index(
        name = "IDX_DEPARTMENT_ON_NAME", columnList = "NAME", unique = true))
```

```xml
<createIndex indexName="IDX_DEPARTMENT_ON_NAME" tableName="DEPARTMENT" unique="true">
    <column name="NAME"/>
</createIndex>
```

For a rule over several columns, use a unique constraint rather than a unique index —
`@Table(uniqueConstraints = @UniqueConstraint(name = "UK_ORDER_LINE",
columnNames = {"ORDER_ID", "PRODUCT_ID"}))` paired with `<addUniqueConstraint
tableName="ORDER_LINE" columnNames="ORDER_ID, PRODUCT_ID"
constraintName="UK_ORDER_LINE"/>`. Same name on both sides.

Case-insensitive uniqueness cannot be declared with `@Index`/`@UniqueConstraint` at all: it
needs a functional index on `lower(column)` and dialect-specific SQL, so decide it at design
time, not when writing the changelog.

On an entity with soft delete, a plain unique index or constraint also counts the deleted
rows, so a value stays taken after its row is soft-deleted. On PostgreSQL, follow Jmix docs,
Data Model → Soft Deletion ("Unique Constraints"): a `@UniqueConstraint` on the entity and a
partial unique index with the same name in the changelog. This is an exception to "Index
parity": the index pairs with the `@UniqueConstraint`, and no `@Index` declares it.

```java
@Table(name = "CUSTOMER", uniqueConstraints = {
        @UniqueConstraint(name = "IDX_CUSTOMER_UNQ_EMAIL", columnNames = {"EMAIL"})
})
```

```xml
<changeSet id="1" author="app" dbms="postgresql">
    <createIndex indexName="IDX_CUSTOMER_UNQ_EMAIL" tableName="CUSTOMER" unique="true">
        <column name="EMAIL"/>
    </createIndex>
    <modifySql>
        <append value="where DELETED_DATE is null"/>
    </modifySql>
</changeSet>
```

Other databases need other patterns; see the same docs section.
