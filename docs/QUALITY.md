# Pre-release performance and accessibility checks

Measured on Windows on 2026-12-16. Repeat after changing the rendering pipeline, controls, navigation or media. Timings are local observations, not CI limits.

## JavaFX 21

Run `./gradlew :snapfx-core:test --tests "*DockLayoutEngineTest" --rerun-tasks` on a desktop or under Xvfb. The test report includes a line beginning with `60 panels`. Six groups of ten panels were laid out at 1440 × 900. After 20 warm-up queries, collecting drop zones and resolving a target over 100 pointer positions took a median 2.70 ms and p95 5.93 ms in isolation. During the full suite the same test measured 1.54 ms and 2.14 ms. This measures target selection, excluding painting, event delivery and window composition.

The cache held 67 views through the queries and none after clearing. The suite also exercises 55-panel detach/attach cycles, listener disposal, stage reachability and large graph moves. These are retention checks, not a heap profile.

Header controls must expose their localized action through JavaFX's accessible text query and remain keyboard traversable. Sidebar and floating actions use the same tooltip binding. During manual release checks, use Tab and Shift+Tab to enter and leave headers. Check the focus outline and use Space to activate actions. With a native screen reader, check the announced action after changing the locale or toggling pin and maximize. Verify focus after closing a panel. Automated checks cannot confirm speech output or the usability of every drag operation without a mouse.

## Documentation

Build the website, serve the production output locally and use Chrome on a cold page. These Lighthouse 12.8.2 mobile runs used headless Chrome with GPU disabled and an uncompressed local server. Results vary with CPU load, caching and delivery compression.

| Page | Performance before → after | Transfer before → after | Final LCP | Accessibility before → after |
| --- | --- | --- | --- | --- |
| Home | 69 → 84 | 794 → 737 KiB | 4.5 s | 100 → 100 |
| Architecture | 85 → 86 | 1054 → 940 KiB | 4.1 s | 96 → 100 |
| Gallery | 81 → 69 | 875 → 785 KiB | 5.6 s | 96 → 100 |

The search index now loads on demand. Initial transfer fell on all three pages. The gallery's largest visible element is the first video poster. Its slower second run warrants repeated measurement on the deployed site before making claims about load time.

Run axe-core 4.10.3 with WCAG A and AA rules through 2.2, reduced motion enabled, at 1366 × 900 light and 390 × 900 dark. Visit the homepage and every guide. Before remediation, axe reported links distinguished by color alone, low-contrast XML tokens and two narrow tables inaccessible by keyboard. After remediation, all 52 scans reported zero violations. This does not certify WCAG conformance.

Check Ctrl/Cmd+K, type “save layout”, press ArrowDown and Enter and verify the persistence section opens. Check Escape, focus return and the JavaDoc link. Verify the diagram controls expose selected states, motion can be reduced and video controls remain reachable. Repeat at 360 and 1440 px with opposite themes.
