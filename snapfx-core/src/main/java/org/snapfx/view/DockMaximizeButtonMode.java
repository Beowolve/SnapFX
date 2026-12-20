package org.snapfx.view;

/**
 * Places the docked maximize and restore button independently of permission to
 * maximize. Hidden title bars stay hidden. The floating stage has separate controls.
 */
public enum DockMaximizeButtonMode {
    /** Use the tab header for grouped panels and the title bar for standalone panels. */
    AUTO(DockButtonPlacement.AUTO),
    /** Show the button only in tab headers. */
    TAB_ONLY(DockButtonPlacement.TAB_ONLY),
    /** Show the button only in visible panel title bars. */
    TITLE_ONLY(DockButtonPlacement.TITLE_ONLY),
    /** Show the button in both locations when present. */
    BOTH(DockButtonPlacement.BOTH),
    /** Hide the button while retaining menu, double-click and shortcut actions. */
    NEVER(DockButtonPlacement.NEVER);

    final DockButtonPlacement placement;

    DockMaximizeButtonMode(DockButtonPlacement placement) {
        this.placement = placement;
    }
}
