package org.snapfx.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.Region;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Represents a split container in the DockGraph.
 * Can be oriented horizontally or vertically.
 */
public class DockSplitPane implements DockContainer {
    private final String id;
    private final Orientation orientation;
    private final ObservableList<DockElement> children;
    private final ObservableList<DoubleProperty> dividerPositions;
    private DockContainer parent;
    private DockElement flattenedChild; // Temporary: child after flattening

    /**
     * Creates a split container with the given orientation.
     *
     * @param orientation split orientation
     */
    public DockSplitPane(Orientation orientation) {
        this.id = UUID.randomUUID().toString();
        this.orientation = orientation;
        this.children = FXCollections.observableArrayList();
        this.dividerPositions = FXCollections.observableArrayList();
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

    /**
     * Adds a child element to this split pane.
     * If the child is another split pane with the same orientation, it flattens the layout by merging the child's children directly into this split pane.
     * This method also updates the divider positions to maintain a consistent layout as children are added.
     * @param element The child element to add to this split pane.
     */
    @Override
    public void addChild(DockElement element) {
        // Smart splitting: flatten if the child has the same orientation
        if (element instanceof DockSplitPane splitPane && splitPane.getOrientation() == this.orientation) {
            // Add all children of the child split pane directly
            List<DockElement> childElements = new ArrayList<>(splitPane.getChildren());
            for (DockElement child : childElements) {
                splitPane.removeChild(child);
                children.add(child);
                child.setParent(this);
            }
            updateDividerPositions();
            return;
        }

        children.add(element);
        element.setParent(this);

        // Update divider positions
        updateDividerPositions();
    }

    /**
     * Removes a child element and attempts to flatten the layout if possible.
     * If only one child remains after removal, it promotes that child to take this container's place in the hierarchy.
     * This method ensures that the layout remains clean and avoids unnecessary nesting of containers.
     * @param element The child element to remove from this container.
     */
    @Override
    public void removeChild(DockElement element) {
        int removedIndex = children.indexOf(element);
        if (removedIndex < 0) {
            return;
        }
        int dividerCountBeforeRemoval = dividerPositions.size();

        children.remove(removedIndex);
        element.setParent(null);
        updateDividerPositionsAfterRemoval(removedIndex, dividerCountBeforeRemoval);

        // If only one child remains, flatten FIRST before cleanup
        if (children.size() == 1) {
            DockElement onlyChild = children.getFirst();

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
                // SplitPane is root - the child becomes the new root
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
     * Returns the orientation of this split pane.
     *
     * @return split orientation
     */
    public Orientation getOrientation() {
        return orientation;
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
     * Returns the live divider positions in child order. Each property holds a relative
     * position between 0.0 and 1.0 and reflects changes made in the corresponding view.
     * Adding or removing children can change the index of a property.
     *
     * @return mutable divider-position properties
     */
    public List<DoubleProperty> getDividerPositions() {
        return dividerPositions;
    }

    /**
     * Moves a divider in this split, including when its view is already displayed.
     * Repeating the current position requests it again for the next layout pass.
     * JavaFX may adjust the position during layout to satisfy child size constraints.
     * An index outside the current divider range is ignored.
     *
     * @param index    The index of the divider to set (0-based).
     * @param position The new position for the divider (between 0.0 and 1.0).
     */
    public void setDividerPosition(int index, double position) {
        if (index < 0 || index >= dividerPositions.size()) {
            return;
        }
        DoubleProperty property = dividerPositions.get(index);
        if (property instanceof DockDividerPosition divider && divider.get() == position && !divider.isBound()) {
            divider.requestLayout();
        } else {
            property.set(position);
        }
    }

    private static final class DockDividerPosition extends SimpleDoubleProperty {
        private DockDividerPosition(double position) {
            super(position);
        }

        // A resize handler can request the same ratio before JavaFX redistributes the space.
        private void requestLayout() {
            fireValueChangedEvent();
        }
    }

    /**
     * Updates the divider positions list to match the number of children.
     * This method ensures that there is one less divider than the number of children.
     * It tries to preserve existing divider positions when adding or removing dividers.
     * When adding dividers, it distributes new dividers in the largest gaps to maintain a balanced layout.
     * When removing dividers, it simply removes from the end to preserve the positions of remaining dividers.
     * This method is called whenever children are added or removed to keep the divider positions in sync with the layout.
     */
    void updateDividerPositions() {
        int requiredDividers = Math.max(0, children.size() - 1);
        int currentDividers = dividerPositions.size();

        if (currentDividers == requiredDividers) {
            return; // No change needed
        }

        if (currentDividers > requiredDividers) {
            // Remove extra dividers from the end
            while (dividerPositions.size() > requiredDividers) {
                dividerPositions.removeLast();
            }
        } else {
            // Add missing dividers
            // Strategy: Distribute new dividers in the remaining space
            // If we have existing dividers, insert new ones proportionally
            if (currentDividers == 0 && requiredDividers > 0) {
                if (requiredDividers == 1) {
                    // For a two-pane split, derive an initial divider from preferred sizes.
                    dividerPositions.add(new DockDividerPosition(calculateInitialSingleDividerPosition()));
                } else {
                    // No existing dividers: distribute evenly
                    for (int i = 0; i < requiredDividers; i++) {
                        double position = (i + 1.0) / (requiredDividers + 1.0);
                        dividerPositions.add(new DockDividerPosition(position));
                    }
                }
            } else {
                // We have existing dividers: add new ones without changing existing positions
                // Calculate the average gap and insert new dividers in the largest gaps
                while (dividerPositions.size() < requiredDividers) {
                    // Find the largest gap between dividers (or edges)
                    double largestGap = 0.0;
                    int insertIndex = 0;

                    // Check gap before first divider
                    if (!dividerPositions.isEmpty()) {
                        double gapBefore = dividerPositions.getFirst().get();
                        if (gapBefore > largestGap) {
                            largestGap = gapBefore;
                            insertIndex = 0;
                        }
                    }

                    // Check gaps between dividers
                    for (int i = 0; i < dividerPositions.size() - 1; i++) {
                        double gap = dividerPositions.get(i + 1).get() - dividerPositions.get(i).get();
                        if (gap > largestGap) {
                            largestGap = gap;
                            insertIndex = i + 1;
                        }
                    }

                    // Check gap after last divider
                    if (!dividerPositions.isEmpty()) {
                        double gapAfter = 1.0 - dividerPositions.getLast().get();
                        if (gapAfter > largestGap) {
                            largestGap = gapAfter;
                            insertIndex = dividerPositions.size();
                        }
                    }

                    // Insert new divider in the middle of the largest gap
                    double newPosition;
                    if (insertIndex == 0) {
                        if (dividerPositions.isEmpty()) {
                            newPosition = 0.5;
                        } else {
                            newPosition = dividerPositions.getFirst().get() / 2.0;
                        }
                    } else if (insertIndex == dividerPositions.size()) {
                        double lastPos = dividerPositions.getLast().get();
                        newPosition = lastPos + (1.0 - lastPos) / 2.0;
                    } else {
                        double prevPos = dividerPositions.get(insertIndex - 1).get();
                        double nextPos = dividerPositions.get(insertIndex).get();
                        newPosition = prevPos + (nextPos - prevPos) / 2.0;
                    }

                    dividerPositions.add(insertIndex, new DockDividerPosition(newPosition));
                }
            }
        }
    }

    private void updateDividerPositionsAfterRemoval(int removedChildIndex, int dividerCountBeforeRemoval) {
        int requiredDividers = Math.max(0, children.size() - 1);

        if (dividerCountBeforeRemoval == requiredDividers + 1 && !dividerPositions.isEmpty()) {
            // Preserve right-hand splitter positions when one child is removed.
            int dividerToRemove = removedChildIndex == 0 ? 0 : removedChildIndex - 1;
            dividerToRemove = Math.clamp(dividerToRemove, 0, dividerPositions.size() - 1);
            dividerPositions.remove(dividerToRemove);
            return;
        }

        updateDividerPositions();
    }

    private double calculateInitialSingleDividerPosition() {
        if (children.size() < 2) {
            return 0.5;
        }
        double firstSize = resolvePreferredSize(children.getFirst());
        double secondSize = resolvePreferredSize(children.get(1));

        if (firstSize <= 0 || secondSize <= 0) {
            return 0.5;
        }

        double ratio = firstSize / (firstSize + secondSize);
        return Math.clamp(ratio, 0.2, 0.8);
    }

    private double resolvePreferredSize(DockElement element) {
        if (!(element instanceof DockNode node)) {
            return -1;
        }
        return resolveNodePreferredSize(node.getContent());
    }

    private double resolveNodePreferredSize(Node node) {
        if (node == null) {
            return -1;
        }

        double pref = orientation == Orientation.HORIZONTAL
            ? node.prefWidth(-1)
            : node.prefHeight(-1);
        if (Double.isFinite(pref) && pref > 0) {
            return pref;
        }

        if (node instanceof Region region) {
            double regionPref = orientation == Orientation.HORIZONTAL
                ? region.getPrefWidth()
                : region.getPrefHeight();
            if (Double.isFinite(regionPref) && regionPref > 0) {
                return regionPref;
            }
        }

        return -1;
    }

    @Override
    public String toString() {
        return "DockSplitPane{id='" + id + "', orientation=" + orientation + ", children=" + children.size() + "}";
    }
}
