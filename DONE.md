# SnapFX Framework - Completed Milestones

**Last Updated**: 2026-12-20

## Product Baseline

- ✅ **Panel customization** — single tabs, title bar overrides and independent Close, Float and Maximize placement. Shared application commands retain their own enabled state under layout lock.
- ✅ **Workspace controls** — temporary panel and tab group maximization, per-panel permissions and optional shortcuts for maximization and sidebar moves.

- ✅ **Core Docking Delivered**: Stable docking model/view architecture with drag-and-drop, hide/restore, per-node title bar overrides, and lock mode
- ✅ **Floating Workflows Delivered**: Detach/attach, title-bar actions, per-node float gating, per-node always-tabbed panels, always-on-top, drag+resize snapping, and persistence
- ✅ **Sidebar Interaction Scope Delivered**: Strip DnD baseline, framework/sidebar move/restore/pin actions, resize + persistence, and visibility modes
- ✅ **Persistence and Recovery Delivered**: Save/load pipeline with typed load errors and unknown-node fallback recovery
- ✅ **Theme Runtime Delivered**: Default stylesheet auto-apply, runtime theme switching (`Light` / `Dark`), plus user-agent integration controls (`AUTO` / `MODENA` / `ATLANTAFX_COMPAT`) with optional AtlantaFX compatibility and no hard core dependency
- ✅ **Localization Runtime Delivered**: Built-in `EN`/`DE` locale support, runtime locale/provider API, provider fallback chain, ResourceBundle adapter extensibility, and a fully localized MainDemo showcase with demo-specific `EN`/`DE`/`FR` content

## Engineering Baseline

- ✅ **Platform Baseline Delivered**: Java 21, JavaFX 21, and JPMS module boundaries
- ✅ **Project Structure Delivered**: `snapfx-core` / `snapfx-demo` split with aligned package/module namespace
- ✅ **Quality Baseline Delivered**: Automated tests with regression-test policy and CI stability guards
- ✅ **Release Pipeline Delivered**: Tag-driven releases, cross-platform demo packaging, and release checksums
- ✅ **API baseline**: Exported declarations and JavaDoc type coverage are checked against a reviewed Java 21 baseline.
- ✅ **Stable distribution** — signed Maven Central bundles, demo and example verification, manual approval and public checksum checks before GitHub publication.

## Documentation Baseline

- ✅ **Versioned documentation** — the version selector, guide search, standalone downloads and JavaDoc support a stable snapshot alongside the current guides.
- ✅ **Migration guides** — workflow comparisons and manual workspace reconstruction for DockFX, AnchorFX and InfoNode.
- ✅ **Executable documentation**: Task guides, interactive diagrams, recordings and standalone Gradle, Maven and FXML projects are backed by compile, JavaFX and release checks.
- ✅ **Reproducible showcase** — [render both video editions](docs/ANIMATED_GIFS.md#render-the-showcase), the poster and release metadata from verified walkthroughs without a live desktop.

- ✅ **Documentation Split Delivered**: `STATUS` (current), `ROADMAP` (planned), `DONE` (milestones), `CHANGELOG` (history), `TESTING_POLICY` (rules)
- ✅ **Public Documentation Delivered**: Docusaurus docs and bundled API JavaDoc at `https://snapfx.org/` and `/api`
- ✅ **ADR Practice Delivered**: Significant architecture decisions captured under `docs/adr/`
- ✅ **Manual Verification Support Delivered**: MainDemo API-to-settings parity baseline, including simplified theme-source switching (`Internal` / `AtlantaFX`) with source-aware theme selection

## Scope Rule

- ⚠️ This file stays milestone-oriented only; detailed history belongs in [CHANGELOG.md](CHANGELOG.md)
