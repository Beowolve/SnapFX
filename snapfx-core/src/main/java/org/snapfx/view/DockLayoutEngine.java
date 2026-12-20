package org.snapfx.view;

import org.snapfx.close.DockCloseSource;
import org.snapfx.dnd.DockDragService;
import org.snapfx.model.*;
import org.snapfx.theme.DockThemeStyleClasses;
import org.snapfx.view.internal.DockPanelControls;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.SimpleObjectProperty;
import javafx.stage.WindowEvent;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Layout engine that converts the logical DockGraph into a visual scene graph.
 * Keeps model and view in sync.
 */
public class DockLayoutEngine {
    private static final BiFunction<String, Object[], String> DEFAULT_TEXT_RESOLVER = (key, args) -> switch (key) {
        case "dock.layout.title.layout" -> "Layout";
        case "dock.layout.menu.float" -> "Float";
        case "dock.layout.menu.moveToLeftSidebar" -> "Move to Left Sidebar";
        case "dock.layout.menu.moveToRightSidebar" -> "Move to Right Sidebar";
        case "dock.layout.menu.close" -> "Close";
        case "dock.layout.menu.maximize" -> "Maximize";
        case "dock.layout.menu.restore" -> "Restore";
        case "dock.layout.menu.closeOthers" -> "Close Others";
        case "dock.layout.menu.closeAll" -> "Close All";
        case "dock.layout.menu.resetSplitterRatios" -> "Reset Splitter Ratios";
        case "dock.layout.tooltip.floatWindow" -> "Float window";
        case "dock.node.tooltip.floatWindow" -> "Float window";
        case "dock.node.tooltip.closePanel" -> "Close panel";
        default -> key;
    };

    private final DockGraph dockGraph;
    private final DockDragService dragService;
    private final Map<String, Node> viewCache;
    private final StackPane emptyLayoutView;
    private static final String CLEANUP_TASKS_KEY = "snapfx.cleanupTasks";
    private static final String TAB_CLEANUP_KEY = "snapfx.tabCleanup";
    /** User-data key used on JavaFX tabs to map back to their {@link DockNode}. */
    public static final String TAB_DOCK_NODE_KEY = "snapfx.tabDockNode";
    private static final double DROP_ZONE_RATIO = 0.30;
    private static final double DROP_ZONE_MIN_PX = 40.0;
    private static final double DROP_ZONE_MAX_RATIO = 0.45;
    private static final double LEAF_DROP_ZONE_RATIO = 0.18;
    private static final double LEAF_DROP_ZONE_MIN_PX = 18.0;
    private static final double LEAF_DROP_ZONE_MAX_RATIO = 0.30;
    private static final double LEAF_DROP_ZONE_INSET_PX = 12.0;

    private final SimpleObjectProperty<DockCloseButtonMode> closeMode =
        new SimpleObjectProperty<>(DockCloseButtonMode.BOTH);
    private final SimpleObjectProperty<DockFloatButtonMode> floatMode =
        new SimpleObjectProperty<>(DockFloatButtonMode.BOTH);
    private final SimpleObjectProperty<DockMaximizeButtonMode> maximizeMode =
        new SimpleObjectProperty<>(DockMaximizeButtonMode.AUTO);
    private final Map<DockTabPane, BooleanBinding> groupZoomPermissions = new HashMap<>();
    private DockTitleBarMode titleBarMode = DockTitleBarMode.AUTO;
    private BiConsumer<DockNode, DockCloseSource> onNodeCloseRequest;
    private Consumer<DockNode> onNodeFloatRequest;
    private BiConsumer<DockNode, Side> onNodePinToSideBarRequest;
    private Predicate<DockNode> canFloatNodePredicate = dockNode -> true;
    private BiFunction<String, Object[], String> textResolver = DEFAULT_TEXT_RESOLVER;

    /**
     * Creates a layout engine for one dock graph.
     *
     * @param dockGraph source dock graph
     * @param dragService drag service used for node interactions
     */
    public DockLayoutEngine(DockGraph dockGraph, DockDragService dragService) {
        this.dockGraph = dockGraph;
        this.dragService = dragService;
        this.viewCache = new HashMap<>();
        this.emptyLayoutView = new StackPane();
        this.emptyLayoutView.getStyleClass().add(DockThemeStyleClasses.DOCK_EMPTY_LAYOUT);
    }

    /**
     * Builds the visual representation of the DockGraph.
     *
     * @return root JavaFX node representing the current dock layout
     */
    public Node buildSceneGraph() {
        // Always clear caches to ensure fresh views
        // This is critical after D&D operations to ensure views are properly attached
        clearCache();

        DockElement optimizedRoot = unwrapSingleContainerRoot(visibleRoot());

        if (optimizedRoot == null) {
            return emptyLayoutView; // Empty layout
        }

        return createView(optimizedRoot);
    }

    private DockElement visibleRoot() {
        DockElement expanded = dockGraph.maximizedElementProperty().get();
        return expanded == null ? dockGraph.getRoot() : expanded;
    }

    private DockElement unwrapSingleContainerRoot(DockElement root) {
        DockElement current = root;
        while (current instanceof DockContainer container) {
            if (container.getChildren().isEmpty()) {
                return null;
            }
            if (container.getChildren().size() != 1) {
                return current;
            }
            DockElement child = container.getChildren().getFirst();
            if (child == current) {
                return current;
            }
            if (container instanceof DockTabPane && child instanceof DockNode node && node.isAlwaysTabbed()) {
                return current;
            }
            current = child;
        }
        return current;
    }

    /**
     * Recursively creates the view for a DockElement.
     */
    private Node createView(DockElement element) {
        if (element == null) {
            return new StackPane();
        }

        // Check cache
        Node cached = viewCache.get(element.getId());
        if (cached != null) {
            return cached;
        }

        Node view = switch (element) {
            case DockNode dockNode -> createDockNodeView(dockNode);
            case DockSplitPane splitPane -> createSplitPaneView(splitPane);
            case DockTabPane tabPane -> createTabPaneView(tabPane);
            default -> new StackPane();
        };

        viewCache.put(element.getId(), view);
        return view;
    }

    private Node createDockNodeView(DockNode dockNode) {
        DockNodeView nodeView = new DockNodeView(dockNode, dockGraph, dragService, textResolver);

        // Set close button action
        nodeView.setOnCloseRequest(() -> handleCloseRequest(dockNode, DockCloseSource.TITLE_BAR));
        nodeView.setOnFloatRequest(() -> handleFloatRequest(dockNode));
        nodeView.setHeaderContextMenu(createHeaderContextMenu(dockNode));
        installPanelHeader(nodeView.getHeader(), 3, dockNode);
        installMaximizeButton(nodeView.getHeader(), dockNode, false);
        ChangeListener<DockTitleBarMode> titleBarModeListener =
            (obs, oldMode, newMode) -> applyTitleBarVisibility(nodeView, dockNode);
        dockNode.titleBarModeProperty().addListener(titleBarModeListener);
        registerCleanupTask(nodeView, () -> dockNode.titleBarModeProperty().removeListener(titleBarModeListener));
        applyTitleBarVisibility(nodeView, dockNode);
        nodeView.bindCloseButtonVisible(closeVisible(dockNode, false));
        nodeView.bindFloatButtonVisible(floatVisible(dockNode, false));

        return nodeView;
    }

    private Node createSplitPaneView(DockSplitPane model) {
        SplitPane splitPane = new SplitPane();
        splitPane.setOrientation(model.getOrientation());
        splitPane.getStyleClass().add(DockThemeStyleClasses.DOCK_SPLIT_PANE);

        // Add children
        for (DockElement child : model.getChildren()) {
            Node childView = createView(child);
            splitPane.getItems().add(childView);
        }

        // Bind divider positions
        bindDividerPositions(splitPane, model);

        // Listener for changes to children
        ListChangeListener<DockElement> childrenListener = change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasRemoved()) {
                    change.getRemoved().forEach(this::clearCacheForElement);
                    rebuildSplitPane(splitPane, model);
                }
            }
        };
        model.getChildren().addListener(childrenListener);
        registerCleanupTask(splitPane, () -> model.getChildren().removeListener(childrenListener));
        splitPane.setContextMenu(createSplitPaneContextMenu(splitPane, model));
        registerCleanupTask(splitPane, () -> splitPane.setContextMenu(null));

        return splitPane;
    }

    private void rebuildSplitPane(SplitPane splitPane, DockSplitPane model) {
        // Store divider positions
        double[] positions = splitPane.getDividerPositions();

        splitPane.getItems().clear();
        for (DockElement child : model.getChildren()) {
            Node childView = createView(child);
            splitPane.getItems().add(childView);
        }

        // Restore divider positions
        if (positions.length > 0 && !splitPane.getDividers().isEmpty()) {
            splitPane.setDividerPositions(positions);
        }

        bindDividerPositions(splitPane, model);
    }

    private void bindDividerPositions(SplitPane splitPane, DockSplitPane model) {
        for (int i = 0; i < model.getDividerPositions().size() && i < splitPane.getDividers().size(); i++) {
            final int index = i;
            SplitPane.Divider divider = splitPane.getDividers().get(i);

            // Bidirectional binding (divider -> model)
            divider.positionProperty().addListener((obs, old, newVal) -> {
                if (index < model.getDividerPositions().size()) {
                    model.setDividerPosition(index, newVal.doubleValue());
                }
            });

            // Set initial position
            if (index < model.getDividerPositions().size()) {
                divider.setPosition(model.getDividerPositions().get(index).get());
            }
        }
    }

    private Node createTabPaneView(DockTabPane model) {
        TabPane tabPane = new TabPane();
        tabPane.getStyleClass().add(DockThemeStyleClasses.DOCK_TAB_PANE);

        // All tabs in a group share one permission check and one set of listeners.
        registerCleanupTask(tabPane, () -> groupZoomPermissions.remove(model));
        model.getChildren().forEach(child -> tabPane.getTabs().add(createTab(child, model)));

        // Bind selection
        tabPane.getSelectionModel().selectedIndexProperty().addListener((obs, old, newVal) -> {
            if (newVal != null) {
                model.setSelectedIndex(newVal.intValue());
            }
        });

        ChangeListener<Number> modelSelectionListener = (obs, old, newVal) -> {
            if (newVal != null && newVal.intValue() >= 0 && newVal.intValue() < tabPane.getTabs().size()) {
                tabPane.getSelectionModel().select(newVal.intValue());
            }
        };
        model.selectedIndexProperty().addListener(modelSelectionListener);

        // Set initial selection
        if (model.getSelectedIndex() >= 0 && model.getSelectedIndex() < tabPane.getTabs().size()) {
            tabPane.getSelectionModel().select(model.getSelectedIndex());
        }

        // Listener for changes
        ListChangeListener<DockElement> childrenListener = change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasRemoved()) {
                    change.getRemoved().forEach(this::clearCacheForElement);
                    rebuildTabPane(tabPane, model);
                }
            }
        };
        model.getChildren().addListener(childrenListener);

        // Auto-hide in locked mode
        tabPane.visibleProperty().bind(
            dockGraph.lockedProperty().not()
            .or(Bindings.size(tabPane.getTabs()).greaterThan(1))
        );

        registerCleanupTask(tabPane, () -> model.selectedIndexProperty().removeListener(modelSelectionListener));
        registerCleanupTask(tabPane, () -> model.getChildren().removeListener(childrenListener));
        registerCleanupTask(tabPane, () -> {
            if (tabPane.visibleProperty().isBound()) {
                tabPane.visibleProperty().unbind();
            }
            disposeTabs(tabPane);
        });

        return tabPane;
    }

    private void rebuildTabPane(TabPane tabPane, DockTabPane model) {
        groupZoomPermissions.remove(model);
        int selectedIndex = tabPane.getSelectionModel().getSelectedIndex();

        // Clear cache entries for all children to ensure fresh views
        for (DockElement child : model.getChildren()) {
            clearCacheForElement(child);
        }

        disposeTabs(tabPane);
        tabPane.getTabs().clear();
        for (DockElement child : model.getChildren()) {
            Tab tab = createTab(child, model);
            tabPane.getTabs().add(tab);
        }

        // Restore selection
        if (selectedIndex >= 0 && selectedIndex < tabPane.getTabs().size()) {
            tabPane.getSelectionModel().select(selectedIndex);
        }
    }

    /**
     * Recursively clears cache entries for an element and all its children.
     */
    private void clearCacheForElement(DockElement element) {
        if (element == null) {
            return;
        }

        runCleanupTasks(viewCache.remove(element.getId()));

        if (element instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                clearCacheForElement(child);
            }
        }
    }

    /**
     * Creates a Tab for the given DockElement. For DockNode, the tab header contains icon and title.
     * For containers, the tab label/icon is derived from the representative DockNode.
     * Handles drag &amp; drop and close events.
     * @param element The DockElement to represent as a Tab
     * @return The created Tab
     */
    private Tab createTab(DockElement element, DockTabPane ownerTabPane) {
        Tab tab = new Tab();
        Node contentView = createView(element);
        tab.setContent(contentView);

        if (element instanceof DockNode dockNode) {
            TabHeader tabHeader = createTabHeader(dockNode);
            tab.setGraphic(tabHeader.node());
            tab.getProperties().put(TAB_CLEANUP_KEY, tabHeader.cleanup());
            tab.getProperties().put(TAB_DOCK_NODE_KEY, dockNode);
            tab.textProperty().bind(dockNode.titleProperty());
            tab.getStyleClass().add(DockThemeStyleClasses.DOCK_TAB_GRAPHIC);
            setupTabDragHandlers(tab, dockNode);
            tab.closableProperty().bind(closeVisible(dockNode, true));
            tab.setContextMenu(createTabContextMenu(ownerTabPane, dockNode));
            tab.setOnCloseRequest(event -> {
                handleCloseRequest(dockNode, DockCloseSource.TAB);
                event.consume();
            });
        } else {
            TabHeader tabHeader = createContainerTabHeader(tab, element);
            tab.setGraphic(tabHeader.node());
            tab.getProperties().put(TAB_CLEANUP_KEY, tabHeader.cleanup());
            tab.getStyleClass().add(DockThemeStyleClasses.DOCK_TAB_GRAPHIC);
            tab.closableProperty().bind(Bindings.createBooleanBinding(
                () -> closeMode.get().showTabClose() && !dockGraph.isLocked(), closeMode, dockGraph.lockedProperty()));
            tab.setOnClosed(event -> {
                if (element.getParent() != null) {
                    element.removeFromParent();
                }
            });
        }
        return tab;
    }

    private TabHeader createContainerTabHeader(Tab tab, DockElement element) {
        HBox tabHeader = new HBox(5);
        tabHeader.setAlignment(Pos.CENTER_LEFT);

        StackPane iconPane = new StackPane();
        iconPane.setPrefSize(16, 16);
        iconPane.setMaxSize(16, 16);
        iconPane.setMinSize(16, 16);

        Label tabLabel = new Label();
        List<Runnable> subtreeCleanup = new ArrayList<>();

        Runnable refreshHeader = () -> updateContainerTabHeader(tab, element, tabLabel, iconPane);
        Runnable refreshListeners = () -> {
            clearContainerTabHeaderListeners(subtreeCleanup);
            registerContainerTabHeaderListeners(element, refreshHeader, subtreeCleanup);
            refreshHeader.run();
        };
        ChangeListener<Number> revisionListener = (obs, oldValue, newValue) -> refreshListeners.run();
        dockGraph.revisionProperty().addListener(revisionListener);
        refreshListeners.run();

        tabHeader.getChildren().addAll(iconPane, tabLabel);

        Runnable cleanup = () -> {
            dockGraph.revisionProperty().removeListener(revisionListener);
            clearContainerTabHeaderListeners(subtreeCleanup);
            iconPane.getChildren().clear();
            iconPane.setVisible(true);
            iconPane.setManaged(true);
            tabLabel.setText("");
        };
        return new TabHeader(tabHeader, cleanup);
    }

    private void updateContainerTabHeader(Tab tab, DockElement element, Label tabLabel, StackPane iconPane) {
        DockNode representativeNode = resolveRepresentativeNode(element);
        int nodeCount = countDockNodes(element);
        String title = buildRepresentativeTitle(representativeNode, nodeCount);
        tab.setText(title);
        tabLabel.setText(title);

        iconPane.getChildren().clear();
        if (representativeNode != null) {
            iconPane.getChildren().add(createDockNodeIcon(representativeNode.getIcon()));
        }
        boolean hasIcon = !iconPane.getChildren().isEmpty();
        iconPane.setVisible(hasIcon);
        iconPane.setManaged(hasIcon);
    }

    private void registerContainerTabHeaderListeners(DockElement element, Runnable onUpdate, List<Runnable> cleanup) {
        if (element == null || onUpdate == null || cleanup == null) {
            return;
        }
        if (element instanceof DockNode dockNode) {
            ChangeListener<String> titleListener = (obs, oldValue, newValue) -> onUpdate.run();
            ChangeListener<Image> iconListener = (obs, oldValue, newValue) -> onUpdate.run();
            dockNode.titleProperty().addListener(titleListener);
            dockNode.iconProperty().addListener(iconListener);
            cleanup.add(() -> dockNode.titleProperty().removeListener(titleListener));
            cleanup.add(() -> dockNode.iconProperty().removeListener(iconListener));
        }
        if (element instanceof DockTabPane tabPane) {
            ChangeListener<Number> selectedIndexListener = (obs, oldValue, newValue) -> onUpdate.run();
            tabPane.selectedIndexProperty().addListener(selectedIndexListener);
            cleanup.add(() -> tabPane.selectedIndexProperty().removeListener(selectedIndexListener));
        }
        if (element instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                registerContainerTabHeaderListeners(child, onUpdate, cleanup);
            }
        }
    }

    private void clearContainerTabHeaderListeners(List<Runnable> cleanup) {
        if (cleanup == null || cleanup.isEmpty()) {
            return;
        }
        for (Runnable cleanupTask : new ArrayList<>(cleanup)) {
            cleanupTask.run();
        }
        cleanup.clear();
    }

    private String buildRepresentativeTitle(DockNode representativeNode, int nodeCount) {
        String baseTitle = representativeNode == null ? text("dock.layout.title.layout") : representativeNode.getTitle();
        if (baseTitle == null || baseTitle.isBlank()) {
            baseTitle = text("dock.layout.title.layout");
        }
        if (nodeCount <= 1) {
            return baseTitle;
        }
        return baseTitle + " +" + (nodeCount - 1);
    }

    private DockNode resolveRepresentativeNode(DockElement element) {
        if (element == null) {
            return null;
        }
        if (element instanceof DockNode dockNode) {
            return dockNode;
        }
        if (element instanceof DockTabPane tabPane && !tabPane.getChildren().isEmpty()) {
            int selectedIndex = Math.clamp(tabPane.getSelectedIndex(), 0, tabPane.getChildren().size() - 1);
            return resolveRepresentativeNode(tabPane.getChildren().get(selectedIndex));
        }
        if (element instanceof DockContainer container && !container.getChildren().isEmpty()) {
            return resolveRepresentativeNode(container.getChildren().getFirst());
        }
        return null;
    }

    private int countDockNodes(DockElement element) {
        if (element == null) {
            return 0;
        }
        if (element instanceof DockNode) {
            return 1;
        }
        if (element instanceof DockContainer container) {
            int count = 0;
            for (DockElement child : container.getChildren()) {
                count += countDockNodes(child);
            }
            return count;
        }
        return 0;
    }

    private void installPanelHeader(HBox header, int index, DockNode panel) {
        DockPanelControls.header(header, index, panel);
        header.setOnMouseClicked(event -> toggleFromHeader(event, panel));
    }

    private void installMaximizeButton(HBox header, DockNode panel, boolean tabHeader) {
        DockTabPane tabs = panel.getParent() instanceof DockTabPane group ? group : null;
        if ((tabs == null ? panel : tabs) == dockGraph.getRoot()) {
            return;
        }

        Button button = new Button();
        button.getStyleClass().addAll(DockThemeStyleClasses.DOCK_NODE_CLOSE_BUTTON, tabHeader
            ? DockThemeStyleClasses.DOCK_TAB_MAXIMIZE_BUTTON : DockThemeStyleClasses.DOCK_NODE_MAXIMIZE_BUTTON);
        boolean restoring = dockGraph.maximizedElementProperty().get() != null;
        button.setGraphic(createControlIcon(restoring ? DockThemeStyleClasses.DOCK_CONTROL_ICON_RESTORE
            : DockThemeStyleClasses.DOCK_CONTROL_ICON_MAXIMIZE));
        button.setTooltip(new Tooltip(zoomLabel()));
        button.accessibleTextProperty().bind(button.getTooltip().textProperty());
        button.setOnAction(event -> dockGraph.toggleMaximize(panel));

        BooleanBinding allowed = tabs == null ? zoomPermission(panel, panel)
            : groupZoomPermissions.computeIfAbsent(tabs, group -> zoomPermission(panel, group));
        button.visibleProperty().bind(Bindings.createBooleanBinding(
            () -> allowed.get() && maximizeMode.get().placement.shows(tabHeader, tabs != null), allowed, maximizeMode));
        button.managedProperty().bind(button.visibleProperty());
        int index = tabHeader ? header.getChildren().size() : header.getChildren().size() - 1;
        header.getChildren().add(index, button);
    }

    private BooleanBinding zoomPermission(DockNode panel, DockElement target) {
        List<Observable> dependencies = new ArrayList<>();
        dependencies.add(dockGraph.lockedProperty());
        dependencies.add(dockGraph.maximizedElementProperty());
        collectZoomPermissions(target, dependencies);
        return Bindings.createBooleanBinding(() -> dockGraph.canToggleMaximize(panel),
            dependencies.toArray(Observable[]::new));
    }

    private void collectZoomPermissions(DockElement element, List<Observable> dependencies) {
        if (element instanceof DockNode node) {
            dependencies.add(node.maximizableProperty());
        } else if (element instanceof DockContainer container) {
            container.getChildren().forEach(child -> collectZoomPermissions(child, dependencies));
        }
    }

    private void toggleFromHeader(MouseEvent event, DockNode panel) {
        if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2
            && !isInteractiveControlTarget(event.getTarget()) && dockGraph.toggleMaximize(panel)) {
            event.consume();
        }
    }

    private void installPanelMenu(ContextMenu menu, DockNode panel) {
        MenuItem zoom = new MenuItem();
        zoom.setOnAction(event -> dockGraph.toggleMaximize(panel));
        menu.getItems().add(zoom);
        menu.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> updateZoomItem(zoom, panel));
        zoom.setText(zoomLabel());
        DockPanelControls.menu(menu, panel);
    }

    private String zoomLabel() {
        return text(dockGraph.maximizedElementProperty().get() == null
            ? "dock.layout.menu.maximize" : "dock.layout.menu.restore");
    }

    private void updateZoomItem(MenuItem item, DockNode panel) {
        item.setText(zoomLabel());
        item.setDisable(!dockGraph.canToggleMaximize(panel));
    }

    private ContextMenu createHeaderContextMenu(DockNode dockNode) {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem floatItem = new MenuItem(text("dock.layout.menu.float"));
        floatItem.setGraphic(createControlIcon(DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT));
        floatItem.setOnAction(e -> handleFloatRequest(dockNode));

        MenuItem moveLeftSideBarItem = new MenuItem(text("dock.layout.menu.moveToLeftSidebar"));
        moveLeftSideBarItem.setOnAction(e -> handlePinToSideBarRequest(dockNode, Side.LEFT));

        MenuItem moveRightSideBarItem = new MenuItem(text("dock.layout.menu.moveToRightSidebar"));
        moveRightSideBarItem.setOnAction(e -> handlePinToSideBarRequest(dockNode, Side.RIGHT));

        MenuItem closeItem = new MenuItem(text("dock.layout.menu.close"));
        closeItem.setGraphic(createControlIcon(DockThemeStyleClasses.DOCK_CONTROL_ICON_CLOSE));
        closeItem.setOnAction(e -> handleCloseRequest(dockNode, DockCloseSource.TITLE_BAR));

        contextMenu.setOnShowing(e -> updateHeaderContextMenuState(
            floatItem,
            moveLeftSideBarItem,
            moveRightSideBarItem,
            closeItem,
            dockNode
        ));
        contextMenu.getItems().addAll(floatItem, moveLeftSideBarItem, moveRightSideBarItem, closeItem);
        installPanelMenu(contextMenu, dockNode);
        return contextMenu;
    }

    private void updateHeaderContextMenuState(
        MenuItem floatItem,
        MenuItem moveLeftSideBarItem,
        MenuItem moveRightSideBarItem,
        MenuItem closeItem,
        DockNode dockNode
    ) {
        boolean locked = dockGraph.isLocked();
        boolean canFloat = !locked && canFloatNode(dockNode);
        boolean sideBarMoveAvailable = canPinNodeToSideBar(dockNode);
        boolean canPinToSideBar = !locked && sideBarMoveAvailable;
        floatItem.setVisible(canFloat);
        floatItem.setDisable(!canFloat);
        moveLeftSideBarItem.setVisible(sideBarMoveAvailable);
        moveRightSideBarItem.setVisible(sideBarMoveAvailable);
        moveLeftSideBarItem.setDisable(!canPinToSideBar);
        moveRightSideBarItem.setDisable(!canPinToSideBar);
        closeItem.setDisable(locked || dockNode == null || !dockNode.isCloseable());
    }

    private ContextMenu createTabContextMenu(DockTabPane ownerTabPane, DockNode dockNode) {
        ContextMenu contextMenu = new ContextMenu();

        MenuItem closeItem = new MenuItem(text("dock.layout.menu.close"));
        closeItem.setGraphic(createControlIcon(DockThemeStyleClasses.DOCK_CONTROL_ICON_CLOSE));
        closeItem.setOnAction(e -> handleCloseRequest(dockNode, DockCloseSource.TAB));

        MenuItem closeOthersItem = new MenuItem(text("dock.layout.menu.closeOthers"));
        closeOthersItem.setOnAction(e -> closeTabNodes(collectSiblingClosableNodes(ownerTabPane, dockNode)));

        MenuItem closeAllItem = new MenuItem(text("dock.layout.menu.closeAll"));
        closeAllItem.setOnAction(e -> closeTabNodes(collectClosableNodes(ownerTabPane)));

        MenuItem floatItem = new MenuItem(text("dock.layout.menu.float"));
        floatItem.setGraphic(createControlIcon(DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT));
        floatItem.setOnAction(e -> handleFloatRequest(dockNode));

        MenuItem moveLeftSideBarItem = new MenuItem(text("dock.layout.menu.moveToLeftSidebar"));
        moveLeftSideBarItem.setOnAction(e -> handlePinToSideBarRequest(dockNode, Side.LEFT));

        MenuItem moveRightSideBarItem = new MenuItem(text("dock.layout.menu.moveToRightSidebar"));
        moveRightSideBarItem.setOnAction(e -> handlePinToSideBarRequest(dockNode, Side.RIGHT));

        SeparatorMenuItem separator = new SeparatorMenuItem();
        contextMenu.setOnShowing(e -> updateTabContextMenuState(
            closeItem,
            closeOthersItem,
            closeAllItem,
            floatItem,
            moveLeftSideBarItem,
            moveRightSideBarItem,
            separator,
            ownerTabPane,
            dockNode
        ));
        contextMenu.getItems().addAll(
            closeItem,
            closeOthersItem,
            closeAllItem,
            separator,
            floatItem,
            moveLeftSideBarItem,
            moveRightSideBarItem
        );
        installPanelMenu(contextMenu, dockNode);
        return contextMenu;
    }

    private void updateTabContextMenuState(
        MenuItem closeItem,
        MenuItem closeOthersItem,
        MenuItem closeAllItem,
        MenuItem floatItem,
        MenuItem moveLeftSideBarItem,
        MenuItem moveRightSideBarItem,
        SeparatorMenuItem separator,
        DockTabPane ownerTabPane,
        DockNode dockNode
    ) {
        boolean locked = dockGraph.isLocked();
        boolean canFloat = !locked && canFloatNode(dockNode);
        boolean sideBarMoveAvailable = canPinNodeToSideBar(dockNode);
        boolean canPinToSideBar = !locked && sideBarMoveAvailable;
        closeItem.setDisable(locked || dockNode == null || !dockNode.isCloseable());
        closeOthersItem.setDisable(locked || collectSiblingClosableNodes(ownerTabPane, dockNode).isEmpty());
        closeAllItem.setDisable(locked || collectClosableNodes(ownerTabPane).isEmpty());
        floatItem.setVisible(canFloat);
        floatItem.setDisable(!canFloat);
        moveLeftSideBarItem.setVisible(sideBarMoveAvailable);
        moveRightSideBarItem.setVisible(sideBarMoveAvailable);
        moveLeftSideBarItem.setDisable(!canPinToSideBar);
        moveRightSideBarItem.setDisable(!canPinToSideBar);
        separator.setVisible(canFloat);
        separator.setDisable(!canFloat);
    }

    private void closeTabNodes(List<DockNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (DockNode node : nodes) {
            handleCloseRequest(node, DockCloseSource.TAB);
        }
    }

    private List<DockNode> collectClosableNodes(DockTabPane tabPane) {
        List<DockNode> nodes = new ArrayList<>();
        if (tabPane == null) {
            return nodes;
        }
        for (DockElement child : new ArrayList<>(tabPane.getChildren())) {
            if (child instanceof DockNode dockNode && dockNode.isCloseable()) {
                nodes.add(dockNode);
            }
        }
        return nodes;
    }

    private List<DockNode> collectSiblingClosableNodes(DockTabPane tabPane, DockNode activeNode) {
        List<DockNode> nodes = collectClosableNodes(tabPane);
        nodes.remove(activeNode);
        return nodes;
    }

    private ContextMenu createSplitPaneContextMenu(SplitPane splitPane, DockSplitPane model) {
        ContextMenu contextMenu = new ContextMenu();
        MenuItem resetItem = new MenuItem(text("dock.layout.menu.resetSplitterRatios"));
        resetItem.setOnAction(e -> resetSplitPaneRatios(splitPane, model));
        contextMenu.setOnShowing(e -> updateSplitPaneContextMenuState(resetItem, splitPane));
        contextMenu.getItems().add(resetItem);
        return contextMenu;
    }

    private void updateSplitPaneContextMenuState(MenuItem resetItem, SplitPane splitPane) {
        resetItem.setDisable(splitPane == null || splitPane.getDividers().isEmpty());
    }

    private void resetSplitPaneRatios(SplitPane splitPane, DockSplitPane model) {
        if (splitPane == null || model == null || splitPane.getDividers().isEmpty()) {
            return;
        }
        int dividerCount = splitPane.getDividers().size();
        double[] positions = new double[dividerCount];
        for (int i = 0; i < dividerCount; i++) {
            positions[i] = (i + 1.0) / (dividerCount + 1.0);
        }
        splitPane.setDividerPositions(positions);
        for (int i = 0; i < positions.length && i < model.getDividerPositions().size(); i++) {
            model.setDividerPosition(i, positions[i]);
        }
    }

    /**
     * Creates the tab header (icon + title) for a DockNode.
     * @param dockNode The DockNode
     * @return HBox containing icon and title
     */
    private TabHeader createTabHeader(DockNode dockNode) {
        HBox tabHeader = new HBox(5);
        tabHeader.setAlignment(Pos.CENTER_LEFT);
        StackPane iconPane = new StackPane();
        iconPane.setPrefSize(16, 16);
        iconPane.setMaxSize(16, 16);
        iconPane.setMinSize(16, 16);

        ChangeListener<Image> iconListener = (obs, oldIcon, newIcon) -> {
            iconPane.getChildren().clear();
            if (newIcon != null) {
                iconPane.getChildren().add(createDockNodeIcon(newIcon));
            }
        };
        dockNode.iconProperty().addListener(iconListener);

        if (dockNode.getIcon() != null) {
            iconPane.getChildren().add(createDockNodeIcon(dockNode.getIcon()));
        }
        iconPane.visibleProperty().bind(dockNode.iconProperty().isNotNull());
        iconPane.managedProperty().bind(iconPane.visibleProperty());

        Label tabLabel = new Label();
        tabLabel.textProperty().bind(dockNode.titleProperty());

        Button floatButton = new Button();
        floatButton.getStyleClass().addAll(DockThemeStyleClasses.DOCK_NODE_CLOSE_BUTTON, DockThemeStyleClasses.DOCK_TAB_FLOAT_BUTTON);
        floatButton.setGraphic(createControlIcon(DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT));
        floatButton.setTooltip(new Tooltip(text("dock.layout.tooltip.floatWindow")));
        floatButton.accessibleTextProperty().bind(floatButton.tooltipProperty().flatMap(Tooltip::textProperty));
        floatButton.visibleProperty().bind(floatVisible(dockNode, true));
        floatButton.managedProperty().bind(floatButton.visibleProperty());
        floatButton.setOnAction(e -> {
            handleFloatRequest(dockNode);
            e.consume();
        });

        tabHeader.getChildren().addAll(iconPane, tabLabel, floatButton);
        installPanelHeader(tabHeader, 2, dockNode);
        installMaximizeButton(tabHeader, dockNode, true);

        Runnable cleanup = () -> {
            dockNode.iconProperty().removeListener(iconListener);
            tabHeader.setOnMouseClicked(null);
            tabLabel.textProperty().unbind();
            iconPane.visibleProperty().unbind();
            iconPane.managedProperty().unbind();
            iconPane.getChildren().clear();
            floatButton.visibleProperty().unbind();
            floatButton.managedProperty().unbind();
            floatButton.setOnAction(null);
        };
        return new TabHeader(tabHeader, cleanup);
    }

    private Region createControlIcon(String styleClass) {
        Region icon = new Region();
        icon.getStyleClass().addAll(DockThemeStyleClasses.DOCK_CONTROL_ICON, styleClass);
        icon.setMouseTransparent(true);
        return icon;
    }

    private ImageView createDockNodeIcon(Image image) {
        ImageView icon = new ImageView(image);
        icon.setFitWidth(16);
        icon.setFitHeight(16);
        icon.setPreserveRatio(true);
        icon.setSmooth(true);
        icon.setCache(true);
        icon.setMouseTransparent(true);
        return icon;
    }

    /**
     * Sets up drag handlers for a tab header to enable D&amp;D for DockNode tabs.
     * @param tab The Tab
     * @param dockNode The DockNode
     */
    private void setupTabDragHandlers(Tab tab, DockNode dockNode) {
        Node header = tab.getGraphic();
        if (dragService != null && header != null) {
            header.setOnMousePressed(e -> {
                if (isInteractiveControlTarget(e.getTarget())) {
                    return;
                }
                dragService.startDrag(dockNode, e);
            });
            header.setOnMouseDragged(e -> {
                if (isInteractiveControlTarget(e.getTarget())) {
                    return;
                }
                if (dragService.isDragging()) {
                    dragService.updateDrag(e);
                }
            });
            header.setOnMouseReleased(e -> {
                if (dragService.isDragging()) {
                    dragService.endDrag(e);
                }
            });
        }
    }

    private boolean isInteractiveControlTarget(Object target) {
        if (!(target instanceof Node node)) {
            return false;
        }
        Node current = node;
        while (current != null) {
            if (current instanceof Button) {
                return true;
            }
            current = current.getParent();
        }
        return false;
    }

    private BooleanBinding closeVisible(DockNode panel, boolean tabHeader) {
        return Bindings.createBooleanBinding(
            () -> panel.isCloseable() && !dockGraph.isLocked()
                && closeMode.get().placement.shows(tabHeader, panel.getParent() instanceof DockTabPane),
            closeMode, panel.closeableProperty(), dockGraph.lockedProperty());
    }

    private BooleanBinding floatVisible(DockNode panel, boolean tabHeader) {
        return Bindings.createBooleanBinding(
            () -> panel.isFloatable() && !dockGraph.isLocked()
                && floatMode.get().placement.shows(tabHeader, panel.getParent() instanceof DockTabPane),
            floatMode, panel.floatableProperty(), dockGraph.lockedProperty());
    }

    private void applyTitleBarVisibility(DockNodeView nodeView, DockNode dockNode) {
        nodeView.setHeaderVisible(shouldShowTitleBar(dockNode));
    }

    private boolean shouldShowTitleBar(DockNode dockNode) {
        DockTitleBarMode override = dockNode.getTitleBarMode();
        DockTitleBarMode mode = override == null ? titleBarMode : override;
        return switch (mode) {
            case ALWAYS -> true;
            case NEVER -> false;
            case AUTO -> !(dockNode.getParent() instanceof DockTabPane);
        };
    }

    private void handleCloseRequest(DockNode dockNode, DockCloseSource source) {
        if (onNodeCloseRequest != null) {
            onNodeCloseRequest.accept(dockNode, source);
        } else {
            dockGraph.undock(dockNode);
        }
    }

    private void handleFloatRequest(DockNode dockNode) {
        if (onNodeFloatRequest != null && canFloatNode(dockNode)) {
            onNodeFloatRequest.accept(dockNode);
        }
    }

    private void handlePinToSideBarRequest(DockNode dockNode, Side side) {
        if (dockGraph.isLocked() || side == null || !canPinNodeToSideBar(dockNode)) {
            return;
        }
        onNodePinToSideBarRequest.accept(dockNode, side);
    }

    private boolean canFloatNode(DockNode dockNode) {
        if (dockNode == null || !dockNode.isFloatable()) {
            return false;
        }
        return canFloatNodePredicate != null && canFloatNodePredicate.test(dockNode);
    }

    private boolean canPinNodeToSideBar(DockNode dockNode) {
        return dockNode != null && dockNode.isMinimizable() && onNodePinToSideBarRequest != null;
    }

    /**
     * Finds the model element (DockElement) at the given scene coordinates.
     * Uses intelligent target selection: prefers smaller/more specific targets when mouse is near center,
     * and larger/parent targets when mouse is near edges.
     * @param sceneX X coordinate in scene
     * @param sceneY Y coordinate in scene
     * @return The best matching DockElement or null
     */
    public DockElement findElementAt(double sceneX, double sceneY) {
        List<TargetCandidate> candidates = collectTargetCandidates(sceneX, sceneY);
        if (candidates.isEmpty()) {
            return null;
        }
        candidates.sort(this::compareCandidates);
        return candidates.getFirst().element;
    }

    /**
     * Collects drop zones for all elements in the current graph.
     *
     * @return resolved drop zones in scene space
     */
    public List<DockDropZone> collectDropZones() {
        List<DockDropZone> zones = new ArrayList<>();
        DockElement root = visibleRoot();
        if (root == null) {
            addEmptyLayoutDropZone(zones);
            return zones;
        }
        collectDropZonesRecursive(root, 0, zones);
        return zones;
    }

    private void addEmptyLayoutDropZone(List<DockDropZone> zones) {
        if (emptyLayoutView.getScene() == null) {
            return;
        }
        Bounds bounds = emptyLayoutView.localToScene(emptyLayoutView.getBoundsInLocal());
        if (bounds == null || bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return;
        }
        zones.add(new DockDropZone(null, DockPosition.CENTER, DockDropZoneType.CENTER, bounds, 0, null, null));
    }

    /**
     * Selects the best drop zone for the given scene coordinates.
     *
     * @param zones candidate drop zones
     * @param sceneX pointer x-coordinate in scene space
     * @param sceneY pointer y-coordinate in scene space
     * @return best matching drop zone, or {@code null}
     */
    public DockDropZone findBestDropZone(List<DockDropZone> zones, double sceneX, double sceneY) {
        DockDropZone best = null;
        int bestPriority = Integer.MIN_VALUE;
        double bestArea = Double.MAX_VALUE;
        double bestDistance = Double.MAX_VALUE;

        for (DockDropZone zone : zones) {
            if (!zone.contains(sceneX, sceneY)) {
                continue;
            }
            int priority = getZonePriority(zone);
            double area = zone.area();
            double distance = calculateDistanceFromCenter(zone.getBounds(), sceneX, sceneY);

            if (priority > bestPriority
                || (priority == bestPriority && area < bestArea)
                || (priority == bestPriority && area == bestArea && distance < bestDistance)) {
                best = zone;
                bestPriority = priority;
                bestArea = area;
                bestDistance = distance;
            }
        }

        if (best != null && best.getType() == DockDropZoneType.TAB_HEADER) {
            Integer tabIndex = resolveTabInsertIndex(best, sceneX);
            if (tabIndex != null) {
                Double insertLineX = resolveTabInsertLineX(best, tabIndex);
                best = new DockDropZone(best.getTarget(), best.getPosition(), best.getType(),
                    best.getBounds(), best.getDepth(), tabIndex, insertLineX);
            }
        }

        return best;
    }

    /**
     * Collects all DockElements whose view contains the given scene coordinates.
     * @param sceneX X coordinate
     * @param sceneY Y coordinate
     * @return List of TargetCandidate
     */
    private List<TargetCandidate> collectTargetCandidates(double sceneX, double sceneY) {
        List<TargetCandidate> candidates = new ArrayList<>();
        for (var entry : viewCache.entrySet()) {
            Node n = entry.getValue();
            if (n != null && n.getScene() != null) {
                Bounds b = n.localToScene(n.getBoundsInLocal());
                if (b.contains(sceneX, sceneY)) {
                    DockElement element = findElementById(entry.getKey());
                    addTargetCandidateIfValid(candidates, element, n, b, sceneX, sceneY);
                }
            }
        }
        return candidates;
    }

    /**
     * Adds a TargetCandidate to the list if the element is valid.
     */
    private void addTargetCandidateIfValid(List<TargetCandidate> candidates, DockElement element, Node n, Bounds b, double sceneX, double sceneY) {
        if (element == null) return;
        double distanceFromCenter = calculateDistanceFromCenter(b, sceneX, sceneY);
        boolean isTabHeader = isOverTabHeader(n, sceneX, sceneY);
        candidates.add(new TargetCandidate(element, n, b, distanceFromCenter, isTabHeader));
    }

    private void collectDropZonesRecursive(DockElement element, int depth, List<DockDropZone> zones) {
        Node view = viewCache.get(element.getId());
        if (view != null && view.getScene() != null) {
            Bounds bounds = view.localToScene(view.getBoundsInLocal());
            addElementZones(element, view, bounds, depth, zones);
        }

        if (element instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                collectDropZonesRecursive(child, depth + 1, zones);
            }
        }
    }

    private void addElementZones(DockElement element, Node view, Bounds bounds, int depth, List<DockDropZone> zones) {
        if (bounds == null || bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            return;
        }

        boolean isLeaf = !(element instanceof DockContainer);
        Bounds zoneBounds = (isLeaf && element.getParent() != null)
            ? insetBounds(bounds, LEAF_DROP_ZONE_INSET_PX)
            : bounds;
        if (zoneBounds.getWidth() <= 0 || zoneBounds.getHeight() <= 0) {
            zoneBounds = bounds;
        }

        double zoneRatio = isLeaf ? LEAF_DROP_ZONE_RATIO : DROP_ZONE_RATIO;
        double zoneMin = isLeaf ? LEAF_DROP_ZONE_MIN_PX : DROP_ZONE_MIN_PX;
        double zoneMaxRatio = isLeaf ? LEAF_DROP_ZONE_MAX_RATIO : DROP_ZONE_MAX_RATIO;

        double edgeW = calculateDropZoneEdgeSize(zoneBounds.getWidth(), zoneRatio, zoneMin, zoneMaxRatio);
        double edgeH = calculateDropZoneEdgeSize(zoneBounds.getHeight(), zoneRatio, zoneMin, zoneMaxRatio);

        Bounds left = new BoundingBox(zoneBounds.getMinX(), zoneBounds.getMinY(), edgeW, zoneBounds.getHeight());
        Bounds right = new BoundingBox(zoneBounds.getMaxX() - edgeW, zoneBounds.getMinY(), edgeW, zoneBounds.getHeight());
        Bounds top = new BoundingBox(zoneBounds.getMinX(), zoneBounds.getMinY(), zoneBounds.getWidth(), edgeH);
        Bounds bottom = new BoundingBox(zoneBounds.getMinX(), zoneBounds.getMaxY() - edgeH, zoneBounds.getWidth(), edgeH);

        Bounds center = buildCenterBounds(zoneBounds, edgeW, edgeH);

        zones.add(new DockDropZone(element, DockPosition.LEFT, DockDropZoneType.EDGE, left, depth, null, null));
        zones.add(new DockDropZone(element, DockPosition.RIGHT, DockDropZoneType.EDGE, right, depth, null, null));
        zones.add(new DockDropZone(element, DockPosition.TOP, DockDropZoneType.EDGE, top, depth, null, null));
        zones.add(new DockDropZone(element, DockPosition.BOTTOM, DockDropZoneType.EDGE, bottom, depth, null, null));
        zones.add(new DockDropZone(element, DockPosition.CENTER, DockDropZoneType.CENTER, center, depth, null, null));

        if (view instanceof TabPane tabPane) {
            addTabHeaderZone(element, tabPane, depth, zones);
        }
    }

    private double calculateDropZoneEdgeSize(double span, double ratio, double minSize, double maxRatio) {
        if (span <= 0) {
            return 0;
        }
        double maxSize = span * maxRatio;
        if (maxSize <= 0) {
            return 0;
        }
        double normalizedMin = Math.min(minSize, maxSize);
        return Math.clamp(span * ratio, normalizedMin, maxSize);
    }

    private Bounds buildCenterBounds(Bounds bounds, double edgeW, double edgeH) {
        double innerW = bounds.getWidth() - (edgeW * 2);
        double innerH = bounds.getHeight() - (edgeH * 2);
        if (innerW <= 1 || innerH <= 1) {
            return bounds;
        }
        double innerX = bounds.getMinX() + edgeW;
        double innerY = bounds.getMinY() + edgeH;
        return new BoundingBox(innerX, innerY, innerW, innerH);
    }

    private void addTabHeaderZone(DockElement element, TabPane tabPane, int depth, List<DockDropZone> zones) {
        tabPane.applyCss();
        Node headerArea = tabPane.lookup(".tab-header-area");
        if (headerArea == null) {
            return;
        }
        Bounds headerBounds = headerArea.localToScene(headerArea.getBoundsInLocal());
        if (headerBounds.getWidth() <= 0 || headerBounds.getHeight() <= 0) {
            return;
        }
        zones.add(new DockDropZone(element, DockPosition.CENTER, DockDropZoneType.TAB_HEADER,
            headerBounds, depth, null, null));
    }

    private Integer resolveTabInsertIndex(DockDropZone zone, double sceneX) {
        Node view = viewCache.get(zone.getTarget().getId());
        if (!(view instanceof TabPane tabPane)) {
            return null;
        }
        List<Bounds> headerBounds = collectTabHeaderBounds(tabPane);
        if (headerBounds.isEmpty()) {
            return null;
        }
        for (int i = 0; i < headerBounds.size(); i++) {
            Bounds b = headerBounds.get(i);
            double centerX = b.getMinX() + (b.getWidth() / 2.0);
            if (sceneX < centerX) {
                return i;
            }
        }
        return headerBounds.size();
    }

    private Double resolveTabInsertLineX(DockDropZone zone, int tabIndex) {
        Node view = viewCache.get(zone.getTarget().getId());
        if (!(view instanceof TabPane tabPane)) {
            return null;
        }
        List<Bounds> headerBounds = collectTabHeaderBounds(tabPane);
        if (headerBounds.isEmpty()) {
            return null;
        }
        if (tabIndex <= 0) {
            return headerBounds.getFirst().getMinX();
        }
        if (tabIndex >= headerBounds.size()) {
            return headerBounds.getLast().getMaxX();
        }
        Bounds left = headerBounds.get(tabIndex - 1);
        Bounds right = headerBounds.get(tabIndex);
        return (left.getMaxX() + right.getMinX()) / 2.0;
    }

    private List<Bounds> collectTabHeaderBounds(TabPane tabPane) {
        tabPane.applyCss();
        List<Bounds> bounds = new ArrayList<>();
        for (Node header : tabPane.lookupAll(".tab")) {
            if (!header.isVisible()) {
                continue;
            }
            Bounds b = header.localToScene(header.getBoundsInLocal());
            if (b.getWidth() > 0 && b.getHeight() > 0) {
                bounds.add(b);
            }
        }
        bounds.sort((a, b) -> Double.compare(a.getMinX(), b.getMinX()));
        return bounds;
    }

    private int getZonePriority(DockDropZone zone) {
        int typePriority = switch (zone.getType()) {
            case TAB_INSERT -> 400;
            case TAB_HEADER -> 350;
            case EDGE -> 200;
            case CENTER -> 100;
        };
        return (zone.getDepth() * 1000) + typePriority;
    }

    private Bounds insetBounds(Bounds bounds, double inset) {
        double w = bounds.getWidth() - (inset * 2);
        double h = bounds.getHeight() - (inset * 2);
        if (w <= 0 || h <= 0) {
            return bounds;
        }
        return new BoundingBox(bounds.getMinX() + inset, bounds.getMinY() + inset, w, h);
    }

    /**
     * Calculates the normalized distance from the center of the bounds to the given point.
     */
    private double calculateDistanceFromCenter(Bounds b, double sceneX, double sceneY) {
        double[] center = getCenter(b);
        double dx = Math.abs(sceneX - center[0]) / (b.getWidth() / 2);
        double dy = Math.abs(sceneY - center[1]) / (b.getHeight() / 2);
        return Math.max(dx, dy);
    }

    private double[] getCenter(Bounds b) {
        return new double[]{b.getMinX() + b.getWidth() / 2, b.getMinY() + b.getHeight() / 2};
    }

    /**
     * Compares two TargetCandidates for selection priority.
     * @param a First candidate
     * @param b Second candidate
     * @return Comparison result
     */
    private int compareCandidates(TargetCandidate a, TargetCandidate b) {
        int tabHeaderResult = compareTabHeaderPriority(a, b);
        if (tabHeaderResult != 0) return tabHeaderResult;
        int leafResult = compareLeafPriority(a, b);
        if (leafResult != 0) return leafResult;
        int containerResult = compareContainerPriority(a, b);
        if (containerResult != 0) return containerResult;
        return compareAreaPriority(a, b);
    }

    private int compareTabHeaderPriority(TargetCandidate a, TargetCandidate b) {
        boolean aIsTabHeader = a.isTabHeader;
        boolean bIsTabHeader = b.isTabHeader;
        if (aIsTabHeader && !bIsTabHeader) return -1;
        if (!aIsTabHeader && bIsTabHeader) return 1;
        return 0;
    }


    private int compareLeafPriority(TargetCandidate a, TargetCandidate b) {
        boolean aIsLeaf = a.element instanceof DockNode;
        boolean bIsLeaf = b.element instanceof DockNode;
        if (aIsLeaf && !bIsLeaf) return -1;
        if (!aIsLeaf && bIsLeaf) return 1;
        return 0;
    }

    private int compareContainerPriority(TargetCandidate a, TargetCandidate b) {
        boolean aIsContainer = a.element instanceof DockContainer;
        boolean bIsContainer = b.element instanceof DockContainer;
        if (aIsContainer && !bIsContainer) return -1;
        if (!aIsContainer && bIsContainer) return 1;
        return 0;
    }

    private int compareAreaPriority(TargetCandidate a, TargetCandidate b) {
        double aArea = a.bounds.getWidth() * a.bounds.getHeight();
        double bArea = b.bounds.getWidth() * b.bounds.getHeight();
        if (isNearCenter(a, b)) {
            return Double.compare(aArea, bArea);
        } else if (isNearEdge(a, b)) {
            return Double.compare(bArea, aArea);
        }
        return 0;
    }

    private boolean isNearCenter(TargetCandidate a, TargetCandidate b) {
        return a.distanceFromCenter < 0.6 && b.distanceFromCenter < 0.6;
    }

    private boolean isNearEdge(TargetCandidate a, TargetCandidate b) {
        return a.distanceFromCenter >= 0.6 || b.distanceFromCenter >= 0.6;
    }

    /**
     * Finds the DockElement by its ID.
     * @param id The ID of the DockElement
     * @return The DockElement or null if not found
     */
    private DockElement findElementById(String id) {
        DockElement root = dockGraph.getRoot();
        if (root == null) return null;
        if (root.getId().equals(id)) return root;
        if (root instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                DockElement result = findElementByIdRecursive(child, id);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * Recursively finds the DockElement by its ID.
     * @param element The current DockElement
     * @param id The ID to find
     * @return The DockElement or null if not found
     */
    private DockElement findElementByIdRecursive(DockElement element, String id) {
        if (element.getId().equals(id)) {
            return element;
        }
        if (element instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                DockElement result = findElementByIdRecursive(child, id);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * Checks if the given coordinates are over a tab header.
     * @param node The node
     * @param x X coordinate
     * @param y Y coordinate
     * @return True if over tab header, false otherwise
     */
    private boolean isOverTabHeader(Node node, double x, double y) {
        if (!(node instanceof TabPane tabPane) || tabPane.getScene() == null) {
            return false;
        }
        Node headerArea = tabPane.lookup(".tab-header-area");
        if (headerArea == null) {
            return false;
        }
        Bounds headerBounds = headerArea.localToScene(headerArea.getBoundsInLocal());
        return headerBounds.contains(x, y);
    }

    private void disposeTabs(TabPane tabPane) {
        for (Tab tab : tabPane.getTabs()) {
            Object cleanup = tab.getProperties().remove(TAB_CLEANUP_KEY);
            if (cleanup instanceof Runnable runnable) {
                runnable.run();
            }
            if (tab.textProperty().isBound()) {
                tab.textProperty().unbind();
            }
            if (tab.closableProperty().isBound()) {
                tab.closableProperty().unbind();
            }
            tab.setOnCloseRequest(null);
            tab.setOnClosed(null);
            tab.setGraphic(null);
            tab.setContent(null);
        }
    }

    @SuppressWarnings("unchecked")
    private void registerCleanupTask(Node view, Runnable cleanupTask) {
        if (view == null || cleanupTask == null) {
            return;
        }
        Object existing = view.getProperties().get(CLEANUP_TASKS_KEY);
        List<Runnable> cleanupTasks;
        if (existing instanceof List<?> list) {
            cleanupTasks = (List<Runnable>) list;
        } else {
            cleanupTasks = new ArrayList<>();
            view.getProperties().put(CLEANUP_TASKS_KEY, cleanupTasks);
        }
        cleanupTasks.add(cleanupTask);
    }

    @SuppressWarnings("unchecked")
    private void runCleanupTasks(Node view) {
        if (view == null) {
            return;
        }
        Object existing = view.getProperties().remove(CLEANUP_TASKS_KEY);
        if (!(existing instanceof List<?> list)) {
            if (view instanceof DockNodeView dockNodeView) {
                dockNodeView.dispose();
            }
            return;
        }

        for (Object task : list) {
            if (task instanceof Runnable runnable) {
                runnable.run();
            }
        }

        if (view instanceof DockNodeView dockNodeView) {
            dockNodeView.dispose();
        }
    }

    /**
     * Clears the entire view cache.
     * This is called before a new scene graph is built to ensure no stale views are used.
     */
    public void clearCache() {
        for (Node view : new ArrayList<>(viewCache.values())) {
            runCleanupTasks(view);
        }
        viewCache.clear();
    }

    /**
     * Sets the action to be performed when a node close is requested.
     * @param onNodeCloseRequest The action to set
     */
    public void setOnNodeCloseRequest(BiConsumer<DockNode, DockCloseSource> onNodeCloseRequest) {
        this.onNodeCloseRequest = onNodeCloseRequest;
    }

    /**
     * Sets the action to be performed when a node float is requested.
     * @param onNodeFloatRequest The action to set
     */
    public void setOnNodeFloatRequest(Consumer<DockNode> onNodeFloatRequest) {
        this.onNodeFloatRequest = onNodeFloatRequest;
    }

    /**
     * Sets the action to be performed when a node should be moved to a sidebar.
     * @param onNodePinToSideBarRequest The action to set
     */
    public void setOnNodePinToSideBarRequest(BiConsumer<DockNode, Side> onNodePinToSideBarRequest) {
        this.onNodePinToSideBarRequest = onNodePinToSideBarRequest;
    }

    /**
     * Sets a predicate controlling whether float actions are available for a node.
     * This affects tab/header context menus and float-action callbacks.
     *
     * @param canFloatNodePredicate predicate deciding float availability per node
     */
    public void setCanFloatNodePredicate(Predicate<DockNode> canFloatNodePredicate) {
        if (canFloatNodePredicate == null) {
            this.canFloatNodePredicate = dockNode -> true;
            return;
        }
        this.canFloatNodePredicate = canFloatNodePredicate;
    }

    /**
     * Sets the resolver used for localized framework UI strings.
     *
     * @param textResolver localized text resolver; {@code null} restores built-in English defaults
     */
    public void setTextResolver(BiFunction<String, Object[], String> textResolver) {
        this.textResolver = textResolver == null ? DEFAULT_TEXT_RESOLVER : textResolver;
    }

    /**
     * Returns the active close-button rendering mode.
     *
     * @return close-button mode
     */
    public DockCloseButtonMode getCloseButtonMode() {
        return closeMode.get();
    }

    /**
     * Sets the close-button rendering mode for node/tab controls.
     *
     * @param closeButtonMode close-button mode, ignored when {@code null}
     */
    public void setCloseButtonMode(DockCloseButtonMode closeButtonMode) {
        if (closeButtonMode != null) {
            closeMode.set(closeButtonMode);
        }
    }

    /**
     * Changes the placement of float buttons on existing and future panels.
     * @param mode placement to apply, or null to leave it unchanged
     */
    public void setFloatButtonMode(DockFloatButtonMode mode) {
        if (mode != null) {
            floatMode.set(mode);
        }
    }

    /**
     * Returns the current placement of float buttons.
     * @return the configured mode, initially {@link DockFloatButtonMode#BOTH}
     */
    public DockFloatButtonMode getFloatButtonMode() {
        return floatMode.get();
    }

    /**
     * Changes the placement of maximize and restore buttons on existing and future panels.
     * @param mode placement to apply, or null to leave it unchanged
     */
    public void setMaximizeButtonMode(DockMaximizeButtonMode mode) {
        if (mode != null) {
            maximizeMode.set(mode);
        }
    }

    /**
     * Returns the current placement of maximize and restore buttons.
     * @return the configured mode, initially {@link DockMaximizeButtonMode#AUTO}
     */
    public DockMaximizeButtonMode getMaximizeButtonMode() {
        return maximizeMode.get();
    }

    /**
     * Returns the active dock-node title-bar rendering mode.
     *
     * @return title-bar mode
     */
    public DockTitleBarMode getTitleBarMode() {
        return titleBarMode;
    }

    /**
     * Sets the title-bar rendering mode for dock nodes.
     *
     * @param titleBarMode title-bar mode, ignored when {@code null}
     */
    public void setTitleBarMode(DockTitleBarMode titleBarMode) {
        if (titleBarMode != null) {
            this.titleBarMode = titleBarMode;
            for (Node view : viewCache.values()) {
                if (view instanceof DockNodeView dockNodeView) {
                    applyTitleBarVisibility(dockNodeView, dockNodeView.getDockNode());
                }
            }
        }
    }

    /**
     * Returns the Node view for a given DockElement, or null if not found.
     *
     * @param element dock element to resolve
     * @return cached JavaFX node, or {@code null}
     */
    public Node getViewForElement(DockElement element) {
        if (element == null) return null;
        return viewCache.get(element.getId());
    }

    /**
     * Returns the DockNodeView for a given DockNode, or null if not found.
     *
     * @param node dock node to resolve
     * @return cached {@link DockNodeView}, or {@code null}
     */
    public DockNodeView getDockNodeView(DockNode node) {
        Node n = getViewForElement(node);
        if (n instanceof DockNodeView dnv) return dnv;
        return null;
    }

    private String text(String key, Object... args) {
        String resolvedKey = Objects.requireNonNull(key, "key");
        return textResolver.apply(resolvedKey, args == null ? new Object[0] : args);
    }

    /**
     * Helper class to represent a candidate for D&amp;D target selection.
     */
    private static class TargetCandidate {
        final DockElement element;
        final Node node;
        final Bounds bounds;
        final double distanceFromCenter;
        final boolean isTabHeader;
        TargetCandidate(DockElement element, Node node, Bounds bounds, double distanceFromCenter, boolean isTabHeader) {
            this.element = element;
            this.node = node;
            this.bounds = bounds;
            this.distanceFromCenter = distanceFromCenter;
            this.isTabHeader = isTabHeader;
        }
    }

    private record TabHeader(HBox node, Runnable cleanup) {
    }
}
