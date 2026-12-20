# Closing, hiding and restoring

import Walkthrough from '@site/src/components/Walkthrough';

import Flow from '@site/src/components/Flow';

Use a close request when a user may lose work. Use direct hide or remove operations only when the application has already decided what to do.

| Call | Intended use |
| --- | --- |
| `workspace.close(editor)` | Route a request through the close policy |
| `workspace.hide(editor)` | Keep the instance available to restore |
| `workspace.restore(editor)` | Bring a hidden instance back |
| `workspace.remove(editor)` | Permanently remove a tool from the workspace |

## Protect unsaved documents

<Walkthrough name="Closing" />

<Flow story="closing"/>

```java
workspace.setDefaultCloseBehavior(DockCloseBehavior.HIDE);
workspace.setOnCloseRequest(request -> {
    if (!request.nodes().contains(editor) || !dirty.get()) {
        return DockCloseDecision.DEFAULT;
    }
    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
        "Discard unsaved edits?", ButtonType.CANCEL, ButtonType.OK);
    return confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK
        ? DockCloseDecision.REMOVE : DockCloseDecision.CANCEL;
});
```

Here `dirty` is an application-owned BooleanProperty. The example uses REMOVE on confirmation, so release editor resources only after a successful operation. Observe `setOnCloseHandled` to learn the result. A request can cover several nodes when closing a floating window. Check **all** dirty documents before returning a decision for a group.

## Offer a Window menu

Observe `getHiddenNodes()` to populate actions that call `restore(node)`. A hidden tool can still hold memory and listeners. Remove discarded documents and let your application detach their resources. Use `editor.setCloseable(false)` for a tool that should have no interactive close action.

Try the MainDemo unsaved-editor prompt, test Cancel and then close a group. See [DockCloseRequest](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/close/DockCloseRequest.html), [DockCloseDecision](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/close/DockCloseDecision.html) and [DockCloseResult](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/close/DockCloseResult.html).

**JavaDoc** · [setOnCloseRequest](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setOnCloseRequest%28java.util.function.Function%29) · [setOnCloseHandled](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setOnCloseHandled%28java.util.function.Consumer%29) · [restore](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#restore%28org.snapfx.model.DockNode%29)
