# ADR 0023 – Synchronize live split dividers

- **Status** Accepted
- **Date** 2026-12-27

## Context

In [issue #17](https://github.com/Beowolve/SnapFX/issues/17), setting a divider after layout changed only the model. The ratio helpers scheduled a full rebuild. JavaFX also redistributes space during a resize when the requested position equals the current value.

## Decision

Keep the public `List<DoubleProperty>` signature and observe structural changes to the underlying list. Each split view pairs the current JavaFX dividers with the model properties once the counts match. Replacing the dividers or disposing the view removes the previous subscriptions.

An explicit call to `setDividerPosition` with the current value invalidates the property without changing its value. For that layout pass the view ignores intermediate resize values. If the skin moved the divider, the view reapplies the request once and lets JavaFX enforce size constraints. A manual move or a newer request supersedes a pending one.

## Consequences

Ratio changes keep existing panels and focus intact. The model records the position that JavaFX can display. Subsequent window resizes follow normal JavaFX behavior unless the application requests a position again.
