# SnapFX Project Status

**Last updated** 2026-12-19

**SnapFX 1.0.0** is the stable baseline for Java 21 and JavaFX 21. Use `org.snapfx:snapfx-core:1.0.0` from Maven Central.

[Roadmap](ROADMAP.md) · [Release guide](RELEASING.md) · [Completed milestones](DONE.md) · [Changelog](CHANGELOG.md)

## Current snapshot

- ✅ **Runtime** — Java 21 and JavaFX 21 with JPMS support. The README example ran in external Gradle and Maven applications on Windows with and without a module descriptor.
- ✅ **Workspace** — docking, tabs, splits, floating windows, sidebars, layout locking and persistence are implemented. The development build adds panel actions, tab and title bar settings, minimize and maximize permissions and in-window maximization. MainDemo exposes these settings for manual checks.
- ✅ **Appearance and language** — runtime theme switching, optional AtlantaFX integration, configurable splitter styles and built-in English and German localization are available. Applications can supply translations.
- ✅ **Public API** — the build compares exported declarations and JavaDoc coverage against the reviewed baseline. See the [API contract](docs/adr/0018-public-api-boundary.md) and [testing policy](TESTING_POLICY.md).
- ✅ **Documentation** — the [guides](https://snapfx.org/) include runnable Gradle, Maven and FXML projects. Choose **Development** for the development branch or [1.0.0](https://snapfx.org/1.0.0/intro) for the release guides, examples and [JavaDoc](https://snapfx.org/api-versions/1.0.0/).
- ✅ **Distribution** — stable releases use signed Maven Central artifacts. The release workflow checks both demos and the standalone examples against the deployment, then verifies public downloads before publishing GitHub assets.

## Open items

- ⚠️ **Quality monitoring** — [performance and accessibility measurements](docs/QUALITY.md) are available. Automated trend tracking and CI heap profiling remain [planned work](ROADMAP.md#reliability-and-compatibility).
- 📋 **Workspace management** — perspectives, four-sided sidebars, sizing and layout events are [planned](ROADMAP.md#planned-work).
