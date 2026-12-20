package org.snapfx.view;

/**
 * Places close buttons on docked panel and tab headers. Use
 * {@link org.snapfx.model.DockNode#setCloseable(boolean)} to control interactive closing.
 */
public enum DockCloseButtonMode {
    /** Show close controls only on tab headers. */
    TAB_ONLY(DockButtonPlacement.TAB_ONLY),
    /** Show close controls only on dock-node title bars. */
    TITLE_ONLY(DockButtonPlacement.TITLE_ONLY),
    /** Show close controls on both tab headers and title bars. */
    BOTH(DockButtonPlacement.BOTH),
    /** Use the tab header for grouped panels and the title bar for standalone panels. */
    AUTO(DockButtonPlacement.AUTO),
    /** Hide the button without changing the close policy or shortcuts. */
    NEVER(DockButtonPlacement.NEVER);

    final DockButtonPlacement placement;

    DockCloseButtonMode(DockButtonPlacement placement) {
        this.placement = placement;
    }

    /**
     * Returns whether tab close controls should be visible.
     *
     * @return {@code true} when tab close controls are enabled
     */
    public boolean showTabClose() {
        return placement.shows(true, true);
    }

    /**
     * Returns whether title-bar close controls should be visible on a standalone panel.
     * For grouped panels, {@link #AUTO} uses the tab header instead.
     *
     * @return {@code true} when title-bar close controls are enabled
     */
    public boolean showTitleClose() {
        return placement.shows(false, false);
    }
}
