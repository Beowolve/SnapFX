package org.snapfx.view.internal;

import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.layout.HBox;
import org.snapfx.model.DockElement;
import org.snapfx.model.DockGraph;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPanelAction;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Creates independent controls for each surface without retaining discarded headers from a panel. */
public final class DockPanelControls {
    private DockPanelControls() {
    }

    /**
     * Inserts application commands before the standard buttons.
     * @param header destination header
     * @param index insertion position
     * @param panel command owner
     */
    public static void header(HBox header, int index, DockNode panel) {
        HBox buttons = new HBox(4);
        buttons.getStyleClass().add("dock-panel-actions");
        header.getChildren().add(index, buttons);
        InvalidationListener refresh = ignored -> populate(buttons, panel);
        buttons.getProperties().put(DockPanelControls.class, refresh);
        panel.getPanelActions().addListener(new WeakInvalidationListener(refresh));
        populate(buttons, panel);
    }

    private static void populate(HBox buttons, DockNode panel) {
        buttons.getChildren().clear();
        for (DockPanelAction action : panel.getPanelActions()) {
            if (action.placement() == DockPanelAction.Placement.MENU) {
                continue;
            }
            Button button = new Button();
            button.textProperty().bind(action.label());
            button.accessibleTextProperty().bind(action.label());
            button.disableProperty().bind(action.disabled());
            button.setOnAction(event -> invoke(action, panel));
            buttons.getChildren().add(button);
        }
        buttons.setManaged(!buttons.getChildren().isEmpty());
        buttons.setVisible(buttons.isManaged());
    }

    /**
     * Appends an application section and keeps unrelated menu items intact.
     * @param menu destination context menu
     * @param panel command owner
     */
    public static void menu(ContextMenu menu, DockNode panel) {
        List<MenuItem> commands = new ArrayList<>();
        InvalidationListener refresh = ignored -> populate(menu, commands, panel);
        menu.getProperties().put(DockPanelControls.class, refresh);
        panel.getPanelActions().addListener(new WeakInvalidationListener(refresh));
        populate(menu, commands, panel);
    }

    private static void populate(ContextMenu menu, List<MenuItem> items, DockNode panel) {
        menu.getItems().removeAll(items);
        items.clear();
        for (DockPanelAction action : panel.getPanelActions()) {
            if (action.placement() == DockPanelAction.Placement.HEADER) {
                continue;
            }
            if (items.isEmpty()) {
                items.add(new SeparatorMenuItem());
            }
            MenuItem item = new MenuItem();
            item.textProperty().bind(action.label());
            item.disableProperty().bind(action.disabled());
            item.setOnAction(event -> invoke(action, panel));
            items.add(item);
        }
        menu.getItems().addAll(items);
    }

    private static void invoke(DockPanelAction action, DockNode panel) {
        if (!action.disabled().get() && panel.getPanelActions().contains(action)) {
            action.handler().accept(panel);
        }
    }

    /**
     * Remembers focus across both transitions without retaining a discarded scene.
     * @param graph host graph
     * @param scene current host scene, possibly absent
     * @param rebuild schedules a new view on the JavaFX thread
     */
    public static void observeZoom(DockGraph graph, Supplier<Scene> scene, Runnable rebuild) {
        graph.maximizedElementProperty().addListener(new ChangeListener<>() {
            private WeakReference<Node> previous = new WeakReference<>(null);

            @Override
            public void changed(ObservableValue<? extends DockElement> source,
                                DockElement before, DockElement after) {
                Scene owner = scene.get();
                if (owner == null) {
                    rebuild.run();
                    return;
                }
                Node focus = owner.getFocusOwner();
                if (after != null) {
                    previous = new WeakReference<>(focus);
                }
                Node target = after == null ? previous.get() : focus;
                rebuild.run();
                Platform.runLater(() -> {
                    if (target != null && target.getScene() == owner && graph.maximizedElementProperty().get() == after) {
                        target.requestFocus();
                    }
                });
            }
        });
    }
}
