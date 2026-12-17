package org.snapfx.model;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Represents a tab container in the DockGraph.
 * Can contain multiple DockNodes as tabs.
 */
public class DockTabPane implements DockContainer {
    private final String id;
    private final ObservableList<DockElement> children;
    private final IntegerProperty selectedIndex;
    private DockContainer parent;
    private DockElement flattenedChild; // Temporary: child after flattening

    /**
     * Creates an empty tab container.
     */
    public DockTabPane() {
        this.id = UUID.randomUUID().toString();
        this.children = FXCollections.observableArrayList();
        this.selectedIndex = new SimpleIntegerProperty(0);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public DockContainer getParent() {
        return parent;
    }

    @Override
    public void setParent(DockContainer parent) {
        this.parent = parent;
    }

    @Override
    public ObservableList<DockElement> getChildren() {
        return children;
    }

    @Override
    public void addChild(DockElement element) {
        addChild(element, children.size());
    }

    /**
     * Adds a child at a specific tab index.
     *
     * @param element child element to insert
     * @param index target insertion index (clamped)
     */
    public void addChild(DockElement element, int index) {
        int insertIndex = Math.clamp(index, 0, children.size());

        // Smart flattening: if the element is also a TabPane, merge its children into this TabPane
        if (element instanceof DockTabPane otherTabPane) {
            // Add all children of the other TabPane directly to this TabPane
            List<DockElement> childElements = new ArrayList<>(otherTabPane.getChildren());
            for (DockElement child : childElements) {
                otherTabPane.removeChild(child);
                children.add(insertIndex, child);
                child.setParent(this);
                insertIndex++;
            }
            return;
        }

        if (children.isEmpty()) {
            children.add(element);
        } else {
            // Keep current selection stable when inserting before it
            if (insertIndex <= selectedIndex.get()) {
                selectedIndex.set(selectedIndex.get() + 1);
            }
            children.add(insertIndex, element);
        }
        element.setParent(this);

        // Auto-select the first tab
        if (children.size() == 1) {
            selectedIndex.set(0);
        }
    }

    @Override
    public void removeChild(DockElement element) {
        children.remove(element);
        element.setParent(null);

        // Adjust selected index
        if (selectedIndex.get() >= children.size()) {
            selectedIndex.set(Math.max(0, children.size() - 1));
        }

        // If only one tab remains, flatten FIRST before cleanup unless that tab must stay tabbed
        if (children.size() == 1) {
            DockElement onlyChild = children.getFirst();

            if (onlyChild instanceof DockNode node && node.isAlwaysTabbed()) {
                return;
            }

            if (parent != null) {
                int indexInParent = parent.getChildren().indexOf(this);

                // Remove the remaining child from this container before re-inserting
                children.clear();

                if (indexInParent >= 0 && indexInParent < parent.getChildren().size()) {
                    parent.getChildren().set(indexInParent, onlyChild);
                } else {
                    parent.addChild(onlyChild);
                }

                onlyChild.setParent(parent);
                this.setParent(null);
            } else {
                // TabPane is root - the child becomes the new root
                flattenedChild = onlyChild; // Store for DockGraph
                children.clear();
                onlyChild.setParent(null);
            }
        }
        // Auto-cleanup: only after attempting to flatten
        // This prevents empty containers from being left in the tree
        else if (children.isEmpty()) {
            cleanupIfEmpty();
        }
    }

    /**
     * Returns the flattened child (only after flattening a root container).
     *
     * @return flattened child, or {@code null} if not available
     */
    public DockElement getFlattenedChild() {
        DockElement child = flattenedChild;
        flattenedChild = null; // Return only once
        return child;
    }

    /**
     * Returns the selection index. Check for an empty container before indexing its children.
     *
     * @return zero-based index, initially zero
     */
    public int getSelectedIndex() {
        return selectedIndex.get();
    }

    /**
     * Returns the selected-index property.
     *
     * @return selected-index property
     */
    public IntegerProperty selectedIndexProperty() {
        return selectedIndex;
    }

    /**
     * Selects a child if the index is in range. Invalid indices leave the selection unchanged.
     *
     * @param index zero-based child index
     */
    public void setSelectedIndex(int index) {
        if (index >= 0 && index < children.size()) {
            selectedIndex.set(index);
        }
    }

    @Override
    public String toString() {
        return "DockTabPane{id='" + id + "', children=" + children.size() + "}";
    }
}
