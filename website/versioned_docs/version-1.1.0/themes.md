# Themes and AtlantaFX

import Walkthrough from '@site/src/components/Walkthrough';

SnapFX has a workspace stylesheet and an integration mode for the JavaFX user-agent theme. The first styles docking controls. The second adapts them to the application theme. A global JavaFX user-agent change can affect every open stage.

## Built-in themes

Dark mode uses the Dark stylesheet. Switch back to Light with the same API.

<Walkthrough name="Themes" />

```java
String dark = SnapFX.getAvailableThemeStylesheets().get("Dark");
workspace.setThemeStylesheet(dark);
```

Use `SnapFX.getDefaultThemeName()` and `getAvailableThemeNames()` to populate a picker. The built-in catalog contains Light and Dark. Avoid building a path from a translated label.

**Light with Modena**

![Light editor with blue selection and compact divider](/img/dock.png)

**Dark**

![Dark panels with a visible blue divider](/img/dark.png)

## AtlantaFX integration

<Walkthrough name="AtlantaFX" />

For a project already using AtlantaFX, try Primer Dark. The demo supplies the optional AtlantaFX dependency. SnapFX Core does not install it for you.

```java
Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
workspace.setUserAgentThemeMode(DockUserAgentThemeMode.ATLANTAFX_COMPAT);
workspace.refreshUserAgentThemeIntegration();
```

![The same editor using AtlantaFX Primer Dark](/img/primer.png)

Import `atlantafx.base.theme.PrimerDark` from AtlantaFX. AUTO is the default integration mode. Use ATLANTAFX_COMPAT for an explicit choice and MODENA when returning to the standard JavaFX appearance. When changing the global stylesheet externally at runtime, refresh the workspace integration on the FX thread.

## Return to Modena

```java
Application.setUserAgentStylesheet(Application.STYLESHEET_MODENA);
workspace.setUserAgentThemeMode(DockUserAgentThemeMode.MODENA);
workspace.setThemeStylesheet(SnapFX.getDefaultThemeStylesheetResourcePath());
workspace.refreshUserAgentThemeIntegration();
```

In MainDemo open a floating window, switch **Theme Source** between Internal and AtlantaFX and check both scenes. Then [compare splitter modes](/1.1.0/splitters) and inspect [CSS hooks](/1.1.0/css). See [DockUserAgentThemeMode](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/DockUserAgentThemeMode.html).

**JavaDoc** · [setThemeStylesheet](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#setThemeStylesheet%28java.lang.String%29) · [refreshUserAgentThemeIntegration](https://snapfx.org/api-versions/1.1.0/org.snapfx/org/snapfx/SnapFX.html#refreshUserAgentThemeIntegration%28%29)
