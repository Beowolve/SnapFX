package org.snapfx;

/** Selects which JavaFX split dividers receive the compact SnapFX appearance. */
public enum DockSplitterStyleMode {
    /** Leave divider styling to the application and its active JavaFX theme. */
    NATIVE,

    /** Style only docking dividers, leaving split panes in panel content unchanged (default). */
    DOCK_ONLY,

    /** Style every split divider in the managed scenes, including application controls. */
    SCENE_WIDE
}
