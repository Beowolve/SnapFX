package org.snapfx.view;

/** Shared surface selection. Permissions and layout lock are evaluated separately. */
enum DockButtonPlacement {
    AUTO, TAB_ONLY, TITLE_ONLY, BOTH, NEVER;

    boolean shows(boolean tabHeader, boolean tabbed) {
        return switch (this) {
            case AUTO -> tabHeader == tabbed;
            case TAB_ONLY -> tabHeader;
            case TITLE_ONLY -> !tabHeader;
            case BOTH -> true;
            case NEVER -> false;
        };
    }
}
