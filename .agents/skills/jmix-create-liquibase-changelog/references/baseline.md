# Baseline changelog

Part of `jmix-create-liquibase-changelog`. Read this when the project keeps a baseline changelog.

Some projects keep a baseline next to the dated migrations: one changelog that
creates every table for a fresh database, and usually a second one that adds
every FK and index. A fresh database builds the schema from the baseline and
marks the dated migrations as `MARK_RAN` through their own preconditions.

Two signs of a baseline in the root `changelog.xml` includes: it creates tables
older than the current release, and its changesets have
`<validCheckSum>ANY</validCheckSum>`. That marker allows the baseline to be
appended to in place; it is one of two exceptions to "never edit an applied
changeset".

The other: you may add a precondition with `onFail="MARK_RAN"` to an applied
changeset, for example so that a fresh database skips an old migration that the
baseline made obsolete. Preconditions, contexts and labels are not part of the
checksum. Change nothing else in the changeset. Then run the upgrade on a
database that already applied it: Liquibase fails at startup if the checksum
changed.

Put the schema change in both places, in the same commit:

- the dated migration, for databases that already exist;
- the baseline: put the `createTable` (or a new `<column>` on the table's
  existing `createTable`) inside the existing changeset, next to related tables;
  add the FK and each index as a new changeset in the constraints changelog,
  following that file's own pattern.

That new constraints changeset also runs on every existing database, because
none has a `DATABASECHANGELOG` row for it. `<includeAll>` runs files in path
order, so when the baseline sorts before the dated folders, that changeset runs
first. Guard it with `onFail="MARK_RAN"` on the prerequisites that the dated
migration supplies (a column, clean data). A database that still lacks them then
skips the changeset and gets the constraint from the dated migration. Test the
upgrade through the root changelog, not the dated file alone.

For a type or length change, give the baseline's `createTable` the target type.
Guard the dated `modifyDataType` on the exact old type and length. In PostgreSQL
every `varchar` length has the same `data_type`; only `character_maximum_length`
differs. Query only the schema Liquibase migrates. Write the table and column
names in lower case: PostgreSQL stores unquoted names that way.

```xml
<preConditions onFail="MARK_RAN">
    <sqlCheck expectedResult="1">
        select count(*) from information_schema.columns
        where table_schema = '${database.defaultSchemaName}'
          and table_name = 'customer' and column_name = 'name'
          and data_type = 'character varying' and character_maximum_length = 100
    </sqlCheck>
</preConditions>
```

Keep every name identical across the dated file, the baseline and the entity's
`@Table(indexes = ...)`.
