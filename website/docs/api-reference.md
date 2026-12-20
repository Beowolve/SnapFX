# API map

The supported surface consists of the public and protected declarations in the packages exported by `org.snapfx`. Use the facade for workspace operations and the model for direct layout editing. Packages outside those exports are implementation details even on the classpath. See the [migration guide](/release-status) when upgrading from an earlier version.

Start with [SnapFX](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html). The [generated JavaDoc](https://snapfx.org/api/) includes signatures, exceptions and package details. Its search also finds members by method name.

| Task | API | Guide |
| --- | --- | --- |
| Set up a workspace | [SnapFX](https://snapfx.org/api/org.snapfx/org/snapfx/SnapFX.html) | [First layout](/tutorial-first-layout) |
| Inspect the tree | [DockGraph](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockGraph.html), [DockNode](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockNode.html) | [Model](/user-guide) |
| Arrange a group | [DockPosition](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockPosition.html), [DockSplitPane](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockSplitPane.html), [DockTabPane](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockTabPane.html) | [Docking](/docking) |
| Customize a panel | [DockPanelAction](https://snapfx.org/api/org.snapfx/org/snapfx/model/DockPanelAction.html), [DockMaximizeButtonMode](https://snapfx.org/api/org.snapfx/org/snapfx/view/DockMaximizeButtonMode.html) | [Actions and permissions](/configuration#panel-actions-and-permissions) |
| Tune feedback | [DockDropVisualizationMode](https://snapfx.org/api/org.snapfx/org/snapfx/dnd/DockDropVisualizationMode.html) | [Overlay](/docking#read-the-overlay) |
| Float and align | [DockFloatingWindow](https://snapfx.org/api/org.snapfx/org/snapfx/floating/DockFloatingWindow.html), [DockFloatingSnapTarget](https://snapfx.org/api/org.snapfx/org/snapfx/floating/DockFloatingSnapTarget.html) | [Windows](/floating) |
| Pin a tool | [DockSideBarMode](https://snapfx.org/api/org.snapfx/org/snapfx/sidebar/DockSideBarMode.html) | [Sidebars](/sidebars) |
| Intercept close | [DockCloseBehavior](https://snapfx.org/api/org.snapfx/org/snapfx/close/DockCloseBehavior.html), [DockCloseDecision](https://snapfx.org/api/org.snapfx/org/snapfx/close/DockCloseDecision.html) | [Closing](/closing) |
| Rebind actions | [DockShortcutAction](https://snapfx.org/api/org.snapfx/org/snapfx/shortcuts/DockShortcutAction.html) | [Shortcuts](/shortcuts) |
| Restore a session | [DockNodeFactory](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockNodeFactory.html), [DockLayoutLoadException](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockLayoutLoadException.html) | [Persistence](/persistence) |
| Store content | [DockNodeContentSerializer](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockNodeContentSerializer.html), [DockLayoutSerializer](https://snapfx.org/api/org.snapfx/org/snapfx/persistence/DockLayoutSerializer.html) | [Format](/format) |
| Style controls | [DockSplitterStyleMode](https://snapfx.org/api/org.snapfx/org/snapfx/DockSplitterStyleMode.html), [DockUserAgentThemeMode](https://snapfx.org/api/org.snapfx/org/snapfx/DockUserAgentThemeMode.html) | [Themes](/themes) |
| Localize | [DockLocalizationProvider](https://snapfx.org/api/org.snapfx/org/snapfx/localization/DockLocalizationProvider.html), [DockResourceBundleLocalizationProvider](https://snapfx.org/api/org.snapfx/org/snapfx/localization/DockResourceBundleLocalizationProvider.html) | [Localization](/localization) |
| Inspect a failure | [DockGraphDebugView](https://snapfx.org/api/org.snapfx/org/snapfx/debug/DockGraphDebugView.html), [DockDebugOverlay](https://snapfx.org/api/org.snapfx/org/snapfx/debug/DockDebugOverlay.html) | [Troubleshooting](/troubleshooting) |

For a settings panel, start with the [configuration table](/configuration). For compatibility questions, read [release and migration notes](/release-status).
