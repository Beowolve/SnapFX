package org.snapfx.view;

/**
 * Places float buttons on docked panel and tab headers. Use
 * {@link org.snapfx.model.DockNode#setFloatable(boolean)} to control detaching.
 */
public enum DockFloatButtonMode {
    /** Use the tab header for grouped panels and the title bar for standalone panels. */
    AUTO(DockButtonPlacement.AUTO),
    /** Show the button only in tab headers. */
    TAB_ONLY(DockButtonPlacement.TAB_ONLY),
    /** Show the button only in visible panel title bars. */
    TITLE_ONLY(DockButtonPlacement.TITLE_ONLY),
    /** Show the button in both locations when present. */
    BOTH(DockButtonPlacement.BOTH),
    /** Hide the button without changing the context menu or drag behavior. */
    NEVER(DockButtonPlacement.NEVER);

    final DockButtonPlacement placement;

    DockFloatButtonMode(DockButtonPlacement placement) {
        this.placement = placement;
    }
}
