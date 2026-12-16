# Telega plugins

The Telega settings link to the plugin manager. Its built-in text editor
operates only on text the user enters into its own dialog. Results are not
stored or sent. The clipboard is only written when the user explicitly taps
Copy. Imported declarative plugins are disabled until enabled by the user.

Save the following as `example.telega-plugin` and import it:

```json
{
  "schema": 1,
  "id": "sample_cleanup",
  "name": "Text cleanup",
  "version": "1.0",
  "author": "Example",
  "description": "Small tools for cleaning pasted text.",
  "actions": ["trim_lines", "remove_empty_lines"]
}
```

Allowed actions: `trim_lines`, `remove_empty_lines`, `lowercase`,
`uppercase`, and `number_lines`. These select fixed app code, not user code.
There is no network, chat or session access, execution, or hook mechanism.
A manifest is limited to 32 KiB and must use a unique ID.

Legacy `.plugin` files (up to 1 MiB) remain importable as metadata only;
Telega does not execute Python or claim exteraGram SDK compatibility.
Imports and removal use app-private storage and are not synced.
