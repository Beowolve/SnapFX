package org.snapfx.model;

import javafx.scene.layout.Pane;

import org.junit.jupiter.api.Test;
import org.snapfx.view.DockTitleBarMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DockNodeTest {

    @Test
    void shouldBeFloatableByDefault() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        assertTrue(node.isFloatable());
        assertTrue(node.floatableProperty().get());
    }

    @Test
    void shouldAllowFloatingToBeDisabled() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        node.setFloatable(false);

        assertFalse(node.isFloatable());
        assertFalse(node.floatableProperty().get());
    }

    @Test
    void shouldNotBeAlwaysTabbedByDefault() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        assertFalse(node.isAlwaysTabbed());
        assertFalse(node.alwaysTabbedProperty().get());
    }

    @Test
    void shouldAllowAlwaysTabbedToBeEnabled() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        node.setAlwaysTabbed(true);

        assertTrue(node.isAlwaysTabbed());
        assertTrue(node.alwaysTabbedProperty().get());
    }

    @Test
    void shouldInheritGlobalTitleBarModeByDefault() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        assertNull(node.getTitleBarMode());
        assertNull(node.titleBarModeProperty().get());
    }

    @Test
    void shouldAllowTitleBarModeOverrideAndClearing() {
        DockNode node = new DockNode("node", new Pane(), "Node");

        node.setTitleBarMode(DockTitleBarMode.NEVER);
        assertEquals(DockTitleBarMode.NEVER, node.getTitleBarMode());
        assertEquals(DockTitleBarMode.NEVER, node.titleBarModeProperty().get());

        node.setTitleBarMode(null);
        assertNull(node.getTitleBarMode());
    }
}
