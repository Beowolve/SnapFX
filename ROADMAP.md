# SnapFX Development Roadmap

**Last updated** 2026-12-16

SnapFX 1.0.0 defines the compatibility baseline. Future work focuses on reliability in production, accessible workflows and improvements that preserve existing applications.

[Current status](STATUS.md) · [Completed milestones](DONE.md) · [Release history](CHANGELOG.md)

## Planned work

Production feedback guides priorities. The items below are not assigned to specific releases.

### Reliability and compatibility

- 📋 **Regression coverage** — prioritize reproducible failures in graph changes, docking, floating windows and restore. Use coverage reports to locate untested behavior.
- 📋 **Performance and memory** — track [large workspace measurements](docs/QUALITY.md) over time. Profile repeated open, close and restore cycles for retained views and listeners before changing caching or rendering.
- 📋 **Accessibility** — test complete keyboard workflows, focus restoration, screen readers, high contrast and font scaling across the demo and guides.
- 📋 **Production feedback** — collect reproducible cases from applications on Windows, macOS and Linux. Exercise large layouts, resource pressure and additional supported JDK combinations.
- 📋 **Quality checks** — evaluate mutation testing and static analysis, and review dependencies for security and license compliance.

### Documentation and delivery

- 📋 **Versioned documentation** — archive the stable guides, JavaDoc, search index and examples from the same annotated tag. Verify that navigation stays within the selected version.
- 📋 **Native distribution** — evaluate signed installers alongside the existing platform-specific demo archives.

### Workspace and API

- 📋 **Perspectives** — build on layout persistence to save, restore and switch between named workspaces, including application defaults and user layouts.
- 📋 **Panel sizing** — define how minimum, preferred and maximum sizes interact with splitter limits and proportional resizing.
- 📋 **Layout APIs** — evaluate fluent construction, validation, structured change events and richer queries against concrete use cases. Existing applications can observe `DockGraph.revisionProperty()` and use `findElementByLayoutId(...)`.
- 📋 **Maintainability** — isolate sidebar rendering, drag handling and floating-window policies where duplication or defects justify the change. Preserve the supported API and improve diagnostics for failure paths.

## Ideas for evaluation

These proposals have no scheduled release. Promote an idea to planned work once a use case and a way to verify it are clear.

- 💡 **Interaction** — custom context-menu actions, configurable animations, touch gestures and visual snapping guides.
- 💡 **Sidebars** — broader drop targets and clearer insertion previews while preserving lock behavior and deterministic targeting.
- 💡 **Appearance** — additional icon, tab and panel header customization.
- 💡 **Layouts** — nested grids with spanning cells, undo and redo, layout comparison, merging, history and shareable templates.
- 💡 **Developer tools** — a visual layout designer, layout diagnostics, a CSS inspector and declarative workspace definitions beyond the existing FXML content integration.
- 💡 **Rendering** — investigate lazy view creation, recycling, virtualization or background layout calculations if profiling identifies a bottleneck.
- 💡 **Application extensions** — explore community template sharing and assisted layout suggestions outside the core library.

## Contributing

Discuss a proposal in a [GitHub issue](https://github.com/Beowolve/SnapFX/issues) and follow [AGENTS.md](AGENTS.md). Include tests for behavior changes. When a milestone ships, move the outcome to [DONE.md](DONE.md) and record release details in [CHANGELOG.md](CHANGELOG.md).

