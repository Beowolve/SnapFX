# SnapFX Development Roadmap

**Last updated** 2026-12-19

SnapFX 1.0.0 defines the compatibility baseline. Future work focuses on reliability in production, accessible workflows and improvements that preserve existing applications.

[Current status](STATUS.md) · [Completed milestones](DONE.md) · [Release history](CHANGELOG.md)

## Planned work

These minor releases are planning targets. Production feedback and compatibility checks may change their scope.

### 1.1.0 — Panel customization

- 📋 **Panel actions** — let applications contribute context-menu and header actions with shared enabled state and accessible labels across tabs, sidebars and floating windows.
- 📋 **Maximize and restore** — expand a docked panel or tab group within its workspace, then restore the previous splits, selection and keyboard focus.
- 📋 **Per-panel permissions** — extend close and float controls to minimization and maximization. Apply restrictions consistently to gestures, menus and shortcuts.

### 1.2.0 — Workspace management

- 📋 **Perspectives** — switch between named application defaults and user layouts while preserving application-owned documents. Keep the current workspace usable if a switch fails.
- 📋 **Four-sided sidebars** — add top and bottom strips with resizing, pinning and drag targets for tools such as consoles.
- 📋 **Panel sizing** — define how minimum, preferred and maximum sizes interact with splitter limits and proportional resizing.
- 📋 **Layout events** — describe moves and state changes to applications and evaluate cancellable requests beyond the existing close policy.
- 📋 **Workspace persistence** — restore new sidebar and maximization states while continuing to read 1.0 layouts.

### Reliability and compatibility

- 📋 **Regression coverage** — prioritize reproducible failures in graph changes, docking, floating windows and restore. Use coverage reports to locate untested behavior.
- 📋 **Performance and memory** — track [large workspace measurements](docs/QUALITY.md) over time. Profile repeated open, close and restore cycles for retained views and listeners before changing caching or rendering.
- 📋 **Accessibility** — test complete keyboard workflows, focus restoration, screen readers, high contrast and font scaling across the demo and guides.
- 📋 **Production feedback** — collect reproducible cases from applications on Windows, macOS and Linux. Exercise large layouts, resource pressure and additional supported JDK combinations.
- 📋 **Quality checks** — evaluate mutation testing and static analysis, and review dependencies for security and license compliance.

### Distribution

- 📋 **Native distribution** — evaluate signed installers alongside the existing platform-specific demo archives.

### Further workspace and API work

- 📋 **Layout APIs** — evaluate fluent construction, validation and richer queries against concrete use cases. Existing applications can observe `DockGraph.revisionProperty()` and use `findElementByLayoutId(...)`.
- 📋 **Maintainability** — isolate sidebar rendering, drag handling and floating-window policies where duplication or defects justify the change. Preserve the supported API and improve diagnostics for failure paths.

## Ideas for evaluation

These proposals have no scheduled release. Promote an idea to planned work once a use case and a way to verify it are clear.

- 💡 **Interaction** — configurable animations, touch gestures and visual snapping guides.
- 💡 **Docking groups** — evaluate restricted drop regions, nested tab groups and minimizing an entire group while retaining its internal layout.
- 💡 **Sidebars** — broader drop targets and clearer insertion previews while preserving lock behavior and deterministic targeting.
- 💡 **Appearance** — additional icon, tab and panel header customization.
- 💡 **Layouts** — nested grids with spanning cells, undo and redo, layout comparison, merging, history and shareable templates.
- 💡 **Developer tools** — a visual layout designer, layout diagnostics, a CSS inspector and declarative workspace definitions beyond the existing FXML content integration.
- 💡 **Rendering** — investigate lazy view creation, recycling, virtualization or background layout calculations if profiling identifies a bottleneck.
- 💡 **Application extensions** — explore community template sharing and assisted layout suggestions outside the core library.

## Contributing

Discuss a proposal in a [GitHub issue](https://github.com/Beowolve/SnapFX/issues) and follow [AGENTS.md](AGENTS.md). Include tests for behavior changes. When a milestone ships, move the outcome to [DONE.md](DONE.md) and record release details in [CHANGELOG.md](CHANGELOG.md).

