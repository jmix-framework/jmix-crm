# Kotlin call sites

Part of `jmix-verify-api-symbol`. Read this when the project is written in Kotlin.

Before you type a Kotlin call to a Jmix API:

- Prefer a Kotlin call of the same API that the project already has, and copy
  it (`grep -rn "formatMessage" src --include='*.kt'`).
- A Jmix type marked JSpecify `@NullMarked` (`Messages` is one; check with
  `javap -v -cp "$CP" <class> | grep NullMarked`) takes non-null parameters and
  varargs unless one is `@Nullable`. A nullable Kotlin argument does not
  compile; pass a non-null value.
- To extend a self-typed class such as `BaseAction<A extends BaseAction<A>>`,
  declare a named subclass that passes itself:
  `class ConfirmAction : BaseAction<ConfirmAction>("confirm")`. An anonymous
  `object : BaseAction("confirm")` does not compile.
- When `javap -p` shows a protected field and a public getter with the same
  name (`StandardListView`: `selectionHandler` and `getSelectionHandler()`),
  call the getter explicitly. The property syntax can resolve to the field.
