# CSS reference

Start with the [theme API](/1.1.0/themes). For a local customization give your workspace root a class such as `editor-workspace` and scope overrides below it. An unscoped rule for `.tab` would also affect tabs inside a plugin.

```css
.editor-workspace .dock-node-header {
    -fx-padding: 4 8 4 8;
}
.editor-workspace .dock-node-title-label {
    -fx-font-weight: bold;
}
```

| Selector | Role |
| --- | --- |
| `.dock-node-view` | Wrapper for an individual tool |
| `.dock-node-header` | Panel header outside tab groups |
| `.dock-panel-actions > .button` | Compact application commands in panel and tab headers |
| `.dock-node-maximize-button`, `.dock-tab-maximize-button` | Docked controls using the same maximize and restore glyphs as floating windows |
| `.dock-node-title-label` | Title text |
| `.dock-node-content` | Content host |
| `.dock-tab-pane` | Docking tab group |
| `.dock-split-pane` | Docking split container |

Attach your stylesheet to the appropriate scene or parent. Floating windows have separate scenes. Inspect them independently. Prefer JavaFX looked-up colors such as `-fx-accent` over fixed light-only values. The compact splitter stylesheet derives its gradient and hover from `-snapfx-splitter-base` and `-snapfx-splitter-accent`.

## Check the result

Check focused and unfocused tabs, hover, keyboard focus and both orientations. Inspect the active style classes in a scene inspector before relying on skin internals. Skin-specific selectors can change between versions. Keep overrides small and compare against [the shipped CSS](https://github.com/Beowolve/SnapFX/tree/v1.1.0/snapfx-core/src/main/resources) on upgrades.
