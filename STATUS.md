# Project Status

**Last Updated**: 2026-12-16

## Current Snapshot

- ✅ **Build Health**: `BUILD SUCCESSFUL`
- ✅ **Test Health**: Full `./gradlew test` suite is green (detailed counts stay in CI output, not in this file)
- ✅ **Runtime Baseline**: Java 21 + JavaFX 21 + JPMS are in place
- ✅ **External integration**: The README example builds and runs in separate Gradle and Maven applications on Windows with JDK 21, with and without a module descriptor.
- ✅ **Delivery Baseline**: Demo app, CI workflows, tag-based releases, and release checksums are operational
- 🚧 **1.0 feature freeze**: Public signatures and JavaDoc coverage are checked against the reviewed baseline. The release rehearsal and publication decision are pending.
- ✅ **Documentation release gate**: The release build checks the site, examples and API links. The first stable release also requires manual review of the published candidate.
- 🚧 **Maintainability**: Assess remaining refactoring against concrete stability and compatibility risks before the release rehearsal.

## Current Capability Baseline

- ✅ **Core Docking**: Stable model/view separation with drag-and-drop, hide/restore, and lock mode
- ✅ **Floating Windows**: Detach/attach, per-node float gating, drag+resize snapping, persistence, and always-on-top behavior
- ✅ **Side Bars**: Current scope completed (DnD strip baseline, built-in move/restore/pin actions, resize + persistence, visibility modes)
- ✅ **Theming**: Default stylesheet auto-apply, runtime theme switching (`Light` / `Dark`), and user-agent theme integration (`AUTO` / `MODENA` / `ATLANTAFX_COMPAT`) are in place
- ✅ **Localization Runtime**: Built-in `EN`/`DE` locale switching, provider extension API, FX-thread mutation enforcement, and a fully localized MainDemo showcase (`EN` / `DE` / `FR`) are in place
- ✅ **Manual Verification**: MainDemo settings keep API-to-settings parity for framework features

## Open Items

- ⚠️ **Maven Central**: A live manual validation passed with verified downloads and standalone examples. The stable release handoff to the Portal remains pending.

- ⚠️ **Performance**: [Large-layout and documentation measurements](docs/QUALITY.md) are available. Trend tracking is still open.
- ⚠️ **Memory**: Automated heap profiling in CI is not implemented
- ⚠️ **UI**: Global interaction animations are still pending (outside About dialog easter egg)
- ⚠️ **UI Extensibility**: Custom context-menu item API is not implemented yet
- ⚠️ **Docs Strategy**: Multi-version docs/API publication remains intentionally deferred until after `v1.0.0`

## Document Boundaries

- ✅ [STATUS.md](STATUS.md): Current snapshot only (health, focus, open items)
- ✅ [DONE.md](DONE.md): Completed milestones only (no granular history)
- ✅ [ROADMAP.md](ROADMAP.md): Planned/proposed work only
- ✅ [CHANGELOG.md](CHANGELOG.md): Versioned history only
- ✅ [TESTING_POLICY.md](TESTING_POLICY.md): Stable testing rules only

## Maintenance Rule

- ⚠️ Keep this file concise: no commit-style bullets, no changelog history, and no per-test-class/test-count breakdowns
