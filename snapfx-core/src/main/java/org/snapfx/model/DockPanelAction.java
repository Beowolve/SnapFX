package org.snapfx.model;

import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * An application command shared by a panel's header and context menu.
 * Each surface creates its own controls and observes the same label and disabled state.
 * @param label observable, non-empty accessible name and caption
 * @param disabled observable state that prevents invocation when true
 * @param placement surfaces on which the command appears
 * @param handler command receiving the owning panel on the JavaFX thread
 */
public record DockPanelAction(ObservableStringValue label, ObservableBooleanValue disabled,
                              Placement placement, Consumer<DockNode> handler) {
    /** Where a panel command is displayed. */
    public enum Placement {
        /** Show a button on panel and tab headers. */
        HEADER,
        /** Append a menu item after the built-in actions. */
        MENU,
        /** Show both a button and a menu item. */
        BOTH
    }

    /**
     * Creates a command with live presentation state.
     * @param label observable caption
     * @param disabled observable disabled state
     * @param placement requested surfaces
     * @param handler command callback
     * @throws NullPointerException if any argument is null
     */
    public DockPanelAction {
        Objects.requireNonNull(label);
        Objects.requireNonNull(disabled);
        Objects.requireNonNull(placement);
        Objects.requireNonNull(handler);
    }
}
