package org.snapfx.view;

import org.snapfx.close.DockCloseSource;
import org.snapfx.dnd.DockDragService;
import org.snapfx.model.*;
import org.snapfx.theme.DockThemeStyleClasses;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.event.Event;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Side;
import javafx.scene.AccessibleAttribute;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.HBox;
import javafx.stage.WindowEvent;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testfx.framework.junit5.ApplicationTest;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for DockLayoutEngine using TestFX.
 */
class DockLayoutEngineTest extends ApplicationTest {
    private DockGraph dockGraph;
    private DockLayoutEngine layoutEngine;
    private DockDragService dragService;

    @BeforeAll
    static void initJavaFX() {
        // Initialize JavaFX for headless tests without Swing
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // JavaFX is already running
        }
    }

    @BeforeEach
    void setUp() {
        dockGraph = new DockGraph();
        dragService = new DockDragService(dockGraph);
        layoutEngine = new DockLayoutEngine(dockGraph, dragService);
    }

    @Test
    void panelCommandsUpdateLiveAndRemainIndependentAcrossTabAndHeader() {
        DockNode editor = new DockNode(new Label(), "Editor");
        DockNode log = new DockNode(new Label(), "Log");
        dockGraph.setRoot(editor);
        dockGraph.dock(log, editor, DockPosition.CENTER);
        TabPane tabs = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        Tab tab = tabs.getTabs().getFirst();
        DockNodeView view = layoutEngine.getDockNodeView(editor);
        var label = new SimpleStringProperty("Run");
        var disabled = new SimpleBooleanProperty(false);
        var invoked = new AtomicReference<DockNode>();
        var action = new DockPanelAction(label, disabled, DockPanelAction.Placement.BOTH, invoked::set);
        editor.getPanelActions().add(action);
        Button button = (Button) tab.getGraphic().lookup(".dock-panel-actions .button");
        MenuItem item = tab.getContextMenu().getItems().getLast();
        for (ContextMenu menu : List.of(tab.getContextMenu(), view.getHeaderContextMenu())) {
            var items = menu.getItems();
            assertEquals("Close", items.get(items.size() - 3).getText());
            assertInstanceOf(SeparatorMenuItem.class, items.get(items.size() - 2));
            assertEquals("Run", items.getLast().getText());
        }
        assertNotNull(button);
        assertNotSame(button, view.getHeader().lookup(".dock-panel-actions .button"));
        label.set("Start");
        assertEquals("Start", button.getAccessibleText());
        assertEquals("Start", item.getText());
        disabled.set(true);
        assertTrue(button.isDisabled());
        assertTrue(item.isDisable());
        item.fire();
        assertNull(invoked.get());
        disabled.set(false);
        button.fire();
        assertSame(editor, invoked.get());
        editor.getPanelActions().clear();
        assertNull(tab.getGraphic().lookup(".dock-panel-actions .button"));
        assertFalse(tab.getContextMenu().getItems().contains(item));
        assertEquals("Close", tab.getContextMenu().getItems().getLast().getText());
    }

    @Test
    void maximizeMenuProjectsOnlyTheChosenPanelAndRestoresTheSplit() {
        DockNode editor = new DockNode(new Label(), "Editor");
        DockNode log = new DockNode(new Label(), "Log");
        dockGraph.setRoot(editor);
        dockGraph.dock(log, editor, DockPosition.BOTTOM);
        assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        var menu = layoutEngine.getDockNodeView(editor).getHeaderContextMenu();
        assertEquals(List.of("Float", "Maximize", "Move to Left Sidebar", "Move to Right Sidebar", "Close"),
            menu.getItems().stream().map(MenuItem::getText).toList());
        assertPanelMenuIcons(menu);
        MenuItem maximize = menu.getItems().get(1);
        editor.setMaximizable(false);
        Event.fireEvent(menu, new WindowEvent(menu, WindowEvent.WINDOW_SHOWING));
        assertTrue(maximize.isDisable());
        editor.setMaximizable(true);
        Event.fireEvent(menu, new WindowEvent(menu, WindowEvent.WINDOW_SHOWING));
        assertFalse(maximize.isDisable());
        maximize.fire();
        var view = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        assertNull(layoutEngine.getDockNodeView(log));
        var restore = view.getHeaderContextMenu().getItems().get(1);
        assertMenuItemHasIcon(view.getHeaderContextMenu(), "Restore", DockThemeStyleClasses.DOCK_CONTROL_ICON_RESTORE);
        assertEquals("Restore", restore.getText());
        restore.fire();
        assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
    }

    @Test
    void doubleClickRespectsPanelPermissionAndIgnoresCommandButtons() {
        DockNode editor = new DockNode(new Label(), "Editor");
        dockGraph.setRoot(editor);
        dockGraph.dock(new DockNode(new Label(), "Log"), editor, DockPosition.RIGHT);
        layoutEngine.buildSceneGraph();
        HBox header = layoutEngine.getDockNodeView(editor).getHeader();
        editor.setMaximizable(false);
        doubleClickHeader(header, header);
        assertNull(dockGraph.maximizedElementProperty().get());
        editor.setMaximizable(true);
        doubleClickHeader(header, header.lookup(".button"));
        assertNull(dockGraph.maximizedElementProperty().get());
        doubleClickHeader(header, header);
        assertSame(editor, dockGraph.maximizedElementProperty().get());
    }

    private void doubleClickHeader(HBox header, Node target) {
        assertNotNull(target);
        header.getOnMouseClicked().handle(new MouseEvent(header, target, MouseEvent.MOUSE_CLICKED,
            0, 0, 0, 0, MouseButton.PRIMARY, 2, false, false, false, false, false, false, false,
            true, false, true, new PickResult(target, 0, 0)));
    }

    @Test
    void testBuildEmptyGraph() {
        Node view = layoutEngine.buildSceneGraph();
        assertNotNull(view);
    }

    @Test
    void testBuildEmptyGraphReusesStableEmptyLayout() {
        Node first = layoutEngine.buildSceneGraph();
        Node second = layoutEngine.buildSceneGraph();

        assertInstanceOf(StackPane.class, first);
        assertSame(first, second);
    }

    @Test
    void largeWorkspaceResolvesDragTargetsWithoutGrowingTheViewCache() {
        interact(() -> {
            for (int group = 0; group < 6; group++) {
                var anchor = new DockNode(new Label("Tool"), "Group " + group);
                if (group == 0) dockGraph.setRoot(anchor);
                else dockGraph.dock(anchor, dockGraph.getRoot(), DockPosition.RIGHT);
                for (int tab = 1; tab < 10; tab++) {
                    dockGraph.dock(new DockNode(new Label("Editor"), "Tab " + tab), anchor, DockPosition.CENTER);
                }
            }
            var scene = new Scene(new StackPane(layoutEngine.buildSceneGraph()), 1440, 900);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            int views = getViewCache().size();
            assertTrue(views >= 60);
            var samples = new ArrayList<Long>();
            for (int i = 0; i < 120; i++) {
                long start = System.nanoTime();
                var zones = layoutEngine.collectDropZones();
                var target = layoutEngine.findBestDropZone(zones, 60 + (i % 12) * 120, 450);
                long elapsed = System.nanoTime() - start;
                assertNotNull(target);
                if (i >= 20) samples.add(elapsed);
            }
            samples.sort(Long::compareTo);
            System.out.printf("60 panels, %d views, 100 drag queries: median %d us, p95 %d us%n",
                views, samples.get(49) / 1000, samples.get(94) / 1000);
            assertEquals(views, getViewCache().size());
            layoutEngine.clearCache();
            assertTrue(getViewCache().isEmpty());
        });
    }

    @Test
    void testCollectDropZonesIncludesVisibleCenterZoneForEmptyLayout() {
        Scene scene = new Scene(new StackPane(layoutEngine.buildSceneGraph()), 640, 480);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        List<DockDropZone> zones = layoutEngine.collectDropZones();

        assertEquals(1, zones.size());
        DockDropZone zone = zones.getFirst();
        assertNull(zone.getTarget());
        assertEquals(DockPosition.CENTER, zone.getPosition());
        assertEquals(DockDropZoneType.CENTER, zone.getType());
        assertNotNull(zone.getBounds());
        assertTrue(zone.getBounds().getWidth() > 0);
        assertTrue(zone.getBounds().getHeight() > 0);
    }

    @Test
    void maximizeButtonsFollowPlacementAndSharedTabPermissionWithoutRebuilding() {
        DockNode editor = new DockNode(new Label(), "Editor");
        DockNode log = new DockNode(new Label(), "Log");
        DockNode tasks = new DockNode(new Label(), "Tasks");
        dockGraph.setRoot(editor);
        dockGraph.dock(log, editor, DockPosition.BOTTOM);
        dockGraph.dock(tasks, log, DockPosition.CENTER);
        layoutEngine.setTitleBarMode(DockTitleBarMode.ALWAYS);
        layoutEngine.buildSceneGraph();
        var group = (TabPane) layoutEngine.getViewForElement(log.getParent());
        Button tab = (Button) group.getTabs().getFirst().getGraphic().lookup(".dock-tab-maximize-button");
        Button title = (Button) layoutEngine.getDockNodeView(log).getHeader().lookup(".dock-node-maximize-button");
        Button single = (Button) layoutEngine.getDockNodeView(editor).getHeader().lookup(".dock-node-maximize-button");
        assertEquals(DockMaximizeButtonMode.AUTO, layoutEngine.getMaximizeButtonMode());
        assertTrue(single.isVisible());
        assertTrue(tab.isVisible());
        assertFalse(title.isManaged());
        assertEquals("Maximize", tab.getAccessibleText());
        assertTrue(tab.getGraphic().getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON_MAXIMIZE));

        layoutEngine.setMaximizeButtonMode(DockMaximizeButtonMode.TITLE_ONLY);
        assertTrue(title.isVisible());
        assertFalse(tab.isManaged());
        layoutEngine.setMaximizeButtonMode(DockMaximizeButtonMode.TAB_ONLY);
        assertFalse(single.isManaged());
        assertFalse(title.isVisible());
        assertTrue(tab.isVisible());
        layoutEngine.setMaximizeButtonMode(DockMaximizeButtonMode.NEVER);
        assertFalse(tab.isVisible());
        assertFalse(single.isVisible());
        assertTrue(dockGraph.canToggleMaximize(log));
        layoutEngine.setMaximizeButtonMode(DockMaximizeButtonMode.BOTH);
        assertTrue(title.isManaged());
        assertTrue(tab.isManaged());
        tasks.setMaximizable(false);
        assertFalse(tab.isVisible());
        assertFalse(title.isManaged());
        assertTrue(single.isVisible());
        tasks.setMaximizable(true);
        dockGraph.setLocked(true);
        assertFalse(single.isVisible());
        assertFalse(tab.isManaged());
        dockGraph.setLocked(false);
        tab.fire();
        assertSame(log.getParent(), dockGraph.maximizedElementProperty().get());
        var expanded = (TabPane) layoutEngine.buildSceneGraph();
        Button restore = (Button) expanded.getTabs().getFirst().getGraphic().lookup(".dock-tab-maximize-button");
        assertEquals("Restore", restore.getAccessibleText());
        assertTrue(restore.getGraphic().getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON_RESTORE));
        dockGraph.setLocked(true);
        assertTrue(restore.isVisible());
        restore.fire();
        assertNull(dockGraph.maximizedElementProperty().get());
    }

    @Test
    void testDefaultTitleBarModeIsAuto() {
        assertEquals(DockTitleBarMode.AUTO, layoutEngine.getTitleBarMode());
    }

    @Test
    void testBuildSingleNode() {
        DockNode node = new DockNode(new Label("Test"), "Test Node");
        dockGraph.setRoot(node);

        Node view = layoutEngine.buildSceneGraph();
        assertNotNull(view);
        assertInstanceOf(DockNodeView.class, view);

        DockNodeView nodeView = (DockNodeView) view;
        assertEquals(node, nodeView.getDockNode());
    }

    @Test
    void testBuildTabPane() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        Node view = layoutEngine.buildSceneGraph();
        assertNotNull(view);
        assertInstanceOf(TabPane.class, view);

        TabPane tabPane = (TabPane) view;
        assertEquals(2, tabPane.getTabs().size());
    }

    @Test
    void testDockNodeTabTextUsesTitle() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = (TabPane) layoutEngine.buildSceneGraph();
        assertEquals("Node 1", tabPane.getTabs().get(0).getText());
        assertTrue(tabPane.getTabs().get(0).getStyleClass().contains(DockThemeStyleClasses.DOCK_TAB_GRAPHIC));

        node1.setTitle("Renamed");
        assertEquals("Renamed", tabPane.getTabs().get(0).getText());
    }

    @Test
    void testContainerTabUsesRepresentativeNodeTitleAndIconSummary() {
        DockNode plainNode = new DockNode(new Label("Plain"), "Plain");
        DockNode splitNode1 = new DockNode(new Label("Split 1"), "Split 1");
        DockNode splitNode2 = new DockNode(new Label("Split 2"), "Split 2");
        WritableImage splitIcon = new WritableImage(16, 16);
        splitNode1.setIcon(splitIcon);
        DockSplitPane splitPane = new DockSplitPane(Orientation.HORIZONTAL);
        splitPane.addChild(splitNode1);
        splitPane.addChild(splitNode2);

        DockTabPane rootTabPane = new DockTabPane();
        rootTabPane.addChild(plainNode);
        rootTabPane.addChild(splitPane);
        dockGraph.setRoot(rootTabPane);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        Tab containerTab = tabPane.getTabs().get(1);

        assertEquals("Split 1 +1", containerTab.getText());
        assertNotEquals("DockSplitPane", containerTab.getText());

        HBox header = assertInstanceOf(HBox.class, containerTab.getGraphic());
        StackPane iconPane = assertInstanceOf(StackPane.class, header.getChildren().getFirst());
        ImageView iconView = assertInstanceOf(ImageView.class, iconPane.getChildren().getFirst());
        assertEquals(splitIcon, iconView.getImage());
    }

    @Test
    void testContainerTabFollowsSelectedInnerTabForRepresentativeTitleAndIcon() {
        DockNode plainNode = new DockNode(new Label("Plain"), "Plain");
        DockNode innerNode1 = new DockNode(new Label("One"), "One");
        DockNode innerNode2 = new DockNode(new Label("Two"), "Two");
        DockNode splitSiblingNode = new DockNode(new Label("Split Sibling"), "Split Sibling");
        WritableImage icon1 = new WritableImage(16, 16);
        WritableImage icon2 = new WritableImage(16, 16);
        innerNode1.setIcon(icon1);
        innerNode2.setIcon(icon2);

        DockTabPane innerTabPane = new DockTabPane();
        innerTabPane.addChild(innerNode1);
        innerTabPane.addChild(innerNode2);
        innerTabPane.setSelectedIndex(0);

        DockSplitPane splitPane = new DockSplitPane(Orientation.HORIZONTAL);
        splitPane.addChild(innerTabPane);
        splitPane.addChild(splitSiblingNode);

        DockTabPane rootTabPane = new DockTabPane();
        rootTabPane.addChild(plainNode);
        rootTabPane.addChild(splitPane);
        dockGraph.setRoot(rootTabPane);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        Tab containerTab = tabPane.getTabs().get(1);
        assertEquals("One +2", containerTab.getText());

        innerTabPane.setSelectedIndex(1);
        assertEquals("Two +2", containerTab.getText());

        HBox header = assertInstanceOf(HBox.class, containerTab.getGraphic());
        StackPane iconPane = assertInstanceOf(StackPane.class, header.getChildren().getFirst());
        ImageView iconView = assertInstanceOf(ImageView.class, iconPane.getChildren().getFirst());
        assertEquals(icon2, iconView.getImage());
    }

    /**
     * Regression test: Tab close must use the same close handler as the title bar.
     * Bug: Closing a tab bypassed onNodeCloseRequest, so hidden nodes were not tracked.
     * Fix: Route tab close requests through the shared close handler.
     * Date: 2026-02-14
     */
    @Test
    void testTabCloseRequestUsesCloseHandler() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        AtomicReference<DockNode> closedNode = new AtomicReference<>();
        AtomicReference<DockCloseSource> closeSource = new AtomicReference<>();
        layoutEngine.setOnNodeCloseRequest((node, source) -> {
            closedNode.set(node);
            closeSource.set(source);
        });

        TabPane tabPane = (TabPane) layoutEngine.buildSceneGraph();
        Tab tab = tabPane.getTabs().get(0);
        Event event = new Event(Tab.TAB_CLOSE_REQUEST_EVENT);

        tab.getOnCloseRequest().handle(event);

        assertEquals(node1, closedNode.get());
        assertEquals(DockCloseSource.TAB, closeSource.get());
        assertTrue(event.isConsumed());
    }

    @Test
    void testTabContextMenuContainsExpectedActions() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu contextMenu = tabPane.getTabs().getFirst().getContextMenu();
        assertNotNull(contextMenu);

        List<String> itemLabels = contextMenu.getItems().stream().map(MenuItem::getText).toList();
        assertEquals("Maximize", itemLabels.get(1));
        assertEquals("Close", itemLabels.getLast());
        assertPanelMenuIcons(contextMenu);
        assertTrue(itemLabels.contains("Close Others"));
        assertTrue(itemLabels.contains("Close All"));
        assertTrue(itemLabels.contains("Float"));
        assertMenuItemHasIcon(contextMenu, "Close", DockThemeStyleClasses.DOCK_CONTROL_ICON_CLOSE);
        assertMenuItemHasIcon(contextMenu, "Float", DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT);
    }

    @Test
    void testTabContextMenuCloseOthersUsesTabCloseSource() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        DockNode node3 = new DockNode(new Label("Test3"), "Node 3");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);
        dockGraph.dock(node3, node2, DockPosition.CENTER);

        List<DockNode> closedNodes = new ArrayList<>();
        List<DockCloseSource> closeSources = new ArrayList<>();
        layoutEngine.setOnNodeCloseRequest((node, source) -> {
            closedNodes.add(node);
            closeSources.add(source);
        });

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu contextMenu = tabPane.getTabs().getFirst().getContextMenu();
        MenuItem closeOthersItem = contextMenu.getItems().stream()
            .filter(item -> "Close Others".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        closeOthersItem.fire();

        assertEquals(2, closedNodes.size());
        assertTrue(closedNodes.contains(node2));
        assertTrue(closedNodes.contains(node3));
        assertTrue(closeSources.stream().allMatch(source -> source == DockCloseSource.TAB));
    }

    @Test
    void closeAndFloatModesUpdateBothSurfacesAndPreservePermissions() {
        DockNode editor = new DockNode(new Label(), "Editor");
        DockNode log = new DockNode(new Label(), "Log");
        DockNode tasks = new DockNode(new Label(), "Tasks");
        dockGraph.setRoot(editor);
        dockGraph.dock(log, editor, DockPosition.BOTTOM);
        dockGraph.dock(tasks, log, DockPosition.CENTER);
        layoutEngine.setTitleBarMode(DockTitleBarMode.ALWAYS);
        layoutEngine.buildSceneGraph();
        var group = (TabPane) layoutEngine.getViewForElement(log.getParent());
        Tab tab = group.getTabs().getFirst();
        Button detach = (Button) tab.getGraphic().lookup(".dock-tab-float-button");
        DockNodeView title = layoutEngine.getDockNodeView(log);
        DockNodeView single = layoutEngine.getDockNodeView(editor);
        assertEquals(DockCloseButtonMode.BOTH, layoutEngine.getCloseButtonMode());
        assertEquals(DockFloatButtonMode.BOTH, layoutEngine.getFloatButtonMode());

        for (DockMaximizeButtonMode mode : DockMaximizeButtonMode.values()) {
            layoutEngine.setCloseButtonMode(DockCloseButtonMode.valueOf(mode.name()));
            layoutEngine.setFloatButtonMode(DockFloatButtonMode.valueOf(mode.name()));
            boolean onTab = switch (mode) {
                case AUTO, TAB_ONLY, BOTH -> true;
                default -> false;
            };
            boolean onTitle = mode == DockMaximizeButtonMode.TITLE_ONLY || mode == DockMaximizeButtonMode.BOTH;
            boolean standalone = onTitle || mode == DockMaximizeButtonMode.AUTO;
            assertEquals(onTab, tab.isClosable(), mode.name());
            assertEquals(onTab, detach.isManaged(), mode.name());
            assertEquals(onTitle, title.isFloatButtonVisible(), mode.name());
            assertEquals(onTitle, title.isCloseButtonVisible(), mode.name());
            assertEquals(standalone, single.isFloatButtonVisible(), mode.name());
            assertEquals(standalone, single.isCloseButtonVisible(), mode.name());
        }

        layoutEngine.setCloseButtonMode(DockCloseButtonMode.BOTH);
        assertTrue(tab.isClosable());
        assertFalse(detach.isVisible());
        layoutEngine.setFloatButtonMode(DockFloatButtonMode.BOTH);
        log.setFloatable(false);
        log.setCloseable(false);
        assertFalse(tab.isClosable());
        assertFalse(detach.isVisible());
        assertFalse(title.isCloseButtonVisible());
        assertFalse(title.isFloatButtonVisible());
        assertTrue(single.isCloseButtonVisible());
        dockGraph.setLocked(true);
        assertFalse(single.isCloseButtonVisible());
        assertFalse(single.isFloatButtonVisible());
    }

    @Test
    void testCloseButtonModeTitleOnlyHidesTabClose() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        layoutEngine.setCloseButtonMode(DockCloseButtonMode.TITLE_ONLY);

        TabPane tabPane = (TabPane) layoutEngine.buildSceneGraph();
        for (Tab tab : tabPane.getTabs()) {
            assertFalse(tab.isClosable());
        }
    }

    @Test
    void testCloseButtonModeTabOnlyHidesTitleClose() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        layoutEngine.setCloseButtonMode(DockCloseButtonMode.TAB_ONLY);

        DockNodeView nodeView = (DockNodeView) layoutEngine.buildSceneGraph();
        assertFalse(nodeView.isCloseButtonVisible());
    }

    @Test
    void headerActionsExposeLocalizedNamesAndKeyboardFocus() {
        dockGraph.setRoot(new DockNode(new Label("Content"), "Tool"));
        var view = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        var buttons = view.getHeader().getChildren().stream().filter(Button.class::isInstance)
            .map(Button.class::cast).toList();
        assertEquals(2, buttons.size());
        for (var button : buttons) {
            assertEquals(button.getTooltip().getText(), button.getAccessibleText());
            assertTrue(button.isFocusTraversable());
            button.getTooltip().setText("Translated action");
            assertEquals("Translated action", button.queryAccessibleAttribute(AccessibleAttribute.TEXT));
        }
    }

    @Test
    void testTitleCloseButtonUsesCssCloseGlyph() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());

        Button closeButton = nodeView.getHeader().getChildren().stream()
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> !button.getStyleClass().contains(DockThemeStyleClasses.DOCK_NODE_FLOAT_BUTTON))
            .findFirst()
            .orElseThrow();

        Node closeGraphic = closeButton.getGraphic();
        assertNotNull(closeGraphic);
        assertTrue(closeGraphic.getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON));
        assertTrue(closeGraphic.getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON_CLOSE));

        MouseEvent press = createPrimaryPressEvent(nodeView.getHeader(), closeButton);
        nodeView.getHeader().getOnMousePressed().handle(press);
        assertFalse(dragService.isDragging());
    }

    @Test
    void testTitleBarCloseReportsTitleBarSource() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        AtomicReference<DockNode> closedNode = new AtomicReference<>();
        AtomicReference<DockCloseSource> closeSource = new AtomicReference<>();
        layoutEngine.setOnNodeCloseRequest((dockNode, source) -> {
            closedNode.set(dockNode);
            closeSource.set(source);
        });

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());

        Button closeButton = nodeView.getHeader().getChildren().stream()
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> !button.getStyleClass().contains(DockThemeStyleClasses.DOCK_NODE_FLOAT_BUTTON))
            .findFirst()
            .orElseThrow();

        closeButton.fire();

        assertEquals(node, closedNode.get());
        assertEquals(DockCloseSource.TITLE_BAR, closeSource.get());
    }

    @Test
    void testTabFloatButtonUsesCssFloatGlyph() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        Node tabHeader = tabPane.getTabs().getFirst().getGraphic();

        Button floatButton = ((HBox) tabHeader).getChildren().stream()
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getStyleClass().contains(DockThemeStyleClasses.DOCK_TAB_FLOAT_BUTTON))
            .findFirst()
            .orElseThrow();

        Node floatGraphic = floatButton.getGraphic();
        assertNotNull(floatGraphic);
        assertTrue(floatGraphic.getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON));
        assertTrue(floatGraphic.getStyleClass().contains(DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT));

        MouseEvent press = createPrimaryPressEvent((HBox) tabHeader, floatButton);
        ((HBox) tabHeader).getOnMousePressed().handle(press);
        assertFalse(dragService.isDragging());
    }

    @Test
    void testTitleFloatButtonFollowsFloatableProperty() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        Button floatButton = nodeView.getHeader().getChildren().stream()
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getStyleClass().contains(DockThemeStyleClasses.DOCK_NODE_FLOAT_BUTTON))
            .findFirst()
            .orElseThrow();

        assertTrue(floatButton.isVisible());
        assertTrue(floatButton.isManaged());

        node.setFloatable(false);

        assertFalse(floatButton.isVisible());
        assertFalse(floatButton.isManaged());

        node.setFloatable(true);

        assertTrue(floatButton.isVisible());
        assertTrue(floatButton.isManaged());
    }

    @Test
    void testTabFloatButtonFollowsFloatableProperty() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        node1.setFloatable(false);

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        Node tabHeader = tabPane.getTabs().getFirst().getGraphic();
        Button floatButton = ((HBox) tabHeader).getChildren().stream()
            .filter(Button.class::isInstance)
            .map(Button.class::cast)
            .filter(button -> button.getStyleClass().contains(DockThemeStyleClasses.DOCK_TAB_FLOAT_BUTTON))
            .findFirst()
            .orElseThrow();

        assertFalse(floatButton.isVisible());
        assertFalse(floatButton.isManaged());
    }

    @Test
    void testHeaderContextMenuHidesFloatWhenNodeNotFloatable() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        node.setFloatable(false);
        dockGraph.setRoot(node);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);

        MenuItem floatItem = headerContextMenu.getItems().stream()
            .filter(item -> "Float".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        invokeContextMenuOnShowing(headerContextMenu);

        assertFalse(floatItem.isVisible());
        assertTrue(floatItem.isDisable());
    }

    @Test
    void testTabContextMenuHidesFloatWhenNodeNotFloatable() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        node1.setFloatable(false);
        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu contextMenu = tabPane.getTabs().getFirst().getContextMenu();
        assertNotNull(contextMenu);
        MenuItem floatItem = contextMenu.getItems().stream()
            .filter(item -> "Float".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        SeparatorMenuItem separator = contextMenu.getItems().stream()
            .filter(SeparatorMenuItem.class::isInstance)
            .map(SeparatorMenuItem.class::cast)
            .findFirst()
            .orElseThrow();

        invokeContextMenuOnShowing(contextMenu);

        assertFalse(floatItem.isVisible());
        assertTrue(floatItem.isDisable());
        assertFalse(separator.isVisible());
    }

    @Test
    void testAlwaysTabbedNodeRendersSingleTabPane() {
        DockNode node = new DockNode(new Label("Test"), "Node");
        node.setAlwaysTabbed(true);
        dockGraph.dock(node, null, DockPosition.CENTER);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        assertEquals(1, tabPane.getTabs().size());
        assertEquals("Node", tabPane.getTabs().getFirst().getText());
    }

    @Test
    void testTogglingAlwaysTabbedUpdatesRenderedViewWithoutRedocking() {
        DockNode root = new DockNode(new Label("Root"), "Root");
        dockGraph.setRoot(root);
        assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());

        root.setAlwaysTabbed(true);

        TabPane rootTabs = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        assertEquals(1, rootTabs.getTabs().size());

        DockNode panel = new DockNode(new Label("Panel"), "Panel");
        dockGraph.undock(root);
        dockGraph.setRoot(root);
        dockGraph.dock(panel, root, DockPosition.RIGHT);
        layoutEngine.buildSceneGraph();

        panel.setAlwaysTabbed(true);

        SplitPane split = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        assertInstanceOf(TabPane.class, split.getItems().getLast());
    }

    @Test
    void testTitleBarModeAutoHidesHeaderInTabPane() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        layoutEngine.setTitleBarMode(DockTitleBarMode.AUTO);

        layoutEngine.buildSceneGraph();
        DockNodeView nodeView = layoutEngine.getDockNodeView(node1);
        assertNotNull(nodeView);
        assertFalse(nodeView.getHeader().isVisible());
        assertFalse(nodeView.getHeader().isManaged());
    }

    @Test
    void testPerNodeTitleBarModeOverridesGlobalMode() {
        DockNode standalone = new DockNode(new Label("Standalone"), "Standalone");
        standalone.setTitleBarMode(DockTitleBarMode.AUTO);
        dockGraph.setRoot(standalone);
        layoutEngine.setTitleBarMode(DockTitleBarMode.NEVER);

        layoutEngine.buildSceneGraph();
        DockNodeView standaloneView = layoutEngine.getDockNodeView(standalone);
        assertNotNull(standaloneView);
        assertTrue(standaloneView.getHeader().isVisible());

        DockNode tabbed = new DockNode(new Label("Tabbed"), "Tabbed");
        tabbed.setTitleBarMode(DockTitleBarMode.ALWAYS);
        DockGraph tabsGraph = new DockGraph();
        DockLayoutEngine tabsLayout = new DockLayoutEngine(tabsGraph, new DockDragService(tabsGraph));
        tabsGraph.dock(tabbed, null, DockPosition.CENTER);
        tabsGraph.dock(new DockNode(new Label("Sibling"), "Sibling"), tabbed, DockPosition.CENTER);
        tabsLayout.setTitleBarMode(DockTitleBarMode.AUTO);

        tabsLayout.buildSceneGraph();
        DockNodeView tabbedView = tabsLayout.getDockNodeView(tabbed);
        assertNotNull(tabbedView);
        assertTrue(tabbedView.getHeader().isVisible());
    }

    @Test
    void testPerNodeTitleBarModeChangeUpdatesVisibleHeader() {
        DockNode node = new DockNode(new Label("Test"), "Node");
        dockGraph.setRoot(node);
        layoutEngine.buildSceneGraph();
        DockNodeView nodeView = layoutEngine.getDockNodeView(node);
        assertNotNull(nodeView);
        assertTrue(nodeView.getHeader().isVisible());

        node.setTitleBarMode(DockTitleBarMode.NEVER);
        assertFalse(nodeView.getHeader().isVisible());
        assertFalse(nodeView.getHeader().isManaged());

        node.setTitleBarMode(null);
        assertTrue(nodeView.getHeader().isVisible());
        assertTrue(nodeView.getHeader().isManaged());
    }

    @Test
    void testBuildSplitPane() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.LEFT);

        Node view = layoutEngine.buildSceneGraph();
        assertNotNull(view);
        assertInstanceOf(SplitPane.class, view);

        SplitPane splitPane = (SplitPane) view;
        assertEquals(2, splitPane.getItems().size());
    }

    @Test
    void modelDividerPositionResizesAnAlreadyLaidOutPanel() {
        interact(() -> {
            DockSplitPane root = new DockSplitPane(Orientation.HORIZONTAL);
            root.addChild(new DockNode(new StackPane(), "Left"));
            root.addChild(new DockNode(new StackPane(), "Right"));
            dockGraph.setRoot(root);
            SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
            Scene scene = createStyledScene(splitPane, 900, 600);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            Node left = splitPane.getItems().getFirst();
            scene.getRoot().layoutBoundsProperty().addListener((obs, oldBounds, newBounds) ->
                root.setDividerPosition(0, 0.25));
            for (double width : new double[]{1200, 1000, 1100}) {
                scene.getRoot().resize(width, 600);
                scene.getRoot().layout();

                assertEquals(width, splitPane.getWidth(), 0.001);
                assertEquals(0.25, splitPane.getDividerPositions()[0], 0.002);
                assertEquals(width * 0.25, left.getLayoutBounds().getWidth(), 6.0);
            }
            splitPane.setDividerPosition(0, 0.6);
            assertEquals(0.6, root.getDividerPositions().getFirst().get(), 0.0001);
        });
    }

    @Test
    void constrainedDividerWritesBackTheRenderedPositionAndRemainsMovable() {
        interact(() -> {
            StackPane content = new StackPane();
            content.setMinWidth(300);
            DockSplitPane root = new DockSplitPane(Orientation.HORIZONTAL);
            root.addChild(new DockNode(content, "Left"));
            root.addChild(new DockNode(new StackPane(), "Right"));
            dockGraph.setRoot(root);
            SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
            Scene scene = createStyledScene(splitPane, 900, 600);
            scene.getRoot().applyCss();
            scene.getRoot().layout();

            var position = root.getDividerPositions().getFirst();
            position.set(0.25);
            root.setDividerPosition(0, 0.25);
            scene.getRoot().layout();

            assertTrue(position.get() >= 300.0 / splitPane.getWidth());
            assertEquals(splitPane.getDividerPositions()[0], position.get(), 0.0001);
            root.setDividerPosition(0, position.get());
            splitPane.setDividerPosition(0, 0.6);
            scene.getRoot().layout();
            assertEquals(0.6, position.get(), 0.002);
        });
    }

    @Test
    void dividerBindingsFollowInsertedAndRemovedPanels() {
        DockSplitPane root = new DockSplitPane(Orientation.VERTICAL);
        DockNode top = new DockNode(new StackPane(), "Top");
        root.addChild(top);
        root.addChild(new DockNode(new StackPane(), "Middle"));
        root.setDividerPosition(0, 0.7);
        dockGraph.setRoot(root);
        SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        SplitPane.Divider original = splitPane.getDividers().getFirst();

        root.addChild(new DockNode(new StackPane(), "Bottom"));
        root.setDividerPosition(1, 0.8);
        assertArrayEquals(new double[]{0.35, 0.8}, splitPane.getDividerPositions(), 0.0001);
        original.setPosition(0.1);
        assertEquals(0.35, root.getDividerPositions().getFirst().get(), 0.0001);

        root.removeChild(top);
        assertArrayEquals(new double[]{0.8}, splitPane.getDividerPositions(), 0.0001);
        splitPane.setDividerPosition(0, 0.6);
        assertEquals(0.6, root.getDividerPositions().getFirst().get(), 0.0001);
    }

    @Test
    void discardedSplitPaneCannotOverwriteTheCurrentDividerPosition() {
        DockSplitPane root = new DockSplitPane(Orientation.HORIZONTAL);
        root.addChild(new DockNode(new StackPane(), "Left"));
        root.addChild(new DockNode(new StackPane(), "Right"));
        dockGraph.setRoot(root);
        SplitPane discarded = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        SplitPane current = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());

        current.setDividerPosition(0, 0.25);
        assertEquals(0.5, discarded.getDividerPositions()[0], 0.0001);
        discarded.setDividerPosition(0, 0.75);
        assertEquals(0.25, root.getDividerPositions().getFirst().get(), 0.0001);
    }

    @Test
    void testHorizontalSplitPaneHasDockStyleAndDividerNode() {
        DockSplitPane root = new DockSplitPane(Orientation.HORIZONTAL);
        root.addChild(new DockNode(new Label("Left"), "Left"));
        root.addChild(new DockNode(new Label("Right"), "Right"));
        dockGraph.setRoot(root);

        SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        Scene scene = createStyledScene(splitPane, 900, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        assertTrue(splitPane.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE));
        assertTrue(countDirectDividerNodes(splitPane) >= 1, "Expected at least one direct divider node");
    }

    @Test
    void testVerticalSplitPaneHasDockStyleAndDividerNode() {
        DockSplitPane root = new DockSplitPane(Orientation.VERTICAL);
        root.addChild(new DockNode(new Label("Top"), "Top"));
        root.addChild(new DockNode(new Label("Bottom"), "Bottom"));
        dockGraph.setRoot(root);

        SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        Scene scene = createStyledScene(splitPane, 900, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        assertTrue(splitPane.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE));
        assertTrue(countDirectDividerNodes(splitPane) >= 1, "Expected at least one direct divider node");
    }

    @Test
    void testVerticalSplitPaneDividerNodesUpdateAfterAddingChild() {
        DockSplitPane root = new DockSplitPane(Orientation.VERTICAL);
        root.addChild(new DockNode(new Label("Top"), "Top"));
        root.addChild(new DockNode(new Label("Middle"), "Middle"));
        dockGraph.setRoot(root);

        SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        Scene scene = createStyledScene(splitPane, 900, 700);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        assertTrue(splitPane.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE));
        assertTrue(countDirectDividerNodes(splitPane) >= 1, "Expected one divider node for two split items");

        root.addChild(new DockNode(new Label("Bottom"), "Bottom"));
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        assertTrue(splitPane.getDividers().size() >= 2, "Expected an additional divider after adding third child");
        assertTrue(countDirectDividerNodes(splitPane) >= 2, "Expected direct divider nodes to match multi-split layout");
    }

    @Test
    void testDividerNodesRemainPresentAfterMovingPropertiesNodeToBottomAcrossFullWidth() {
        DockNode projectNode = new DockNode(new Label("Project"), "Project Explorer");
        DockNode editorNode = new DockNode(new Label("Editor"), "Main.java");
        DockNode propertiesNode = new DockNode(new Label("Properties"), "Properties");
        DockNode consoleNode = new DockNode(new Label("Console"), "Console");
        DockNode tasksNode = new DockNode(new Label("Tasks"), "Tasks");

        dockGraph.setRoot(projectNode);
        dockGraph.dock(editorNode, projectNode, DockPosition.RIGHT);
        dockGraph.dock(propertiesNode, editorNode, DockPosition.RIGHT);
        dockGraph.dock(consoleNode, editorNode, DockPosition.BOTTOM);
        dockGraph.dock(tasksNode, consoleNode, DockPosition.CENTER);

        DockElement initialRoot = dockGraph.getRoot();
        assertNotNull(initialRoot);
        dockGraph.move(propertiesNode, initialRoot, DockPosition.BOTTOM);

        SplitPane rootSplit = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        assertEquals(Orientation.VERTICAL, rootSplit.getOrientation());

        Scene scene = createStyledScene(rootSplit, 1200, 800);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        assertTrue(rootSplit.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE));
        assertTrue(countDirectDividerNodes(rootSplit) >= 1, "Expected root split to expose divider node");

        List<SplitPane> nestedVerticalSplits = rootSplit.lookupAll(".split-pane").stream()
            .filter(SplitPane.class::isInstance)
            .map(SplitPane.class::cast)
            .filter(split -> split != rootSplit && split.getOrientation() == Orientation.VERTICAL)
            .toList();
        nestedVerticalSplits.forEach(split -> {
            assertTrue(split.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE));
            if (split.getItems().size() > 1) {
                assertTrue(countDirectDividerNodes(split) >= 1, "Expected divider nodes for nested multi-item split");
            }
        });
    }

    @Test
    void testAllDockSplitPaneViewsRetainStyleClassAfterDnDRebuild() {
        DockNode projectNode = new DockNode(new Label("Project"), "Project Explorer");
        DockNode editorNode = new DockNode(new Label("Editor"), "Main.java");
        DockNode propertiesNode = new DockNode(new Label("Properties"), "Properties");
        DockNode consoleNode = new DockNode(new Label("Console"), "Console");
        DockNode tasksNode = new DockNode(new Label("Tasks"), "Tasks");

        dockGraph.setRoot(projectNode);
        dockGraph.dock(editorNode, projectNode, DockPosition.RIGHT);
        dockGraph.dock(propertiesNode, editorNode, DockPosition.RIGHT);
        dockGraph.dock(consoleNode, editorNode, DockPosition.BOTTOM);
        dockGraph.dock(tasksNode, consoleNode, DockPosition.CENTER);

        DockElement rootBeforeMove = dockGraph.getRoot();
        assertNotNull(rootBeforeMove);
        dockGraph.move(propertiesNode, rootBeforeMove, DockPosition.BOTTOM);

        SplitPane rootSplit = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        Scene scene = createStyledScene(rootSplit, 1200, 800);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        waitForFxEvents();

        List<SplitPane> splitPanes = collectDockSplitPanes(rootSplit);
        assertFalse(splitPanes.isEmpty(), "Expected at least one split pane in dock layout");
        splitPanes.forEach(splitPane -> assertTrue(
            splitPane.getStyleClass().contains(DockThemeStyleClasses.DOCK_SPLIT_PANE),
            "Expected split pane to contain style class '" + DockThemeStyleClasses.DOCK_SPLIT_PANE + "'"
        ));
    }

    @Test
    void testAddElementZonesHandlesSmallLeafBoundsWithoutClampException() {
        DockNode node = new DockNode(new Label("Test"), "Node");
        List<DockDropZone> zones = new ArrayList<>();
        Bounds tinyBounds = new BoundingBox(0, 0, 43.0, 43.0);

        assertDoesNotThrow(() -> invokeAddElementZones(node, new StackPane(), tinyBounds, 0, zones));
        assertEquals(5, zones.size());
    }

    @Test
    void testSplitPaneContextMenuResetItemAppliesBalancedRatios() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.RIGHT);

        SplitPane splitPane = assertInstanceOf(SplitPane.class, layoutEngine.buildSceneGraph());
        splitPane.setDividerPositions(0.8);

        ContextMenu contextMenu = splitPane.getContextMenu();
        assertNotNull(contextMenu);
        MenuItem resetItem = contextMenu.getItems().stream()
            .filter(item -> "Reset Splitter Ratios".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        resetItem.fire();

        assertEquals(0.5, splitPane.getDividerPositions()[0], 0.0001);
        DockSplitPane model = assertInstanceOf(DockSplitPane.class, dockGraph.getRoot());
        assertEquals(0.5, model.getDividerPositions().get(0).get(), 0.0001);
    }

    @Test
    void testHeaderContextMenuFloatActionUsesCallback() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        AtomicReference<DockNode> floatedNode = new AtomicReference<>();
        layoutEngine.setOnNodeFloatRequest(floatedNode::set);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);

        MenuItem floatItem = headerContextMenu.getItems().stream()
            .filter(item -> "Float".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        assertMenuItemHasIcon(headerContextMenu, "Close", DockThemeStyleClasses.DOCK_CONTROL_ICON_CLOSE);
        assertMenuItemHasIcon(headerContextMenu, "Float", DockThemeStyleClasses.DOCK_CONTROL_ICON_FLOAT);
        floatItem.fire();

        assertEquals(node, floatedNode.get());
    }

    @Test
    void testHeaderContextMenuMoveToSideBarActionUsesCallback() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        AtomicReference<DockNode> pinnedNode = new AtomicReference<>();
        AtomicReference<Side> pinnedSide = new AtomicReference<>();
        layoutEngine.setOnNodePinToSideBarRequest((dockNode, side) -> {
            pinnedNode.set(dockNode);
            pinnedSide.set(side);
        });

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);

        MenuItem moveLeftItem = headerContextMenu.getItems().stream()
            .filter(item -> "Move to Left Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        moveLeftItem.fire();

        assertEquals(node, pinnedNode.get());
        assertEquals(Side.LEFT, pinnedSide.get());
    }

    @Test
    void testHeaderContextMenuDisablesSideBarMoveActionsWhenLocked() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);
        layoutEngine.setOnNodePinToSideBarRequest((dockNode, side) -> {});
        dockGraph.setLocked(true);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);

        MenuItem moveLeftItem = headerContextMenu.getItems().stream()
            .filter(item -> "Move to Left Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        MenuItem moveRightItem = headerContextMenu.getItems().stream()
            .filter(item -> "Move to Right Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        invokeContextMenuOnShowing(headerContextMenu);

        assertTrue(moveLeftItem.isDisable());
        assertTrue(moveRightItem.isDisable());
    }

    @Test
    void testHeaderAndTabContextMenusHideSideBarMoveActionsWhenNoCallbackIsConfigured() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);
        layoutEngine.setOnNodePinToSideBarRequest(null);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu tabContextMenu = tabPane.getTabs().getFirst().getContextMenu();
        assertNotNull(tabContextMenu);
        MenuItem tabMoveLeftItem = tabContextMenu.getItems().stream()
            .filter(item -> "Move to Left Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        MenuItem tabMoveRightItem = tabContextMenu.getItems().stream()
            .filter(item -> "Move to Right Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        invokeContextMenuOnShowing(tabContextMenu);

        assertFalse(tabMoveLeftItem.isVisible());
        assertFalse(tabMoveRightItem.isVisible());
        assertTrue(tabMoveLeftItem.isDisable());
        assertTrue(tabMoveRightItem.isDisable());

        DockNodeView nodeView = layoutEngine.getDockNodeView(node1);
        assertNotNull(nodeView);
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);
        MenuItem headerMoveLeftItem = headerContextMenu.getItems().stream()
            .filter(item -> "Move to Left Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        MenuItem headerMoveRightItem = headerContextMenu.getItems().stream()
            .filter(item -> "Move to Right Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        invokeContextMenuOnShowing(headerContextMenu);

        assertFalse(headerMoveLeftItem.isVisible());
        assertFalse(headerMoveRightItem.isVisible());
        assertTrue(headerMoveLeftItem.isDisable());
        assertTrue(headerMoveRightItem.isDisable());
    }

    @Test
    void testHeaderContextMenuHidesFloatWhenPredicateBlocksNode() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);
        layoutEngine.setCanFloatNodePredicate(ignored -> false);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        ContextMenu headerContextMenu = nodeView.getHeaderContextMenu();
        assertNotNull(headerContextMenu);

        MenuItem floatItem = headerContextMenu.getItems().stream()
            .filter(item -> "Float".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        invokeContextMenuOnShowing(headerContextMenu);

        assertFalse(floatItem.isVisible());
        assertTrue(floatItem.isDisable());
    }

    @Test
    void testHeaderPrimaryPressHidesVisibleContextMenu() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        dockGraph.setRoot(node);

        DockNodeView nodeView = assertInstanceOf(DockNodeView.class, layoutEngine.buildSceneGraph());
        TrackingContextMenu contextMenu = new TrackingContextMenu();
        nodeView.setHeaderContextMenu(contextMenu);

        MouseEvent pressEvent = createPrimaryPressEvent(nodeView.getHeader(), nodeView.getHeader());
        nodeView.getHeader().getOnMousePressed().handle(pressEvent);

        assertTrue(contextMenu.isHideCalled());
    }

    @Test
    void testTabContextMenuHidesFloatWhenPredicateBlocksNode() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);
        layoutEngine.setCanFloatNodePredicate(ignored -> false);

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu contextMenu = tabPane.getTabs().getFirst().getContextMenu();
        assertNotNull(contextMenu);
        MenuItem floatItem = contextMenu.getItems().stream()
            .filter(item -> "Float".equals(item.getText()))
            .findFirst()
            .orElseThrow();
        SeparatorMenuItem separator = contextMenu.getItems().stream()
            .filter(SeparatorMenuItem.class::isInstance)
            .map(SeparatorMenuItem.class::cast)
            .findFirst()
            .orElseThrow();

        invokeContextMenuOnShowing(contextMenu);

        assertFalse(floatItem.isVisible());
        assertTrue(floatItem.isDisable());
        assertFalse(separator.isVisible());
    }

    @Test
    void testTabContextMenuMoveToSideBarActionUsesCallback() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");
        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        AtomicReference<DockNode> pinnedNode = new AtomicReference<>();
        AtomicReference<Side> pinnedSide = new AtomicReference<>();
        layoutEngine.setOnNodePinToSideBarRequest((dockNode, side) -> {
            pinnedNode.set(dockNode);
            pinnedSide.set(side);
        });

        TabPane tabPane = assertInstanceOf(TabPane.class, layoutEngine.buildSceneGraph());
        ContextMenu contextMenu = tabPane.getTabs().getFirst().getContextMenu();
        assertNotNull(contextMenu);
        MenuItem moveRightItem = contextMenu.getItems().stream()
            .filter(item -> "Move to Right Sidebar".equals(item.getText()))
            .findFirst()
            .orElseThrow();

        moveRightItem.fire();

        assertEquals(node1, pinnedNode.get());
        assertEquals(Side.RIGHT, pinnedSide.get());
    }

    @Test
    void testSingleChildSplitRootIsOptimizedToNodeView() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        DockSplitPane split = new DockSplitPane(Orientation.HORIZONTAL);
        split.addChild(node);
        dockGraph.setRoot(split);

        Node view = layoutEngine.buildSceneGraph();
        assertInstanceOf(DockNodeView.class, view);
    }

    @Test
    void testSingleChildTabRootIsOptimizedToNodeView() {
        DockNode node = new DockNode(new Label("Test"), "Node 1");
        DockTabPane tabPane = new DockTabPane();
        tabPane.addChild(node);
        dockGraph.setRoot(tabPane);

        Node view = layoutEngine.buildSceneGraph();
        assertInstanceOf(DockNodeView.class, view);
    }

    @Test
    void testEmptyContainerRootFallsBackToEmptyLayout() {
        DockSplitPane split = new DockSplitPane(Orientation.VERTICAL);
        dockGraph.setRoot(split);

        Node view = layoutEngine.buildSceneGraph();
        assertInstanceOf(StackPane.class, view);
    }

    @Test
    void testTabChangesDisposeReplacedAndRemovedViewsWithoutFullRebuild() {
        DockTabPane tabs = new DockTabPane();
        DockNode stable = new DockNode(new Label("Stable"), "Stable");
        tabs.addChild(stable);
        tabs.addChild(new DockNode(new Label("Second"), "Second"));
        dockGraph.setRoot(tabs);
        layoutEngine.buildSceneGraph();
        for (int i = 0; i < 20; i++) {
            DockNodeView old = layoutEngine.getDockNodeView(stable);
            DockNode added = new DockNode(new Label("Extra"), "Extra");
            tabs.addChild(added);
            assertNotSame(old, layoutEngine.getDockNodeView(stable));
            assertNull(old.getHeader().getOnMousePressed());
            DockNodeView removed = layoutEngine.getDockNodeView(added);
            tabs.removeChild(added);
            assertNull(layoutEngine.getDockNodeView(added));
            assertNull(removed.getHeader().getOnMousePressed());
            assertEquals(3, getViewCache().size());
        }
    }

    @Test
    void testSplitRemovalDisposesNestedViewsWithoutFullRebuild() {
        DockSplitPane split = new DockSplitPane(Orientation.HORIZONTAL);
        DockTabPane tabs = new DockTabPane();
        DockNode node = new DockNode(new Label("Nested"), "Nested");
        tabs.addChild(node);
        split.addChild(tabs);
        split.addChild(new DockNode(new Label("Other"), "Other"));
        split.addChild(new DockNode(new Label("Third"), "Third"));
        dockGraph.setRoot(split);
        layoutEngine.buildSceneGraph();
        DockNodeView removed = layoutEngine.getDockNodeView(node);
        split.removeChild(tabs);
        assertNull(layoutEngine.getViewForElement(tabs));
        assertNull(layoutEngine.getDockNodeView(node));
        assertNull(removed.getHeader().getOnMousePressed());
        tabs.addChild(new DockNode(new Label("Detached"), "Detached"));
        assertEquals(3, getViewCache().size());
    }

    @Test
    void testClearCache() {
        DockNode node = new DockNode(new Label("Test"), "Test Node");
        dockGraph.setRoot(node);

        layoutEngine.buildSceneGraph();
        assertNotNull(layoutEngine.getDockNodeView(node));

        // clearCache should remove cached views
        layoutEngine.clearCache();
        assertNull(layoutEngine.getDockNodeView(node));

        // Rebuild repopulates the cache
        layoutEngine.buildSceneGraph();
        assertNotNull(layoutEngine.getDockNodeView(node));

        // Remove node from graph
        dockGraph.undock(node);
        layoutEngine.clearCache();

        // Now the view should be removed since node is no longer in graph
        assertNull(layoutEngine.getDockNodeView(node));
    }

    @Test
    void testRebuildAfterChange() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);

        Node view1 = layoutEngine.buildSceneGraph();
        assertInstanceOf(DockNodeView.class, view1);

        dockGraph.dock(node2, node1, DockPosition.CENTER);

        Node view2 = layoutEngine.buildSceneGraph();
        assertInstanceOf(TabPane.class, view2);
    }

    /**
     * Memory cleanup test: repeated rebuilds must not grow the internal view cache.
     * Ensures cache size remains bounded to the current graph size.
     */
    @Test
    void testViewCacheDoesNotGrowAcrossRepeatedRebuilds() {
        DockNode node1 = new DockNode(new Label("A"), "A");
        DockNode node2 = new DockNode(new Label("B"), "B");
        DockNode node3 = new DockNode(new Label("C"), "C");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.RIGHT);
        dockGraph.dock(node3, node2, DockPosition.BOTTOM);

        int expectedElementCount = countElements(dockGraph.getRoot());
        assertTrue(expectedElementCount > 0);

        for (int i = 0; i < 120; i++) {
            layoutEngine.buildSceneGraph();
            assertEquals(expectedElementCount, getViewCache().size());
        }
    }

    /**
     * Memory cleanup test: views for removed nodes must be cleared from cache after rebuild.
     * This prevents stale references after undock operations.
     */
    @Test
    void testUndockedNodeViewIsRemovedFromCacheAfterRebuild() {
        DockNode node1 = new DockNode(new Label("A"), "A");
        DockNode node2 = new DockNode(new Label("B"), "B");
        DockNode node3 = new DockNode(new Label("C"), "C");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.RIGHT);
        dockGraph.dock(node3, node2, DockPosition.CENTER);

        layoutEngine.buildSceneGraph();
        assertNotNull(layoutEngine.getDockNodeView(node2));

        dockGraph.undock(node2);
        layoutEngine.buildSceneGraph();

        assertNull(layoutEngine.getDockNodeView(node2));
        assertEquals(countElements(dockGraph.getRoot()), getViewCache().size());
    }

    /**
     * Memory cleanup stress test on a large layout: cache must stay bounded across rebuilds
     * and detach/attach cycles.
     * Uses 50+ nodes to match roadmap cleanup goals for larger layouts.
     */
    @Test
    void testLargeLayoutCacheCleanupDuringDetachAttachCycles() {
        List<DockNode> nodes = buildLargeLayout(55);
        DockNode transientNode = nodes.getLast();
        int expectedElementCount = countElements(dockGraph.getRoot());

        for (int i = 0; i < 40; i++) {
            layoutEngine.buildSceneGraph();
            assertEquals(expectedElementCount, getViewCache().size());

            if (i > 0 && i % 10 == 0) {
                dockGraph.undock(transientNode);
                layoutEngine.buildSceneGraph();
                assertNull(layoutEngine.getDockNodeView(transientNode));
                assertEquals(countElements(dockGraph.getRoot()), getViewCache().size());

                dockGraph.dock(transientNode, dockGraph.getRoot(), DockPosition.RIGHT);
                expectedElementCount = countElements(dockGraph.getRoot());
                layoutEngine.buildSceneGraph();
                assertNotNull(layoutEngine.getDockNodeView(transientNode));
                assertEquals(expectedElementCount, getViewCache().size());
            }
        }
    }
    private List<Node> getDirectDividerNodes(SplitPane splitPane) {
        return splitPane.getChildrenUnmodifiable().stream()
            .filter(child -> child.getStyleClass().contains("split-pane-divider"))
            .toList();
    }

    private int countDirectDividerNodes(SplitPane splitPane) {
        return getDirectDividerNodes(splitPane).size();
    }

    private Scene createStyledScene(Node contentNode, double width, double height) {
        Scene scene = new Scene(new StackPane(contentNode), width, height);
        String stylesheetUrl = Objects.requireNonNull(
            DockLayoutEngineTest.class.getResource("/snapfx.css"),
            "Expected snapfx.css test resource to be available"
        ).toExternalForm();
        scene.getStylesheets().add(stylesheetUrl);
        return scene;
    }

    private List<SplitPane> collectDockSplitPanes(SplitPane rootSplit) {
        return Stream.concat(
                Stream.of(rootSplit),
                rootSplit.lookupAll(".split-pane").stream()
                    .filter(SplitPane.class::isInstance)
                    .map(SplitPane.class::cast)
            )
            .distinct()
            .toList();
    }
    private void waitForFxEvents() {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for JavaFX events");
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            fail("Interrupted while waiting for JavaFX events", interruptedException);
        }
    }
    private List<DockNode> buildLargeLayout(int nodeCount) {
        List<DockNode> nodes = new ArrayList<>(nodeCount);
        DockPosition[] positions = {
            DockPosition.RIGHT,
            DockPosition.BOTTOM,
            DockPosition.CENTER,
            DockPosition.LEFT,
            DockPosition.TOP
        };

        for (int i = 0; i < nodeCount; i++) {
            DockNode node = new DockNode(new Label("Node" + i), "Node " + i);
            if (nodes.isEmpty()) {
                dockGraph.dock(node, null, DockPosition.CENTER);
            } else {
                DockNode target = nodes.get((i * 13 + 7) % nodes.size());
                dockGraph.dock(node, target, positions[i % positions.length]);
            }
            nodes.add(node);
        }

        return nodes;
    }

    private int countElements(DockElement element) {
        if (element == null) {
            return 0;
        }
        if (element instanceof DockContainer container) {
            int count = 1;
            for (DockElement child : container.getChildren()) {
                count += countElements(child);
            }
            return count;
        }
        return 1;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Node> getViewCache() {
        try {
            Field field = DockLayoutEngine.class.getDeclaredField("viewCache");
            field.setAccessible(true);
            return (Map<String, Node>) field.get(layoutEngine);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Unable to inspect DockLayoutEngine view cache", e);
        }
    }

    private void invokeContextMenuOnShowing(ContextMenu contextMenu) {
        if (contextMenu.getOnShowing() != null) {
            contextMenu.getOnShowing().handle(null);
        }
    }

    private void assertPanelMenuIcons(ContextMenu menu) {
        assertMenuItemHasIcon(menu, "Maximize", DockThemeStyleClasses.DOCK_CONTROL_ICON_MAXIMIZE);
        assertMenuItemHasIcon(menu, "Move to Left Sidebar", "dock-control-icon-sidebar-left");
        assertMenuItemHasIcon(menu, "Move to Right Sidebar", "dock-control-icon-sidebar-right");
    }

    private void assertMenuItemHasIcon(ContextMenu contextMenu, String itemText, String iconClass) {
        MenuItem menuItem = contextMenu.getItems().stream()
            .filter(item -> itemText.equals(item.getText()))
            .findFirst()
            .orElseThrow();
        Node graphic = menuItem.getGraphic();
        assertNotNull(graphic, () -> "Missing graphic for menu item: " + itemText);
        assertTrue(graphic.getStyleClass().contains(iconClass),
            () -> "Menu item '" + itemText + "' missing icon class: " + iconClass);
    }

    private MouseEvent createPrimaryPressEvent(Node source, Node target) {
        return new MouseEvent(
            source,
            target,
            MouseEvent.MOUSE_PRESSED,
            0,
            0,
            0,
            0,
            MouseButton.PRIMARY,
            1,
            false,
            false,
            false,
            false,
            true,
            false,
            false,
            true,
            false,
            false,
            new PickResult(target, 0, 0)
        );
    }

    private void invokeAddElementZones(
        DockElement element,
        Node view,
        Bounds bounds,
        int depth,
        List<DockDropZone> zones
    ) {
        try {
            Method method = DockLayoutEngine.class.getDeclaredMethod(
                "addElementZones",
                DockElement.class,
                Node.class,
                Bounds.class,
                int.class,
                List.class
            );
            method.setAccessible(true);
            method.invoke(layoutEngine, element, view, bounds, depth, zones);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Unable to invoke DockLayoutEngine.addElementZones", e);
        }
    }

    private static final class TrackingContextMenu extends ContextMenu {
        private boolean hideCalled;

        @Override
        public void hide() {
            hideCalled = true;
        }

        boolean isHideCalled() {
            return hideCalled;
        }
    }
}
