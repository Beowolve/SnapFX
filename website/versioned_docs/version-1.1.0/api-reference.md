# API map

The supported surface consists of the public and protected declarations in the packages exported by `org.snapfx`. Use the facade for workspace operations and the model for direct layout editing. Packages outside those exports are implementation details even on the classpath. See the [migration guide](/1.1.0/release-status) when upgrading from an earlier version.

Start with [SnapFX](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html). The [generated JavaDoc](https://snapfx.org/api-versions/1.1.0/) includes signatures, exceptions and package details. Its search also finds members by method name.

| Task | API | Guide |
| --- | --- | --- |
| Set up a workspace | [SnapFX](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html) | [First layout](/1.1.0/tutorial-first-layout) |
| Inspect the tree | [DockGraph](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockGraph.html), [DockNode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockNode.html) | [Model](/1.1.0/user-guide) |
| Arrange a group | [DockPosition](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockPosition.html), [DockSplitPane](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockSplitPane.html), [DockTabPane](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockTabPane.html) | [Docking](/1.1.0/docking) |
| Customize a panel | [DockPanelAction](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/model/DockPanelAction.html), [DockMaximizeButtonMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/view/DockMaximizeButtonMode.html) | [Actions and permissions](/1.1.0/configuration#panel-actions-and-permissions) |
| Tune feedback | [DockDropVisualizationMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/dnd/DockDropVisualizationMode.html) | [Overlay](/1.1.0/docking#read-the-overlay) |
| Float and align | [DockFloatingWindow](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/floating/DockFloatingWindow.html), [DockFloatingSnapTarget](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/floating/DockFloatingSnapTarget.html) | [Windows](/1.1.0/floating) |
| Pin a tool | [DockSideBarMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/sidebar/DockSideBarMode.html) | [Sidebars](/1.1.0/sidebars) |
| Intercept close | [DockCloseBehavior](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/close/DockCloseBehavior.html), [DockCloseDecision](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/close/DockCloseDecision.html) | [Closing](/1.1.0/closing) |
| Rebind actions | [DockShortcutAction](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/shortcuts/DockShortcutAction.html) | [Shortcuts](/1.1.0/shortcuts) |
| Restore a session | [DockNodeFactory](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockNodeFactory.html), [DockLayoutLoadException](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockLayoutLoadException.html) | [Persistence](/1.1.0/persistence) |
| Store content | [DockNodeContentSerializer](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockNodeContentSerializer.html), [DockLayoutSerializer](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/persistence/DockLayoutSerializer.html) | [Format](/1.1.0/format) |
| Style controls | [DockSplitterStyleMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/DockSplitterStyleMode.html), [DockUserAgentThemeMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/DockUserAgentThemeMode.html) | [Themes](/1.1.0/themes) |
| Localize | [DockLocalizationProvider](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/localization/DockLocalizationProvider.html), [DockResourceBundleLocalizationProvider](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/localization/DockResourceBundleLocalizationProvider.html) | [Localization](/1.1.0/localization) |
| Inspect a failure | [DockGraphDebugView](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/debug/DockGraphDebugView.html), [DockDebugOverlay](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/debug/DockDebugOverlay.html) | [Troubleshooting](/1.1.0/troubleshooting) |

For a settings panel, start with the [configuration table](/1.1.0/configuration). For compatibility questions, read [release and migration notes](/1.1.0/release-status).
