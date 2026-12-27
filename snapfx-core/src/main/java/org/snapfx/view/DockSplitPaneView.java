package org.snapfx.view;

import javafx.beans.Observable;
import javafx.beans.property.DoubleProperty;
import javafx.scene.control.SplitPane;
import javafx.util.Subscription;
import org.snapfx.model.DockSplitPane;
import org.snapfx.theme.DockThemeStyleClasses;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Keeps the current JavaFX dividers synchronized with their model properties. */
final class DockSplitPaneView extends SplitPane {
    private final List<DoubleProperty> positions;
    private final List<Subscription> bindings = new ArrayList<>();
    private final Subscription structure;
    private final Map<DoubleProperty, DoubleProperty> repeatedRequests = new HashMap<>();
    private DoubleProperty writingBack;
    private boolean layingOut;

    DockSplitPaneView(DockSplitPane model) {
        setOrientation(model.getOrientation());
        getStyleClass().add(DockThemeStyleClasses.DOCK_SPLIT_PANE);
        positions = model.getDividerPositions();
        structure = getDividers().subscribe(this::bindDividers).and(
            positions instanceof Observable observable ? observable.subscribe(this::bindDividers) : Subscription.EMPTY);
    }

    private void bindDividers() {
        unbindDividers();
        // JavaFX replaces the dividers before the model finishes updating its positions.
        if (getDividers().size() != positions.size()) {
            return;
        }
        for (int i = 0; i < positions.size(); i++) {
            DoubleProperty position = positions.get(i);
            DoubleProperty divider = getDividers().get(i).positionProperty();
            divider.set(position.get());
            bindings.add(position.subscribe(() -> updateDivider(position, divider)));
            bindings.add(divider.subscribe(() -> updateModel(position, divider)));
        }
    }

    private void updateDivider(DoubleProperty position, DoubleProperty divider) {
        double requested = position.get();
        if (writingBack == position) {
            return;
        }
        if (divider.get() == requested) {
            repeatedRequests.put(divider, position);
            requestLayout();
        } else {
            repeatedRequests.remove(divider);
            divider.set(requested);
        }
    }

    private void updateModel(DoubleProperty position, DoubleProperty divider) {
        double actual = divider.get();
        if (layingOut && repeatedRequests.containsKey(divider)) {
            return;
        }
        repeatedRequests.remove(divider);
        if (actual != position.get()) {
            writingBack = position;
            try {
                position.set(actual);
            } finally {
                writingBack = null;
            }
        }
    }

    /**
     * JavaFX treats an unchanged divider value as an automatic resize. Reapply an
     * explicit request once if that resize moved the divider, then let the skin
     * enforce size constraints and report the resulting position to the model.
     */
    @Override
    protected void layoutChildren() {
        if (repeatedRequests.isEmpty()) {
            super.layoutChildren();
            return;
        }
        boolean moved = false;
        layingOut = true;
        try {
            super.layoutChildren();
            for (var entry : repeatedRequests.entrySet()) {
                double requested = entry.getValue().get();
                if (entry.getKey().get() != requested) {
                    entry.getKey().set(requested);
                    moved = true;
                }
            }
        } finally {
            layingOut = false;
            repeatedRequests.clear();
        }
        if (moved) {
            super.layoutChildren();
        }
    }

    private void unbindDividers() {
        bindings.forEach(Subscription::unsubscribe);
        bindings.clear();
        repeatedRequests.clear();
    }

    void dispose() {
        structure.unsubscribe();
        unbindDividers();
    }
}
