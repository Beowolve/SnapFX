# Changelog

All notable changes to this project are documented in this file.

The changelog is grouped by release tags (`vX.Y.Z`) and includes an `Unreleased` section for changes after the latest tag.

Changelog categories for `Unreleased` and new release sections (in order, include applicable sections only):
- `Features`
- `Fixes`
- `UI and Interaction`
- `Refactoring`
- `Tests`
- `Documentation`
- `Build and Tooling`
- `Other Changes`

## Unreleased

## v1.1.1 - 2026-12-27

### Fixes

- Apply divider positions and split ratios to visible panels without rebuilding the layout, including repeated requests during window resizing. ([#17](https://github.com/Beowolve/SnapFX/issues/17))

### Build and Tooling

- Verify the documentation archive before stable releases and keep the previous site live until the new stable guides, JavaDoc and example downloads are ready.

## v1.1.0 - 2026-12-20

### Features

- Add application actions to panel headers and context menus with shared labels and disabled state across tabs, sidebars and floating layouts.
- Maximize a docked panel or tab group within its window and restore the previous layout. Configure per-panel permissions and assign optional shortcuts.
- Choose independent placements for Close, Float and Maximize with the same five modes across main and floating layouts.
- Keep panels tabbed when docked alone using the per-node `alwaysTabbed` setting in MainDemo and the API. Layouts save this preference and honor factory defaults when older layouts omit it, including in nested splits.
- Override the global title bar mode for individual dock nodes, with live header updates, explicit inheritance persistence and MainDemo settings.

### Fixes

- Prevent panel shortcuts from overflowing the stack or targeting unrelated panels when focus is in an application tab outside the workspace.
- Mark the latest stable guide as maintained and distinguish it from development documentation in the version menu.

### UI and Interaction

- Panel and tab menus show Maximize or Restore next to Float and identify both sidebar targets with icons. Close ends the built-in section, followed by application commands.

### Documentation

- Compare SnapFX features and trade-offs with DockFX, AnchorFX and InfoNode, then follow the migration guides to rebuild a workspace.
- Follow the 1.0.0 upgrade checklist for layout defaults, panel permissions and shortcut bindings.
- Watch the expanded SnapFX showcase with tab reordering, group maximization, commands under layout lock and live layout inspection. The Full HD edition features the 58-second track “Window Seat”. Replay the new panel workflows separately in the gallery.
- Select SnapFX 1.0.0 on the documentation site to browse and search its guides, examples and JavaDoc alongside the latest documentation.

### Build and Tooling

- Run CI and release actions on Node 24, verify pinned releases before use and keep simulated runner outages out of workflow warnings.

## v1.0.0 - 2026-12-16

### Features

- Use `org.snapfx:snapfx-core:1.0.0` from Maven Central with Java 21 and JavaFX 21. The public API baseline covers exported packages and their public and protected declarations.

### Fixes

- **Migration from 0.11.0** — expose graph root, revision and active drag through read-only properties so external writes cannot bypass layout IDs or gesture transitions. Recompile callers and use `setRoot` for root replacement.

### UI and Interaction

- Make docking icon buttons keyboard-focusable and expose their localized actions to assistive technology.

### Documentation

- Load the guide index when search opens, distinguish inline links and improve code contrast and narrow tables.

- Download runnable modular Gradle, Maven and FXML projects. Follow controller injection, cleanup and restoration in the FXML guide.

- Jump to matching sections with typo-tolerant search, highlighted results, arrow navigation and version-specific JavaDoc lookup.
- Explore the layout graph, window transfers, persistence, close decisions and translation fallback with interactive React Flow diagrams.
- Find installation instructions, feature guides, migration tips and troubleshooting through local search. Explore docking in a responsive light or dark interface with videos and theme comparisons.
- Run the editor, dashboard and persistent workspace examples directly from Gradle or download their Java sources.

### Build and Tooling
- Verify public Maven Central downloads before publishing stable GitHub releases, notifying Discord and deploying updated installation guides.
- Preserve the project major version in demo packages and strip development suffixes.
- Stage signed stable releases in Central Portal for manual approval after verifying the downloads, demos and standalone projects.
- Launch MainDemo and SimpleExample against the signed Central JAR and retest an existing validation without uploading again.
- Rehearse Maven Central validation on demand and run the downloadable examples against the validated artifacts before manual review.
- Check exported signatures and JavaDoc coverage against the public module surface. Exclude internal implementation types from API search.
- Generate walkthrough videos and screenshots on demand for the gallery and task guides.
- Check guide snippets, the external example module, website output and JavaDoc links before release publication.

## v0.11.0 - 2026-12-16

### Features
- Choose native, docking-only (default) or scene-wide split dividers at runtime. Compact dividers use a subtle gradient and theme-colored hover. The default preserves ordinary split panes inside docked panels.

### Fixes
- Honor the selected drop direction when moving a panel to the edge of its own two-panel split in main and floating layouts.
- Avoid reusing a transferred panel's layout ID when adding a new panel to its destination graph.
- Defer floating layout rendering until the window opens and keep it open when a layout edit temporarily clears its root.
- Prevent JavaFX exceptions when switching repeatedly between internal and AtlantaFX themes in MainDemo.

### UI and Interaction
- Remove the extra panel frame inside docking tabs so the selected tab joins its content seamlessly.
- Use the active JavaFX theme's tab sizing, typography, backgrounds and close buttons for docking tabs while retaining docking controls.

### Documentation
- Document local installation for Gradle and Maven applications, including JavaFX platform selection and JPMS setup.

### Build and Tooling
- Reject release builds when the Gradle version differs from the requested tag.
- Omit version preparation commits from generated release notes.
- Authenticate the Gradle release lookup in CI and retry transient dependency metadata failures while retaining release age and checksum checks.

## v0.10.0 - 2026-12-16

**Upgrade from v0.9.1:** Applications that access runtime services directly or implement `DockNodeContentSerializer` need source changes. See **Refactoring** below for migration details. Existing layout files remain compatible.

### Fixes
- ✅ Expose JavaFX types used by the SnapFX API to modular consumers and include JavaFX Controls in the published compile dependencies.
- ✅ Release detached debug inspectors and overlays, pause automatic exports while detached and stop polling drag targets in idle or hidden windows.
- ✅ Allow discarded embedded SnapFX instances to be collected while their shared application stage remains open.
- ✅ Release obsolete panel placement history on removal and layout replacement so restore targets cannot keep discarded panels or windows alive.
- ✅ Release obsolete views and their listeners during tab and split changes and prevent queued layout updates from rebuilding closed floating windows.
- ✅ Restore panels once per saved entry, preserve open windows on decoding failures and report malformed floating entries and factory errors with their JSON paths.
- ✅ Enforce JavaFX thread checks when binding or unbinding localization properties and preserve the last accepted value when a one-way source changes off-thread.
- ✅ Prevent recursive close callbacks from processing the same panel twice and disconnect discarded floating windows so stale close requests cannot affect redocked panels.
- ✅ Protect the live hidden-node list from external changes that could prevent panel restoration. Use `hide`, `restore` or `remove` to change membership.

### UI and Interaction
- ✅ Open the graph inspector and toggle the drag overlay from MainDemo settings.

### Refactoring
- ✅ **Breaking:** Replace public access to the running layout engine and drag service with `createGraphDebugView()` and `createDebugOverlay()` for diagnostics. Move shortcut, floating and sidebar controllers and the snapshot service into non-exported packages.
- ✅ **Breaking:** Change `DockNodeContentSerializer` from Gson objects to JSON object strings. Return object text from `serializeContent()` and parse it in `deserializeContent(String)`. Existing layout files keep their nested object format.

### Build and Tooling
- ✅ Publish core line coverage from both test suites with a linked README badge and an optional local JaCoCo report.
- ✅ Gate GitHub and Maven publication on demo build results while allowing unassigned hosted runners to defer individual demo ZIPs and checksums to a later retry.

## v0.9.1 - 2026-12-15

### Fixes
- Keep drop zones and the active target visible in embedded layouts when the scene is assigned or replaced, without changing the application's scene root. ([#11](https://github.com/Beowolve/SnapFX/issues/11))

## v0.9.0 - 2026-12-09

### Features
- Let applications disable user-initiated floating-window creation per dock node. Save and restore that setting in layouts and try it directly in MainDemo. ([#10](https://github.com/Beowolve/SnapFX/pull/10))

### Fixes
- Preserve drag-and-drop indicators after docking or rebuilding a layout used directly as the scene root. ([#9](https://github.com/Beowolve/SnapFX/issues/9))
- Fix AtlantaFX color lookups in docking controls and the debug view, and prevent stale ComboBox colors when switching MainDemo themes. ([#6](https://github.com/Beowolve/SnapFX/issues/6))

### Build and Tooling
- Update the Gradle wrapper to 9.9.3, OpenJFX to 21.0.13.1, and Gson to 2.15.0 while retaining the Java 21 and JavaFX 21 baseline.
- Verify the release age of Gradle and the OpenJFX and Gson dependency chains in CI, along with the Gradle distribution checksum.

## v0.8.0 - 2026-04-29

### Features
- ✅ Added user-agent theme integration APIs to `SnapFX`: `DockUserAgentThemeMode` (`AUTO`, `MODENA`, `ATLANTAFX_COMPAT`), `setUserAgentThemeMode(...)`, `getUserAgentThemeMode()`, and `refreshUserAgentThemeIntegration()`.
- ✅ Added optional AtlantaFX compatibility layering in `snapfx-core` via additive stylesheet handling, without introducing a hard AtlantaFX dependency.

### UI and Interaction
- ✅ Simplified MainDemo appearance settings to a two-step theme flow: `Theme Source` (`Internal` / `AtlantaFX`) plus source-specific theme selection.
- ✅ MainDemo now bundles AtlantaFX directly and applies selected AtlantaFX themes as global user-agent stylesheets while forcing SnapFX compatibility mode.

### Tests
- ✅ Added `SnapFXTest` coverage for user-agent mode defaults, `AUTO` AtlantaFX detection, explicit `MODENA`/`ATLANTAFX_COMPAT` behavior, refresh-based apply/remove behavior, and duplicate-prevention.
- ✅ Added `MainDemoTest` coverage for bundled AtlantaFX theme exposure plus `Theme Source`-driven internal/AtlantaFX application behavior in settings.

### Documentation
- ✅ Added ADR [docs/adr/0008-user-agent-theme-integration-and-atlantafx-compatibility.md](docs/adr/0008-user-agent-theme-integration-and-atlantafx-compatibility.md) for the user-agent integration strategy and dependency policy.
- ✅ Updated [ARCHITECTURE.md](ARCHITECTURE.md) with the new user-agent theme API and compatibility-layer behavior.

## v0.7.2 - 2026-04-01

### UI and Interaction
- ✅ Localized the visible MainDemo experience end-to-end so runtime locale changes now immediately update demo chrome, settings, dialogs, dock-node titles, and demo content instead of only framework context menus.

### Tests
- ✅ Added regression coverage for immediately visible demo locale switching, localized demo-node title/content updates, and complete non-blank `EN`/`DE`/`FR` demo text bundles.

### Build and Tooling
- ✅ Updated the GitHub Pages docs workflow to fetch full Git history and tags for `gradle-jgitver`, and added a JavaDoc version guard that fails if fallback version `0.0.0-0` is resolved.

## v0.7.1 - 2026-03-17

### Fixes
- ✅ Delayed `SnapFX` managed theme stylesheet application with a short debounced JavaFX timer so theme changes triggered from open picker popups no longer emit transient JavaFX `list-cell` CSS lookup warnings.

### UI and Interaction
- ✅ Extended floating-window snapping so edge/corner resize now uses the same snapping settings/targets as title-bar drag, with active-edge-only snapping and minimum-size-safe clamping.
- ✅ Updated MainDemo floating-snapping settings text to reflect drag + resize behavior.
- ✅ Reorganized MainDemo Settings into thematic sections, moved theme/locale controls to the top, wrapped settings in a scrollable container, removed obsolete "Phase 2" sidebar text, introduced minimum setting widths to reduce text clipping, and simplified the `Pinned Side Bars` section to only `Sidebar Mode` plus `Collapse pinned panel on active icon click`.

### Tests
- ✅ Added `DockFloatingWindowTest` regression coverage for resize snapping against peer/main targets, corner resize dual-axis snapping, overlap-guard behavior, and disabled-snapping behavior.
- ✅ Added `DockFloatingSnapEngineTest` coverage for axis/edge helper methods used by resize snapping.
- ✅ Added `MainDemoTest` coverage for scrollable settings layout, appearance-control ordering (theme/locale before layout controls), minimum control widths, removed Phase-2 sidebar labeling, and `Pinned Side Bars` collapse-setting binding.

### Documentation
- ✅ Added ADR [docs/adr/0007-floating-drag-resize-snapping-policy.md](docs/adr/0007-floating-drag-resize-snapping-policy.md) for the unified drag+resize snapping policy decision.
- ✅ Updated [ARCHITECTURE.md](ARCHITECTURE.md), [STATUS.md](STATUS.md), [DONE.md](DONE.md), and [ROADMAP.md](ROADMAP.md) to reflect floating resize-snapping behavior.

## v0.7.0 - 2026-03-13

### Features
- ✅ Added SnapFX runtime localization API with JavaFX property support: `localeProperty()` / `setLocale(...)` plus `localizationProviderProperty()` / `setLocalizationProvider(...)`.
- ✅ Added public localization extension package with `DockLocalizationProvider` SPI and `DockResourceBundleLocalizationProvider` adapter so applications can add unsupported languages via custom bundles/providers.
- ✅ Added built-in SnapFX translations for `EN` and `DE` with deterministic fallback chain (user provider -> active built-in locale -> built-in English -> raw key).

### UI and Interaction
- ✅ Migrated core/debug/floating user-facing framework texts to localization keys and wired live locale/provider updates for active main/floating/debug UI surfaces.
- ✅ Extended MainDemo Settings with framework-locale controls and a working demo French locale via provider extension wiring, so runtime locale switching visibly exercises non-built-in localization.

### Refactoring
- ✅ Introduced internal `DockLocalizationService` to centralize key resolution, `MessageFormat` handling, and deduplicated missing-key DEBUG fallback logging.

### Tests
- ✅ Added localization-specific coverage for SnapFX API/property synchronization, FX-thread mutation enforcement, provider override/fallback behavior, and live floating-window text updates.
- ✅ Added dedicated tests for localization internals (`DockLocalizationService`) and ResourceBundle adapter behavior (including UTF-8 bundle content).
- ✅ Added demo-level regression coverage to enforce full French bundle key coverage (matching framework `EN`) and prevent blank translation values.

### Documentation
- ✅ Added ADR [docs/adr/0006-localization-provider-and-runtime-locale-switching.md](docs/adr/0006-localization-provider-and-runtime-locale-switching.md) for localization architecture decisions and non-scope boundaries.
- ✅ Extended architecture/docs portal coverage with localization API and behavior details (`ARCHITECTURE.md`, Docusaurus `localization` page, and related docs navigation updates).

## v0.6.3 - 2026-03-09

### UI and Interaction
- Improved DockSplitPane divider usability: both orientations now use a consistent 4px divider thickness with explicit resize cursors, and divider hover highlighting now matches the sidebar-resize interaction style.

### Tests
- Added `DockLayoutEngineTest` coverage to verify DockSplitPane style-class assignment and divider-node presence after DnD/rebuild flows.

### Documentation
- ✅ Added [docs/ANIMATED_GIFS.md](docs/ANIMATED_GIFS.md) as a dedicated animated feature showcase page (Drag & Drop, Side Bars, Snapping + Themes) and linked it from [README.md](README.md).

### Refactoring
- ✅ Reorganized `snapfx-demo` source layout into thematic packages (`dialog`, `editor`, `factory`, `util`) so demo classes are no longer concentrated in the root package.
- ✅ Grouped demo preview/image generation classes into `org.snapfx.demo.tools` (`MainDemoScreenshotGenerator`, `MainDemoGifGenerator`, `AnimatedGifWriter`) and updated related build-task entry points and tests.

### Build and Tooling
- ✅ Release Notes are now generated more compactly with less empty lines, improving readability and reducing noise.
- ✅ Added automated MainDemo GIF preview capture (`:snapfx-demo:captureMainDemoGif`) with scripted interaction playback (DnD, sidebar context-menu move, sidebar drag roundtrip, and theme switching), robust sidebar/icon fallback handling, root-relative output paths, classpath launch parity for consistent icon resource loading, built-in duplicate-frame collapse for smaller GIF output, and optional `gifsicle` post-optimization via `./scripts/update-main-demo-preview.ps1 -IncludeGif -OptimizeGif`.

## v0.6.2 - 2026-03-02

### Fixes
- ✅ Fixed empty-main-layout D&D re-docking: when the main layout has no root (all nodes floating), center-drop over the empty layout now resolves as a valid dock target and re-attaches the dragged node to the main layout.

### Refactoring
- ✅ Advanced the pre-`v1.0.0` maintainability refactor by decomposing `SnapFX` into dedicated thematic controllers/services for shortcuts, sidebar transient state, floating active-window/lookup behavior, and snapshot JSON parse/validation/composition handling, while preserving public API behavior.
- ✅ Continued the `SnapFX` decomposition by moving floating window ordering, hit-resolution, and remembered floating-state propagation helpers into `org.snapfx.floating.DockFloatingController`, with focused controller regression tests.
- ✅ Moved floating-window shortcut-scene binding state and logic from `SnapFX` into `org.snapfx.shortcuts.DockShortcutController`, keeping behavior intact with added controller-level JavaFX binding coverage.
- ✅ Removed additional sidebar transient-state wrapper methods from `SnapFX` by delegating directly to `DockSideBarController` where the behavior is owned.
- ✅ Moved shortcut target/scene/tab-pane resolver helpers from `SnapFX` into `DockShortcutController` and removed the duplicated `SnapFX` private helper block.
- ✅ Centralized floating pin/snap/initial always-on-top configuration application in `DockFloatingController` and switched `SnapFX` floating-setting flows to delegate to that shared path.
- ✅ Moved floating-window registry helpers (active host resolution and remove/lookup flow) from `SnapFX` into `DockFloatingController` and switched attach/close/placement-restore paths to those shared controller methods.
- ✅ Moved shortcut tab-navigation and active dock-node resolver logic from `SnapFX` into `DockShortcutController`, keeping `SnapFX` focused on shortcut action orchestration.

### Tests
- ✅ Added regression coverage for empty-layout drop-zone collection and validation (`DockLayoutEngineTest`, `DockDragServiceTest`) plus resolved-drop handling into an empty main layout (`SnapFXTest`).
- ✅ Expanded maintainability-refactor regression coverage with dedicated controller/service tests for shortcut, sidebar, floating, and snapshot-handling slices.
- ✅ Added `DockSideBarControllerTest` coverage for null-resolver handling in `closeTransientOverlays(...)` to safeguard direct controller delegation paths.
- ✅ Extended `DockShortcutControllerTest` with resolver coverage for node/scene and active-tab-pane fallback resolution paths.
- ✅ Extended `DockFloatingControllerTest` with coverage for floating pin/snap setting application and initial always-on-top resolution.
- ✅ Extended `DockFloatingControllerTest` with coverage for active placement-host resolution and floating-window registry removal behavior.
- ✅ Extended `DockShortcutControllerTest` with coverage for tab-relative selection behavior and active dock-node resolution from tab mapping and fallback root.

### Documentation
- ✅ Redundant documentation link to snapfx.org in README.md removed, Badges added/updated.
- ✅ Added a Maven Central publishing section to [RELEASING.md](RELEASING.md) with required secrets, local validation commands, release URL override options, and stable-tag publish checklist items.
- ✅ Added release-checksum documentation to [RELEASING.md](RELEASING.md), including generated file locations and local verification commands.
- ✅ Added a release-notes quick-start template (Windows/macOS/Linux startup commands) to [RELEASING.md](RELEASING.md)
- ✅ Updated release-readiness status docs ([STATUS.md](STATUS.md), [DONE.md](DONE.md), [ROADMAP.md](ROADMAP.md)
- ✅ Documented optional `DISCORD_RELEASE_WEBHOOK` setup in [RELEASING.md](RELEASING.md) for release-note Discord notifications.

### Build and Tooling
- ✅ Added Sonatype Central publish repository wiring for `snapfx-core` with environment/property-based credential support (`MAVEN_CENTRAL_USERNAME` / `MAVEN_CENTRAL_PASSWORD`) and signing-secret preflight checks for remote publish tasks.
- ✅ Extended the release workflow with a stable-tag `publish-maven-central` job that is policy-gated to versions `>= v1.0.0`, and gated final GitHub release publishing on successful/explicitly skipped Central publish execution.
- ✅ Added release-asset SHA256 generation in the release workflow and publish of matching `*.sha256` files for base and jpackage artifacts.
- ✅ Added Discord release-note notifications to the tag-based release workflow, posting generated `git-cliff` notes to an optional `DISCORD_RELEASE_WEBHOOK` repository secret.

## v0.6.1 - 2026-02-28

### Documentation
- ✅ Expanded Docusaurus content baseline with dedicated User Guide, First Layout tutorial, and Examples pages.
- ✅ Updated docs navigation and entry pages (`intro`, `getting-started`, sidebar) to surface the new onboarding flow.
- ✅ Refreshed docs link hygiene (clickable references instead of URL code formatting where applicable) and updated release-status content to reflect current `v0.6.x` progress.

## v0.6.0 - 2026-02-28

### CI and Documentation
- ✅ Switched GitHub Pages publishing from plain JavaDoc output to a Docusaurus documentation portal at `https://snapfx.org/`, while bundling generated API JavaDoc under `https://snapfx.org/api/`.
- ✅ Updated `.github/workflows/docs-pages.yml` to build JavaDoc plus Docusaurus (`website/`) and deploy a single combined Pages artifact with `CNAME` support.

### Documentation
- ✅ Improved public-facing README/API discoverability wording and aligned release/status planning docs to the docs-portal baseline.
- ✅ Added Docusaurus baseline source under `website/` (config, sidebars, starter docs pages, custom CSS, and site assets).
- ✅ Documented the policy to defer multi-version docs/API publication until post-`1.0.0` (pre-`1.0.0` remains latest-only).

## v0.5.0 - 2026-02-28

### Documentation
- ✅ Added an explicit release-readiness version lane plan (`0.5.x` to `0.9.x`) with a controlled `1.0.0` public-launch cut policy.
- ✅ Refined demo smoke validation guidance in [RELEASING.md](RELEASING.md): required local-OS smoke per RC, cross-OS checks as nice-to-have, per-OS start commands/checklist, and optional CI startup-smoke scope.
- ✅ Started and completed the `0.5.x` JavaDoc remediation track, making `:snapfx-core:javadoc --rerun-tasks` warning-free.
- ✅ Tightened AGENTS collaboration rules to require full JavaDoc updates for every new/changed public/protected API element in the same change.

## v0.4.0 - 2026-02-25

### Build and Test
- ✅ Added `DockGraphTest` coverage for sidebar panel width defaults/validation/lock behavior.
- ✅ Added `DockLayoutSerializerTest` coverage for sidebar panel width roundtrip persistence and legacy missing-width fallback behavior.
- ✅ Added `DockGraphTest` coverage for index-based sidebar insertion, same-side reorder, cross-side moves, clamped insertion bounds, and lock-mode no-op behavior (foundation for exact-position sidebar DnD).
- ✅ Added `SnapFXTest` coverage for sidebar strip-target DnD insertion/reordering, sidebar insert-preview visibility, sidebar strip icon drag wiring, and pinned-sidebar-node source handling in resolved/unresolved drop paths (main-layout drop + float fallback).
- ✅ Added `SnapFXTest` coverage for sidebar strip/panel context menus (restore, move-to-other-side, pin-panel toggle, and lock-aware disabled state).
- ✅ Added `SnapFXTest` coverage for sidebar panel width API behavior, save/load roundtrips, rendered panel widths in pinned/overlay modes, resize-handle presence, and runtime width clamping.
- ✅ Added `DockLayoutEngineTest` and `DockFloatingWindowTest` coverage for framework sidebar move context-menu actions (header/tab menu callbacks, lock-aware disabling, and floating-layout callback forwarding).
- ✅ Added `MainDemoTest` coverage for the temporary MainDemo DockDebugOverlay HUD disable switch used while sidebar interaction work is in progress.
- ✅ Added `MainDemoTest` coverage for sidebar Settings width controls (API-to-settings parity wiring).
- ✅ Added `MainDemoTest` regression coverage to keep the MainDemo outer Debug/Settings split divider stable while dock layouts rebuild.
- ✅ Added `SnapFXTest` coverage for `DockSideBarMode` defaults and sidebar rendering behavior (`AUTO`, `ALWAYS`, `NEVER`), including hidden-sidebar state preservation under `NEVER`.
- ✅ Added `DockLayoutEngineTest` coverage to hide framework `Move to Left/Right Sidebar` context-menu items when sidebar move callbacks are unavailable (used by `DockSideBarMode.NEVER`).
- ✅ Added `MainDemoTest` coverage for the new sidebar mode Settings control (`DockSideBarMode`) and SnapFX API parity wiring.
- ✅ Added `SnapFXTest` regression coverage for right sidebar overlay resize-handle pick/z-order behavior and width updates in unpinned mode.

### Framework and UI
- ✅ Added `DockGraph.pinToSideBar(DockNode, Side, int)` for deterministic sidebar insertion/reordering with clamped index handling, enabling upcoming sidebar DnD drop-position support.
- ✅ Added a Phase-D sidebar DnD baseline in `SnapFX`: unresolved drag releases can now drop into visible sidebar icon strips with exact insertion index resolution, sidebar strip icons now act as drag sources (including drag-outside fallback), the strip renders a visible insert-position line during drag hover, and pinned sidebar nodes are handled correctly when dragged back to the main layout, into floating windows, or into float fallback.
- ✅ Added framework `Move to Left Sidebar` / `Move to Right Sidebar` actions to dock-node header and tab context menus (including floating layouts), wired to the existing SnapFX pin-to-sidebar flow with lock-aware disabling.
- ✅ Added framework sidebar-node context menus on sidebar strip icons and expanded sidebar panel headers with built-in `Restore from Sidebar`, `Move to Left/Right Sidebar`, and `Pin/Unpin Sidebar Panel` actions (lock-aware).
- ✅ Added per-side resizable sidebar panel widths in `SnapFX` (shared by pinned and overlay modes) with runtime clamping, resize handles, `SnapFX` width APIs, `DockGraph` width state, and `DockLayoutSerializer` persistence (`panelWidth`).
- ✅ Added `DockSideBarMode` (`ALWAYS` / `AUTO` / `NEVER`) to SnapFX and MainDemo Settings, with empty-strip rendering in `ALWAYS` and framework sidebar move context-menu suppression in `NEVER`.
- ✅ Temporarily disabled the MainDemo `DockDebugOverlay` D&D HUD while sidebar interaction work continues; a post-sidebar fix/re-enable follow-up is tracked for background rendering, top-left clipping, and incorrect `none` diagnostics text.
- ✅ Fixed MainDemo debug/settings split divider jumps during dock-layout rebuilds by updating dock content inside a persistent split-host container instead of replacing the split item.
- ✅ Fixed unpinned right-sidebar overlay resizing by making resize handles explicitly bounds-pickable and rendering them above overlay panel chrome/shadow (prevents right-side hit-target occlusion).

### Documentation
- ✅ Re-scoped the next sidebar Phase 2 work from hover auto-hide to higher-value interaction parity (sidebar DnD, framework context-menu actions, and resizable sidebar widths) in planning/status docs.
- ✅ Updated planning/status docs to mark the sidebar DnD strip-target baseline (including strip-icon drag source + insert-position line feedback) as completed and narrow the remaining Phase 2 DnD parity work.
- ✅ Updated planning/status docs to mark the framework sidebar move context-menu baseline as completed and narrow the remaining context-menu scope to sidebar restore/context parity plus resize work.
- ✅ Updated planning/status docs to mark sidebar strip/panel context-menu parity as completed and re-focus remaining Phase 2 work on DnD parity/polish plus resizable sidebar widths.
- ✅ Updated planning/status docs to mark sidebar width resize/persistence as completed and re-focus remaining Phase 2 work on DnD parity/polish only; added architecture/ADR documentation for sidebar width state and runtime clamping.
- ✅ Added a post-sidebar `DockDebugOverlay` fix/re-enable follow-up to roadmap/status docs and documented the temporary MainDemo HUD disable.
- ✅ Refreshed `docs/images/main-demo.png` after temporarily disabling the MainDemo `DockDebugOverlay` HUD during sidebar work.
- ✅ Updated planning/status docs to note the MainDemo debug/settings split divider stability fix while sidebar work continues.
- ✅ Updated planning/status docs to track the right-overlay sidebar resize-handle reliability fix during Phase 2 sidebar interaction work.
- ✅ Marked sidebar interaction parity (Phase 2 current scope) as complete after adding `DockSideBarMode`, and deferred broader panel-surface sidebar DnD targeting/preview extensions to optional backlog items.
- ✅ Documented sidebar visibility mode and framework sidebar-menu gating behavior in [ARCHITECTURE.md](ARCHITECTURE.md) and ADR [docs/adr/0005-sidebar-visibility-mode-and-framework-menu-gating.md](docs/adr/0005-sidebar-visibility-mode-and-framework-menu-gating.md).

## v0.3.0 - 2026-02-24

### Build and Test
- ✅ Added `SnapFXTest` build-layout structure coverage for framework sidebar rendering (collapsed strip vs. pinned-open panel states), regression coverage for configurable active-icon collapse behavior in pinned sidebars, and a sidebar-restore placement regression test covering tab-parent collapse fallback; added `DockGraphTest` coverage for `unpinFromSideBar(...)`; updated sidebar menu-title helper assertions for the new pinned/collapsed wording; full suite now runs with 278 tests.
- ✅ Added `DockGraphTest` coverage for pinned side-bar model behavior (pin/restore, side switching, lock-mode no-op behavior, and dock-node counting with pinned entries).
- ✅ Added `DockLayoutSerializerTest` coverage for side-bar persistence roundtrips (sidebar pinned-open state, pinned entries, restore-anchor roundtrip behavior, and sidebar-only layouts); full suite now runs with 267 tests.
- ✅ Added `SnapFXTest` coverage for the new side-bar facade APIs (pin/restore, pinned-open behavior under lock, and save/load roundtrip preservation via `SnapFX.saveLayout(...)` / `loadLayout(...)`).
- ✅ Added `MainDemoTest` coverage for sidebar menu/list label helpers used by the new Phase-C manual test controls; full suite now runs with 272 tests.
- ✅ Added `MainDemoTest` coverage for the `MainDemo` FileChooser helper refactor (shared layout/editor chooser builders and editor save-default resolution), plus theme-resource coverage for runtime theme switching in settings.
- ✅ Added `SnapFXTest` coverage for automatic default stylesheet application during `initialize(...)` and runtime theme switching via the new theme stylesheet API (including floating-scene propagation and invalid-resource validation).
- ✅ Added named-theme catalog coverage (`Light`/`Dark`) in `SnapFXTest` and `MainDemoTest` (named map/list exposure plus fallback name resolution), and validated the refactored theme helpers after extraction from `SnapFX`.
- ✅ Removed obsolete `SimpleExampleTest` stylesheet checks after framework-managed default stylesheet wiring, and moved `DockFloatingWindowTest` into the `floating` package for test-structure alignment; full suite now runs with 259 tests.

### Framework and UI
- ✅ Pre-release sidebar naming cleanup (without compatibility aliases): renamed API/model methods from ambiguous `show/hide/is...Visible` semantics to `pinOpen...`, `collapse...`, and `is...PinnedOpen`, and renamed serialized sidebar state key from `visible` to `pinnedOpen`.
- ✅ `SnapFX.restoreFromSideBar(...)` now reuses the same placement-memory restore pipeline as floating attach (preferred + neighbor anchors + fallback), fixing sidebar restore misplacement cases when pinning collapses the original parent container.
- ✅ Added `DockGraph.unpinFromSideBar(...)` to support higher-level restore strategies (for example `SnapFX` placement-memory restore) without forcing immediate model-level fallback docking.
- ✅ Added `SnapFX` option `setCollapsePinnedSideBarOnActiveIconClick(...)` (default `true`) so pinned-side-panel active-icon click collapse behavior is configurable; MainDemo exposes it in the Settings tab.
- ✅ Fixed pinned active-icon collapse so it now preserves pin mode (temporary collapse only) instead of switching the sidebar entry back to overlay/unpinned behavior.
- ✅ Fixed Phase-C sidebar interaction polish regressions: newly pinned nodes now stay collapsed by default, overlay hit-testing no longer blocks sidebar icon/panel buttons, right-side overlay panels keep the correct side on unpin, and outside-click overlay close works consistently across the main scene.
- ✅ Renamed MainDemo sidebar move actions from `Pin to ... Sidebar` to `Move to ... Sidebar` (and corresponding settings labels) to better match the actual operation.
- ✅ SnapFX now renders framework-level side bars (left/right icon strips) with IDE-like panel behavior: immediate tooltips, click-to-open overlay panels, same-icon click to close, side-local icon switching, outside-click overlay close, and pin/unpin toggle between overlay and layout-consuming side panel modes.
- ✅ MainDemo now uses the framework-rendered sidebar UI for Phase-C testing and updates sidebar wording to `Pinned Open` / `Collapse` (`pinned` / `collapsed`) to match the new behavior semantics.
- ✅ Added Phase-C side-bar foundations in `DockGraph`: pinned sidebar state per side, pinned-open sidebar flags, deterministic `pinToSideBar(...)` / `restoreFromSideBar(...)` workflows, and layout-ID assignment for detached pinned nodes.
- ✅ Extended `DockLayoutSerializer` to persist and restore sidebar entries (including pinned-open state and remembered main-layout restore anchors), and to support sidebar-only layout payloads without a main root.
- ✅ Added `SnapFX` facade APIs for side bars (`pinToSideBar`, `restoreFromSideBar`, `pinOpenSideBar`, `collapsePinnedSideBar`, pinned-open/query accessors) so Phase-C workflows are testable without direct `DockGraph` calls.
- ✅ MainDemo now includes Phase-C pinned side-bar manual test controls in the Settings tab (dock-node pin actions, left/right pinned lists, restore actions, pin-open/collapse toggles) and Layout-menu entries for pin/restore/pin-open workflows.
- ✅ MainDemo now renders visible left/right sidebar strips for pinned nodes (driven by the new sidebar model state + pinned-open flags) with restore and side-switch actions for manual Phase-C validation.
- ✅ Refactored `MainDemo` FileChooser setup into reusable helper functions shared by `saveLayout`/`loadLayout` and `openTextFileInEditor`/`chooseEditorSaveTargetFile`, with centralized extension-filter constants.
- ✅ SnapFX now applies the default stylesheet automatically during `initialize(...)` and exposes runtime theme switching via `setThemeStylesheet(...)`.
- ✅ Added `snapfx-dark.css` and wired a theme selector into MainDemo Settings so light/dark switching uses the SnapFX API live.
- ✅ Replaced theme-ID handling with a simpler named theme catalog (`Light`, `Dark`) exposed via `SnapFX.getAvailableThemeStylesheets()` / `getAvailableThemeNames()`, while keeping path-based `setThemeStylesheet(...)`.
- ✅ Extracted stylesheet resolution/application logic from `SnapFX` into dedicated classes under `org.snapfx.theme` (`DockThemeCatalog`, `DockThemeStylesheetManager`) to reduce `SnapFX` complexity.

### Maintainability and Collaboration
- ✅ Introduced `DockThemeStyleClasses`, replacing hardcoded style class constants with members of this class for better maintainability and consistency across the codebase.

### Documentation
- ✅ Documented sidebar overlay/pin rendering state split in [ARCHITECTURE.md](ARCHITECTURE.md) and ADR [docs/adr/0003-sidebar-overlay-and-pin-rendering-state-split.md](docs/adr/0003-sidebar-overlay-and-pin-rendering-state-split.md).
- ✅ Updated sidebar interaction docs to include the configurable pinned active-icon collapse policy (default collapse).
- ✅ Documented that sidebar restore now reuses the floating-style placement-memory restore strategy in architecture/ADR docs.
- ✅ Updated [STATUS.md](STATUS.md), [DONE.md](DONE.md), and [ROADMAP.md](ROADMAP.md) to reflect framework-level sidebar rendering progress and current test totals.
- ✅ Refreshed `docs/images/main-demo.png` after switching MainDemo back to framework-rendered sidebars.
- ✅ Updated [STATUS.md](STATUS.md), [DONE.md](DONE.md), and [ROADMAP.md](ROADMAP.md) to reflect the Phase-C sidebar foundation slice and current test totals.
- ✅ Updated `docs/images/main-demo.png` preview after MainDemo Settings/Layout menu changes for Phase-C sidebar testing controls.
- ✅ Refreshed `docs/images/main-demo.png` again after adding visible pinned-sidebar strips to the MainDemo layout.
- ✅ Updated README/ARCHITECTURE docs for automatic stylesheet handling and runtime theme switching.
- ✅ Added ADR [docs/adr/0002-runtime-theme-stylesheet-management.md](docs/adr/0002-runtime-theme-stylesheet-management.md) for theme lifecycle ownership and API behavior.

## v0.2.6 - 2026-02-17

### Build and Test
- ✅ Added `MainDemoTest` coverage for floating snap-target settings resolution used by the debug settings panel and added `SnapFXTest` regression coverage for host-aware floating reattach restore/fallback behavior (float-button + unresolved-drag detach paths), including three-window floating-layout detach/attach roundtrip cases (top-left/top-right/bottom) and detach-close-remaining-attach fallback cases; full suite now runs with 245 tests.

### Framework and UI
- ✅ MainDemo Settings tab now includes floating-window snapping controls for API verification: enable toggle, snap distance, and snap-target selection (`SCREEN`, `MAIN_WINDOW`, `FLOATING_WINDOWS`).
- ✅ `attachFloatingWindow(...)` now restores detached floating-sub-layout nodes to remembered host context when possible (preferred/neighbor anchors), with deterministic silent fallback to active host-root or main layout when anchors are unavailable, including cases where source-layout neighbors changed after detach.

### Documentation
- ✅ Added a persistent collaboration rule in [AGENTS.md](AGENTS.md): every SnapFX API function must be represented in the MainDemo Settings tab for manual verification.
- ✅ Added a persistent collaboration rule in [AGENTS.md](AGENTS.md): significant design decisions must be documented in JavaDoc, [ARCHITECTURE.md](ARCHITECTURE.md), and ADRs under `docs/adr/`.
- ✅ Added ADR [docs/adr/0001-floating-reattach-placement-strategy.md](docs/adr/0001-floating-reattach-placement-strategy.md) and updated architecture/readme/status docs to reflect the new reattach strategy and documentation baseline.
- ✅ Updated [STATUS.md](STATUS.md), [DONE.md](DONE.md), and [ROADMAP.md](ROADMAP.md) to reflect the new reattach behavior and current test totals.

## v0.2.5 - 2026-02-16

### Build and Test
- ✅ Added serializer/API regression tests for layout-load failures (`blank`, malformed JSON, missing required fields, invalid tab index), expanded floating-title-bar drag continuity coverage (release/reset + non-primary guards), resize-min/cursor reliability coverage, persistence edge-case coverage for complex floating snapshots plus unknown-node placeholder diagnostics, unsupported-type recovery/custom-fallback coverage (including SnapFX + DemoNodeFactory integration), dock-node-header context-menu dismiss-on-press regression coverage, unresolved floating-sub-layout D&D detach regression coverage, and floating-window snapping coverage (engine scoring, overlap-aware candidate generation, drag edge snapping, adjacent-edge alignment, main-window parity checks including shadow-inset compensation, and API propagation/validation); full suite now runs with 234 tests.

### Framework and UI
- ✅ Added `DockLayoutLoadException` with JSON-location context for deserialization failures.
- ✅ `DockLayoutSerializer.deserialize(...)` now throws precise typed load errors instead of printing to `System.out`/`System.err`.
- ✅ `SnapFX.loadLayout(...)` now throws `DockLayoutLoadException` and validates payloads before applying them so invalid layouts do not partially apply.
- ✅ MainDemo now shows a user-facing error dialog for invalid layout files, including detailed load failure context.
- ✅ Floating window title-bar dragging now continues while the pointer leaves the title-bar node (scene-level drag tracking after title-bar press).
- ✅ Floating title-bar clicks now hide visible floating context menus immediately, and maximized restore-on-drag requires a deliberate threshold.
- ✅ Dock-node header presses now hide visible dock-node header context menus, including clicks directly on the same header toolbar area.
- ✅ Floating resize now respects effective stage/content minimum constraints and applies resize cursors reliably over interactive targets.
- ✅ MainDemo error dialogs are now owner-aware and attach to the primary stage when available (better multi-monitor behavior).
- ✅ Unknown/unsupported serialized node types now recover without aborting layout load: `DockLayoutSerializer` routes them through `DockNodeFactory` fallback hooks and otherwise inserts framework diagnostic placeholders (including node-id and JSON-path context).
- ✅ Unresolved D&D releases from multi-node floating sub-layouts now detach the dragged node into a new floating window (matching float-button/context-menu behavior).
- ✅ Added floating-window snapping MVP: title-bar drag can snap against screen work-area edges, main window edges, and peer floating-window edges with configurable enable/targets/distance API in `SnapFX`; snapping to main and peer windows now requires perpendicular overlap and supports adjacent-edge snapping, and main-window snapping compensates decorated-stage shadow insets.
- ✅ Refactored snapping internals to centralize candidate generation and overlap-aware logic in `DockFloatingSnapEngine`, removing unused helper paths and reducing `DockFloatingWindow` complexity.

### Documentation
- ✅ Updated README/ARCHITECTURE persistence examples to show `loadLayout(...)` / `deserialize(...)` error handling with `DockLayoutLoadException`.

## v0.2.4 - 2026-02-16

### Build and Test
- ✅ Removed obsolete JavaFX test JVM module flags that caused classpath/module warning noise (`24ac0bc`).
- ✅ Stabilized JavaFX module-path test runtime without FXML assumptions (`e8197a9`).
- ✅ Migrated plugin/dependency versions to `gradle/libs.versions.toml` and reduced duplicated build configuration (`517b5db`).
- ✅ Expanded shortcut, context-menu, and demo-accelerator coverage in unit tests; full suite now runs with 191 tests.

### Framework and UI
- ✅ Added configurable framework keyboard shortcut API in `SnapFX` (`setShortcut`, `clearShortcut`, `resetShortcutsToDefaults`, `getShortcuts`).
- ✅ Added default shortcut actions for `Ctrl+W`, `Ctrl+Tab`, `Ctrl+Shift+Tab`, `Escape`, and `Ctrl+Shift+P` with active tab/node/floating-window resolution.
- ✅ Added app-level `F11` fullscreen shortcut wiring in `MainDemo` (kept outside framework defaults).
- ✅ Hardened ESC drag cancellation in `DockDragService` so active drags cancel even while mouse is still pressed.
- ✅ Bound shortcut key filters to floating-window scenes so framework shortcuts also trigger while floating windows are focused.
- ✅ Added context menus for tabs, dock-node headers, split panes, and floating title bars (including `Attach to Layout` plus always-on-top toggle with control-icon parity).
- ✅ Added floating float-action availability policy so single-node floating layouts hide the `Float` context action (matching existing button behavior).
- ✅ Added close/float control-glyph icons to dock-node and tab context-menu actions for visual parity with header/tab buttons.
- ✅ Reworked DockNode icon model to image-based rendering so each view creates its own icon node, preventing parent-sharing losses in floating title bars.
- ✅ Floating title-bar icon now tracks active tab selection in floating tab layouts.
- ✅ Hardened drop-zone edge-size clamping for tiny bounds so drag hover no longer throws `Math.clamp` min/max-order exceptions.
- ✅ Tab headers for nested container layouts now use representative DockNode title/icon summaries (`Title +N`) instead of container class names.

### Documentation
- ✅ Split repository workflow content out of [README.md](README.md) into dedicated [CONTRIBUTING.md](CONTRIBUTING.md) and [RELEASING.md](RELEASING.md) (`6f93d0a`).
- ✅ Tightened markdown guardrails and clarified MIT personal/commercial usage wording (`34a5ac8`).
- ✅ Refocused [STATUS.md](STATUS.md) to open-issues-only tracking and moved completed-history logging fully to [CHANGELOG.md](CHANGELOG.md).
- ✅ Removed roadmap version-track metadata, moved overall progress to the top, and aligned roadmap fixed-item references to [CHANGELOG.md](CHANGELOG.md).
- ✅ Removed historical delta suffixes from [STATUS.md](STATUS.md) current-state bullets and added roadmap update guidance for progress-percentage recalculation.
- ✅ Updated README/STATUS/DONE/ROADMAP to reflect shortcut API baseline, app-level shortcut separation, and current test totals.
- ✅ Updated README/STATUS/DONE/ROADMAP to reflect delivered context menus and remaining context-menu extensibility API work.

## v0.2.3 - 2026-02-16

### Fixes
- ✅ CI/release workflows now run JavaFX tests via `xvfb-run -a` to avoid Linux headless toolkit initialization failures (`3f14cfc`).

## v0.2.2 - 2026-02-15

### Fixes
- ✅ `gradlew` is tracked as executable (`100755`) so Linux CI/release runners can execute the wrapper reliably (`c306575`).

## v0.2.1 - 2026-02-15

### CI and Release
- ✅ Added tag-triggered GitHub Release automation for `v*` tags with `git-cliff` release notes (`a3f230c`).

## v0.2.0 - 2026-02-15

### Floating Window and Close Workflow
- ✅ Expanded floating windows from single-node hosts to full dock-subtree hosts with split/tab layouts (`ea0807f`).
- ✅ Added floating window persistence in save/load snapshots including bounds and subtree restoration (`6cf6bf4`).
- ✅ Added source-aware close callback hooks and configurable default close behavior (`HIDE` / `REMOVE`) (`8fe50d0`).
- ✅ Improved floating UX for lock mode, overlapping-window targeting, float extraction from floating sub-layouts, and control reliability (`c77a6f1`, `7262464`, `89cfaf2`, `dd2ef66`).
- ✅ Added configurable floating pin behavior and always-on-top event/persistence support (`205540e`).

### Demo and UI
- ✅ Added editor close-hook flow with Save / Don't Save / Cancel behavior for dirty editors (`2893dea`).
- ✅ Added demo text file workflow (`Open`, `Save`, `Save As`) and improved menu icon parity for hidden/float/attach actions (`2893dea`, `610224c`).
- ✅ Extracted About dialog into a dedicated component with branding, links, and test coverage (`9149865`).
- ✅ Applied multi-size SnapFX app icon assets in demo and documentation (`cbfffd3`).
- ✅ Fixed floating maximize/restore behavior (double-click and drag-from-maximized parity) (`0462d3b`).
- ✅ Replaced hardcoded vector control icons with CSS-driven glyph styling for dock/floating controls (`833e046`).

### Build, Versioning, and Workflow
- ✅ Switched to tag-driven versioning with `gradle-jgitver` (`fba9c60`).
- ✅ Added automated MainDemo preview screenshot script and workflow rule for visual changes (`4640331`, `63f7340`).
- ✅ Added split ratio API (`setRootSplitRatios(...)`, `setSplitRatios(...)`) and used it in MainDemo default layout (`0db6954`).
- ✅ Cleaned repository workflow state (moved [AGENTS.md](AGENTS.md) to project root and removed legacy `.ai` folder) (`6852bf1`).

### Documentation
- ✅ Synced roadmap/status/done docs with phase transitions and current state (`5f434da`, `2b9c5e0`, `8603d3b`).
- ✅ Fixed markdown encoding/mojibake artifacts in roadmap/docs (`28d0683`).
- ✅ Enforced markdown status-icon consistency and updated collaboration guardrails (`0d36555`).

### Detailed History Migrated from [STATUS.md](STATUS.md)
- ✅ MainDemo close callbacks now prompt only for dirty editor nodes (Save / Don't Save / Cancel) before closing.
- ✅ MainDemo added editor file actions (`Open Text File`, `Save Active Editor`, `Save Active Editor As`) with dirty-title markers.
- ✅ Floating windows support close-to-hidden behavior and keep hidden-node workflows consistent.
- ✅ Floating lock mode propagates correctly and floating title-bar controls hide/disable while locked.
- ✅ Overlapping floating/main surfaces now resolve preview/drop to the frontmost window only.
- ✅ Floating windows now render drag/drop zones and indicators like the main layout.
- ✅ Floating title-bar interactions were stabilized (attach, maximize/restore, close, drag-from-maximized behavior).
- ✅ Tab-header float button click handling was fixed to avoid drag-handler interception.
- ✅ MainDemo floating-window list updates reliably for all float/attach paths.
- ✅ MainDemo reset-to-default now closes floating windows and clears hidden state.
- ✅ Added source-aware close/pin event callbacks and always-on-top persistence in floating snapshots.
- ✅ Added CSS-based dock/floating control glyph styling and aligned close-button visual consistency.
- ✅ Added automated MainDemo screenshot update workflow and refreshed preview assets after visual changes.
- ✅ Added split ratio API usage in MainDemo (`25% | 50% | 25%`) and regression coverage.
- ✅ Added deterministic editor close-decision policy tests and About dialog coverage.
- ✅ CI/release docs and workflows aligned with tag-driven release notes and artifact publishing.

## v0.1.0 - 2026-02-15

### Core Framework Baseline
- ✅ Initialized SnapFX project structure with model/view/dnd/persistence/demo components (`992320b`).
- ✅ Delivered core docking model and layout behavior with SplitPane flattening, auto-cleanup, and DockGraph integrity checks (phase-1 baseline).
- ✅ Added hidden-node workflows, debug tooling, and module-system setup (`module-info.java`) with Java 21/JavaFX 21 alignment.
- ✅ Introduced persistent node IDs and `DockNodeFactory` for cross-session layout restoration.

### Drag and Drop Stability
- ✅ Fixed critical DnD regressions around empty containers, target invalidation, and post-drop rebuild reliability.
- ✅ Fixed tab-related DnD behavior (tab target activation, reordering stability, insert targeting, split edge docking, and divider preservation).
- ✅ Improved ghost overlay behavior and drop-zone handling.

### Testing and Quality
- ✅ Established testing policy baseline requiring regression coverage for bug fixes.
- ✅ Added broad test coverage expansions for edge cases, large-layout stress scenarios, and memory cleanup behavior.
- ✅ Added/refined regression tests for critical DnD and persistence fixes.

### Refactoring and Documentation
- ✅ Performed a broad readability/maintainability refactor pass across model, layout engine, drag service, and demo components.
- ✅ Updated README/STATUS/DONE/ROADMAP for phase-1 closure and project orientation.

### Detailed History Migrated from [STATUS.md](STATUS.md)
- ✅ Fixed critical DnD bug where operations stopped after first drop by rebuilding views on revision changes.
- ✅ Fixed tab DnD regression where moved tabs lost drag capability due to stale layout-engine caches.
- ✅ Fixed empty-container/orphaned-container regressions by reordering cleanup (flatten first, then cleanup).
- ✅ Fixed target invalidation after `undock()` by re-resolving targets in restructured trees.
- ✅ Introduced persistent custom node IDs and factory-based node recreation for save/load across sessions.
- ✅ Synced locked-state behavior after layout load and added regression coverage.
- ✅ Implemented hidden-nodes close/restore integration across the UI lifecycle.
- ✅ Added and refined DockGraph debug tooling (tree export, activity log tracking, color-coded log entries).
- ✅ Verified nested TabPane behavior and documented accepted structure constraints.
- ✅ Expanded tests for performance (50+ nodes), memory cleanup, no-op/boundary operations, and layout optimization paths.

## Pre-Release Bootstrap (Before v0.1.0)

### Repository Start
- ✅ Initial repository bootstrap commit (`9421801`, 2021-08-04).
