# 0016 – Scope splitter styling to managed scenes

## Status

Accepted

## Context

Applications can embed ordinary split panes inside docked panels or place them beside the docking layout. Descendant selectors changed nested controls unintentionally. Some hosts also want all dividers to look alike.

## Decision

Use direct-child CSS selectors for dividers. Default to compact docking dividers with a subtle gradient and an accent-colored hover. Expose native and scene-wide alternatives through `DockSplitterStyleMode`. Gradle derives the scene-wide stylesheet from the same rules by changing the owning split pane selector.

## Consequences

Switching styles preserves the split panes, their contents and divider bindings. Application controls keep their theme by default. Scene-wide styling affects all split panes sharing the scene, so applications sharing a scene between docking layouts should use a consistent mode. No global user-agent stylesheet change is required.
