package org.snapfx;

import org.snapfx.close.DockCloseBehavior;
import org.snapfx.close.DockCloseDecision;
import org.snapfx.close.DockCloseResult;
import org.snapfx.close.DockCloseSource;
import org.snapfx.dnd.DockDragService;
import org.snapfx.floating.DockFloatingPinButtonMode;
import org.snapfx.floating.DockFloatingPinChangeEvent;
import org.snapfx.floating.DockFloatingPinLockedBehavior;
import org.snapfx.floating.DockFloatingPinSource;
import org.snapfx.floating.DockFloatingSnapTarget;
import org.snapfx.floating.DockFloatingWindow;
import org.snapfx.localization.DockLocalizationProvider;
import org.snapfx.model.DockContainer;
import org.snapfx.model.DockElement;
import org.snapfx.model.DockGraph;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPosition;
import org.snapfx.model.DockSplitPane;
import org.snapfx.model.DockTabPane;
import org.snapfx.persistence.DockLayoutLoadException;
import org.snapfx.sidebar.DockSideBarMode;
import org.snapfx.shortcuts.DockShortcutAction;
import org.snapfx.theme.DockThemeStyleClasses;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.event.Event;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import org.snapfx.model.DockPanelAction;
import org.snapfx.view.DockCloseButtonMode;
import org.snapfx.view.DockFloatButtonMode;
import org.snapfx.view.DockMaximizeButtonMode;
import javafx.geometry.Bounds;
import javafx.css.PseudoClass;
import javafx.geometry.Orientation;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import org.snapfx.dnd.DockDropVisualizationMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TabPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Tests for SnapFX main API functionality.
 * Focus on hide/restore functionality and close request handling.
 */
class SnapFXTest {
    private SnapFX snapFX;

    @BeforeAll
    static void initJavaFX() {
        // Initialize JavaFX for headless tests
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // JavaFX is already running
        }
        Platform.setImplicitExit(false);
    }

    @BeforeEach
    void setUp() {
        snapFX = new SnapFX();
    }

    @Test
    void testDefaultShortcutBindingsAreConfigured() {
        assertEquals(
            new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN),
            snapFX.getShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE)
        );
        assertEquals(
            new KeyCodeCombination(KeyCode.TAB, KeyCombination.SHORTCUT_DOWN),
            snapFX.getShortcut(DockShortcutAction.NEXT_TAB)
        );
        assertEquals(
            new KeyCodeCombination(KeyCode.TAB, KeyCombination.SHORTCUT_DOWN, KeyCombination.SHIFT_DOWN),
            snapFX.getShortcut(DockShortcutAction.PREVIOUS_TAB)
        );
        assertEquals(
            new KeyCodeCombination(KeyCode.ESCAPE),
            snapFX.getShortcut(DockShortcutAction.CANCEL_DRAG)
        );
        assertEquals(
            new KeyCodeCombination(KeyCode.P, KeyCombination.SHORTCUT_DOWN, KeyCombination.SHIFT_DOWN),
            snapFX.getShortcut(DockShortcutAction.TOGGLE_ACTIVE_FLOATING_ALWAYS_ON_TOP)
        );
    }

    @Test
    void testSideBarModeDefaultsToAutoAndNullFallsBackToAuto() {
        assertEquals(DockSideBarMode.AUTO, snapFX.getSideBarMode());

        snapFX.setSideBarMode(DockSideBarMode.ALWAYS);
        assertEquals(DockSideBarMode.ALWAYS, snapFX.getSideBarMode());

        snapFX.setSideBarMode(null);
        assertEquals(DockSideBarMode.AUTO, snapFX.getSideBarMode());
    }

    @Test
    void testSideBarModeAlwaysRendersEmptySideBarStrips() {
        snapFX.setSideBarMode(DockSideBarMode.ALWAYS);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        assertNotNull(findSideBarStrip(scene.getRoot(), Side.LEFT));
        assertNotNull(findSideBarStrip(scene.getRoot(), Side.RIGHT));
    }

    @Test
    void testSideBarModeNeverHidesRenderedSideBarsWhilePreservingPinnedState() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        assertTrue(snapFX.isPinnedToSideBar(tool));

        snapFX.setSideBarMode(DockSideBarMode.NEVER);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        assertNull(findSideBarStrip(scene.getRoot(), Side.LEFT));
        assertNull(findSideBarStrip(scene.getRoot(), Side.RIGHT));
        assertNull(findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED));
        assertTrue(snapFX.isPinnedToSideBar(tool), "Mode NEVER should hide sidebars without losing pinned model state");
    }

    @Test
    void testSetShortcutRemovesDuplicateBindingFromPreviousAction() {
        KeyCodeCombination ctrlW = new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN);

        snapFX.setShortcut(DockShortcutAction.NEXT_TAB, ctrlW);

        assertNull(snapFX.getShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE));
        assertEquals(ctrlW, snapFX.getShortcut(DockShortcutAction.NEXT_TAB));
    }

    @Test
    void testResetShortcutsToDefaultsRestoresRemovedBinding() {
        snapFX.clearShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE);
        assertNull(snapFX.getShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE));

        snapFX.resetShortcutsToDefaults();

        assertEquals(
            new KeyCodeCombination(KeyCode.W, KeyCombination.SHORTCUT_DOWN),
            snapFX.getShortcut(DockShortcutAction.CLOSE_ACTIVE_NODE)
        );
    }

    @Test
    void testFacadeKeepsLiveServicesPrivate() {
        assertThrows(NoSuchMethodException.class, () -> SnapFX.class.getMethod("getDragService"));
        assertThrows(NoSuchMethodException.class, () -> SnapFX.class.getMethod("getLayoutEngine"));
    }

    @Test
    void testPermanentRemovalDropsPlacementHistoryAfterRepeatedFloating() throws ReflectiveOperationException {
        DockNode anchor = snapFX.dock(new Label("Anchor"), "Anchor");
        for (int i = 0; i < 30; i++) {
            DockNode panel = snapFX.dock(new Label("Panel"), "Panel", anchor, DockPosition.RIGHT);
            snapFX.floatNode(panel);
            snapFX.remove(panel);
        }
        assertTrue(placementHistory().isEmpty());
        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testPlacementHistorySurvivesFailedLoadButNotReplacement() throws Exception {
        DockNode anchor = snapFX.dock(new Label("Anchor"), "Anchor");
        DockNode panel = snapFX.dock(new Label("Panel"), "Panel", anchor, DockPosition.RIGHT);
        snapFX.floatNode(panel);
        assertThrows(DockLayoutLoadException.class, () -> snapFX.loadLayout("{ invalid"));
        assertTrue(placementHistory().containsKey(panel));
        snapFX.loadLayout("{}");
        assertTrue(placementHistory().isEmpty());
    }

    private Map<?, ?> placementHistory() throws ReflectiveOperationException {
        Field field = SnapFX.class.getDeclaredField("dockPlacementMemory");
        field.setAccessible(true);
        return (Map<?, ?>) field.get(snapFX);
    }

    @Test
    void testHiddenNodesAreLiveAndReadOnly() {
        var hidden = snapFX.getHiddenNodes();
        DockNode node = snapFX.dock(new Label("Panel"), "Panel");
        snapFX.hide(node);
        assertTrue(hidden.contains(node));
        assertThrows(UnsupportedOperationException.class, hidden::clear);
        snapFX.restore(node);
        assertTrue(hidden.isEmpty());
        snapFX.hide(node);
        snapFX.remove(node);
        assertTrue(hidden.isEmpty());
    }

    @Test
    void panelShortcutsRespectPermissionsAndRestoreTheVisiblePanel() {
        runOnFxThreadAndWait(() -> {
            DockNode editor = snapFX.dock(new Label("Editor"), "Editor");
            snapFX.dock(new Label("Log"), "Log", editor, DockPosition.BOTTOM);
            snapFX.buildLayout();
            editor.setMinimizable(false);
            editor.setMaximizable(false);
            assertFalse(snapFX.executeShortcutAction(DockShortcutAction.MINIMIZE_ACTIVE_NODE, editor.getContent()));
            assertFalse(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_MAXIMIZED, editor.getContent()));
            editor.setMaximizable(true);
            assertTrue(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_MAXIMIZED, editor.getContent()));
            assertSame(editor, snapFX.getDockGraph().maximizedElementProperty().get());
            assertTrue(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_MAXIMIZED, editor.getContent()));
            editor.setMinimizable(true);
            assertTrue(snapFX.executeShortcutAction(DockShortcutAction.MINIMIZE_ACTIVE_NODE, editor.getContent()));
            assertTrue(snapFX.isPinnedToSideBar(editor));
        });
    }

    @Test
    void testShortcutActionCloseActiveNodeUsesSelectedTab() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = buildRootTabPane(snapFX);
        tabPane.getSelectionModel().select(0);

        assertTrue(snapFX.executeShortcutAction(DockShortcutAction.CLOSE_ACTIVE_NODE, tabPane));
        assertTrue(snapFX.getHiddenNodes().contains(node1));
        assertFalse(snapFX.getHiddenNodes().contains(node2));
    }

    @Test
    void testShortcutActionCyclesTabsForwardAndBackward() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.CENTER);

        TabPane tabPane = buildRootTabPane(snapFX);
        tabPane.getSelectionModel().select(0);

        assertTrue(snapFX.executeShortcutAction(DockShortcutAction.NEXT_TAB, tabPane));
        assertEquals(1, tabPane.getSelectionModel().getSelectedIndex());

        assertTrue(snapFX.executeShortcutAction(DockShortcutAction.PREVIOUS_TAB, tabPane));
        assertEquals(0, tabPane.getSelectionModel().getSelectedIndex());
    }

    @Test
    void testShortcutKeyEventUsesCustomBinding() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.CENTER);
        snapFX.setShortcut(
            DockShortcutAction.CLOSE_ACTIVE_NODE,
            new KeyCodeCombination(KeyCode.Q, KeyCombination.SHORTCUT_DOWN)
        );

        Scene scene = new Scene(snapFX.buildLayout(), 640, 480);

        KeyEvent ctrlW = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.W, false, true, false, false);
        Event.fireEvent(scene, ctrlW);
        assertTrue(snapFX.getHiddenNodes().isEmpty());

        KeyEvent ctrlQ = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.Q, false, true, false, false);
        Event.fireEvent(scene, ctrlQ);
        assertEquals(1, snapFX.getHiddenNodes().size());
    }

    @Test
    void testShortcutActionToggleActiveFloatingAlwaysOnTop() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);
        assertTrue(floatingWindow.isAlwaysOnTop());

        assertTrue(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_FLOATING_ALWAYS_ON_TOP, null));
        assertFalse(floatingWindow.isAlwaysOnTop());

        assertTrue(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_FLOATING_ALWAYS_ON_TOP, null));
        assertTrue(floatingWindow.isAlwaysOnTop());
    }

    @Test
    void testShortcutActionToggleActiveFloatingAlwaysOnTopReturnsFalseWhenNoWindowExists() {
        assertFalse(snapFX.executeShortcutAction(DockShortcutAction.TOGGLE_ACTIVE_FLOATING_ALWAYS_ON_TOP, null));
    }

    @Test
    void testShortcutKeyEventToggleActiveFloatingAlwaysOnTopUsesDefaultBinding() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);
        assertTrue(floatingWindow.isAlwaysOnTop());

        Scene scene = new Scene(snapFX.buildLayout(), 640, 480);
        KeyEvent ctrlShiftP = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.P, true, true, false, false);
        Event.fireEvent(scene, ctrlShiftP);

        assertFalse(floatingWindow.isAlwaysOnTop());
    }

    @Test
    void testDefaultThemeStylesheetResourcePath() {
        assertEquals("/snapfx.css", SnapFX.getDefaultThemeStylesheetResourcePath());
    }

    @Test
    void testDefaultThemeName() {
        assertEquals("Light", SnapFX.getDefaultThemeName());
    }

    @Test
    void testAvailableThemeStylesheetsExposeStableNamedMapAndList() {
        Map<String, String> stylesheets = SnapFX.getAvailableThemeStylesheets();

        assertEquals(List.of("Light", "Dark"), List.copyOf(stylesheets.keySet()));
        assertEquals(List.of("Light", "Dark"), SnapFX.getAvailableThemeNames());
        assertEquals("/snapfx.css", stylesheets.get("Light"));
        assertEquals("/snapfx-dark.css", stylesheets.get("Dark"));
    }

    @Test
    void testAvailableThemeStylesheetsMapIsUnmodifiable() {
        Map<String, String> stylesheets = SnapFX.getAvailableThemeStylesheets();

        assertThrows(UnsupportedOperationException.class, () -> stylesheets.put("Custom", "/custom.css"));
    }

    @Test
    void testUserAgentThemeModeDefaultsToAutoAndNullFallsBackToAuto() {
        assertEquals(DockUserAgentThemeMode.AUTO, snapFX.getUserAgentThemeMode());

        snapFX.setUserAgentThemeMode(DockUserAgentThemeMode.MODENA);
        assertEquals(DockUserAgentThemeMode.MODENA, snapFX.getUserAgentThemeMode());

        snapFX.setUserAgentThemeMode(null);
        assertEquals(DockUserAgentThemeMode.AUTO, snapFX.getUserAgentThemeMode());
    }

    @Test
    void restoreReturnsFocusToTheOriginalControlAndKeepsTheSavedLayout() {
        var scene = new AtomicReference<Scene>();
        var editor = new AtomicReference<DockNode>();
        var previous = new AtomicReference<Button>();
        var layout = new AtomicReference<String>();
        runOnFxThreadAndWait(() -> {
            previous.set(new Button("Search"));
            editor.set(snapFX.dock(new Button("Save"), "Editor"));
            snapFX.dock(previous.get(), "Tools", editor.get(), DockPosition.LEFT);
            scene.set(new Scene(snapFX.buildLayout(), 800, 600));
            scene.get().getRoot().applyCss();
            scene.get().getRoot().layout();
            previous.get().requestFocus();
            assertSame(previous.get(), scene.get().getFocusOwner());
            layout.set(snapFX.saveLayout());
            assertTrue(snapFX.getDockGraph().toggleMaximize(editor.get()));
        });
        runOnFxThreadAndWait(() -> {
            assertNull(previous.get().getScene());
            assertEquals(layout.get(), snapFX.saveLayout());
            assertTrue(snapFX.getDockGraph().toggleMaximize(editor.get()));
        });
        runOnFxThreadAndWait(() -> assertSame(previous.get(), scene.get().getFocusOwner()));
    }

    @Test
    void buttonPlacementAppliesToNewAndExistingFloatingLayouts() {
        var host = new AtomicReference<DockFloatingWindow>();
        var editor = new AtomicReference<DockNode>();
        runOnFxThreadAndWait(() -> {
            Stage stage = new Stage();
            stage.setScene(new Scene(snapFX.buildLayout()));
            snapFX.initialize(stage);
            assertEquals(DockMaximizeButtonMode.AUTO, snapFX.getMaximizeButtonMode());
            snapFX.setMaximizeButtonMode(DockMaximizeButtonMode.NEVER);
            snapFX.setCloseButtonMode(DockCloseButtonMode.NEVER);
            snapFX.setFloatButtonMode(DockFloatButtonMode.TAB_ONLY);
            editor.set(snapFX.dock(new Label("Editor"), "Editor"));
            host.set(snapFX.floatNode(editor.get()));
            host.get().dockNode(new DockNode(new Label(), "Log"), editor.get(), DockPosition.BOTTOM, null);
        });
        runOnFxThreadAndWait(() -> {
            try {
                var view = host.get().getDockNodeView(editor.get());
                assertFalse(view.isCloseButtonVisible());
                assertFalse(view.isFloatButtonVisible());
                snapFX.setCloseButtonMode(DockCloseButtonMode.AUTO);
                snapFX.setFloatButtonMode(DockFloatButtonMode.AUTO);
                assertTrue(view.isCloseButtonVisible());
                assertTrue(view.isFloatButtonVisible());
                editor.get().setFloatable(false);
                assertFalse(view.isFloatButtonVisible());
                var header = view.getHeader();
                Button button = (Button) header.lookup(".dock-node-maximize-button");
                assertFalse(button.isManaged());
                snapFX.setMaximizeButtonMode(DockMaximizeButtonMode.AUTO);
                assertTrue(button.isVisible());
                button.fire();
                assertSame(editor.get(), host.get().getDockGraph().maximizedElementProperty().get());
                assertNull(snapFX.getDockGraph().maximizedElementProperty().get());
            } finally {
                snapFX.closeFloatingWindows(false);
            }
        });
    }

    @Test
    void panelCommandFollowsToolToSidebarAndFloatingHeader() {
        runOnFxThreadAndWait(() -> {
            DockNode tool = snapFX.dock(new Label("Tool"), "Tool");
            var invoked = new AtomicReference<DockNode>();
            tool.getPanelActions().add(new DockPanelAction(new SimpleStringProperty("Inspect"),
                new SimpleBooleanProperty(), DockPanelAction.Placement.BOTH, invoked::set));
            snapFX.pinToSideBar(tool, Side.LEFT);
            Scene scene = new Scene(snapFX.buildLayout());
            Stage stage = new Stage();
            stage.setScene(scene);
            snapFX.initialize(stage);
            Button icon = findSideBarIconButtons(findSideBarStrip(scene.getRoot(), Side.LEFT)).getFirst();
            icon.getContextMenu().getItems().getLast().fire();
            assertSame(tool, invoked.get());
            snapFX.restoreFromSideBar(tool);
            invoked.set(null);
            DockFloatingWindow window = snapFX.floatNode(tool);
            try {
                Button button = (Button) window.getDockNodeView(tool).getHeader().lookup(".dock-panel-actions .button");
                button.fire();
                assertSame(tool, invoked.get());
            } finally {
                snapFX.closeFloatingWindows(false);
            }
        });
    }

    @Test
    void testSharedStageDoesNotRetainDetachedFramework() throws InterruptedException {
        var stage = new AtomicReference<Stage>();
        var detached = new AtomicReference<WeakReference<SnapFX>>();
        runOnFxThreadAndWait(() -> {
            Stage owner = new Stage();
            stage.set(owner);
            StackPane host = new StackPane();
            owner.setScene(new Scene(host));
            SnapFX embedded = new SnapFX();
            embedded.dock(new Label("Panel"), "Panel");
            host.getChildren().add(embedded.buildLayout());
            embedded.initialize(owner);
            detached.set(new WeakReference<>(embedded));
            host.getChildren().clear();
            // An unshown JavaFX parent keeps removed children until a rendering pulse.
            // Keep the stage alive but discard the host so only stage ownership is tested.
            owner.setScene(new Scene(new StackPane()));
        });
        var control = new WeakReference<>(new Object());
        for (int attempt = 0; attempt < 10 && !detached.get().refersTo(null); attempt++) {
            runOnFxThreadAndWait(() -> {}); // Drain pending layout work before probing reachability.
            System.gc();
            Thread.sleep(50);
        }
        Reference.reachabilityFence(stage.get());
        assumeTrue(control.refersTo(null), "No collection observed");
        assertTrue(detached.get().refersTo(null), "Stage retained a detached SnapFX instance");
    }

    @Test
    void testThemeListenerFollowsReinitialization() {
        runOnFxThreadAndWait(() -> {
            Stage original = new Stage();
            Stage current = new Stage();
            SnapFX framework = new SnapFX();
            framework.initialize(original);
            framework.initialize(current);
            original.setScene(new Scene(new StackPane()));
            current.setScene(new Scene(new StackPane()));
            String theme = SnapFX.class.getResource(SnapFX.getDefaultThemeStylesheetResourcePath()).toExternalForm();
            assertFalse(original.getScene().getStylesheets().contains(theme));
            assertTrue(current.getScene().getStylesheets().contains(theme));
            Reference.reachabilityFence(framework);
        });
    }

    @Test
    void testUserAgentThemeModeOverrideRespectsModenaAndAtlantaFxCompat() {
        runOnFxThreadAndWait(() -> {
            String previousUserAgentStylesheet = Application.getUserAgentStylesheet();
            SnapFX framework = null;
            Stage stage = null;
            try {
                Application.setUserAgentStylesheet(Application.STYLESHEET_MODENA);
                framework = new SnapFX();
                DockNode node = new DockNode("node", new Label("Node"), "Node");
                framework.dock(node, null, DockPosition.CENTER);

                stage = new Stage();
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);

                String compatStylesheetUrl = SnapFX.class.getResource("/snapfx-atlantafx-compat.css").toExternalForm();
                framework.setUserAgentThemeMode(DockUserAgentThemeMode.MODENA);
                assertFalse(scene.getStylesheets().contains(compatStylesheetUrl));

                framework.setUserAgentThemeMode(DockUserAgentThemeMode.ATLANTAFX_COMPAT);
                assertTrue(scene.getStylesheets().contains(compatStylesheetUrl));

                framework.setUserAgentThemeMode(DockUserAgentThemeMode.MODENA);
                assertFalse(scene.getStylesheets().contains(compatStylesheetUrl));
            } finally {
                Application.setUserAgentStylesheet(previousUserAgentStylesheet);
                if (stage != null) {
                    stage.close();
                }
                closeGhostStage(framework);
            }
        });
    }

    @Test
    void testRefreshUserAgentThemeIntegrationDoesNotDuplicateCompatStylesheet() {
        runOnFxThreadAndWait(() -> {
            String previousUserAgentStylesheet = Application.getUserAgentStylesheet();
            SnapFX framework = null;
            Stage stage = null;
            try {
                Application.setUserAgentStylesheet(Application.STYLESHEET_MODENA);
                framework = new SnapFX();
                DockNode node = new DockNode("node", new Label("Node"), "Node");
                framework.dock(node, null, DockPosition.CENTER);

                stage = new Stage();
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);
                framework.setUserAgentThemeMode(DockUserAgentThemeMode.ATLANTAFX_COMPAT);
                framework.refreshUserAgentThemeIntegration();
                framework.refreshUserAgentThemeIntegration();
                framework.refreshUserAgentThemeIntegration();

                String compatStylesheetUrl = SnapFX.class.getResource("/snapfx-atlantafx-compat.css").toExternalForm();
                long occurrences = scene.getStylesheets().stream().filter(compatStylesheetUrl::equals).count();
                assertEquals(1, occurrences);
            } finally {
                Application.setUserAgentStylesheet(previousUserAgentStylesheet);
                if (stage != null) {
                    stage.close();
                }
                closeGhostStage(framework);
            }
        });
    }

    @Test
    void testDockingTabsFollowNativeTabAppearance() {
        runOnFxThreadAndWait(() -> {
            var first = snapFX.dock(new Pane(), "Console");
            snapFX.dock(new Pane(), "Tasks", first, DockPosition.CENTER);
            var reference = new TabPane(new Tab("Console"), new Tab("Tasks"));
            reference.getTabs().forEach(tab -> {
                Region icon = new Region();
                icon.setPrefSize(16, 16);
                tab.setGraphic(icon);
            });
            var layout = snapFX.buildLayout();
            var root = new VBox(reference, layout);
            var scene = new Scene(root, 640, 480);
            scene.getStylesheets().add(SnapFX.class.getResource("/snapfx.css").toExternalForm());
            root.applyCss();
            root.layout();
            var docked = assertInstanceOf(TabPane.class, layout.lookup(".dock-tab-pane"));
            reference.getSelectionModel().select(docked.getSelectionModel().getSelectedIndex());
            root.applyCss();
            root.layout();
            assertNotNull(docked.lookup(".dock-tab-float-button"));
            var content = assertInstanceOf(Region.class, docked.getSelectionModel().getSelectedItem().getContent());
            assertEquals(0, content.getInsets().getTop(), "The active tab must join its content without a border");
            assertEquals(0, content.getInsets().getLeft(), "Tabbed panels should not add an inner frame");
            var nativeHeader = assertInstanceOf(Region.class, reference.lookup(".tab-header-background"));
            var dockHeader = assertInstanceOf(Region.class, docked.lookup(".tab-header-background"));
            assertEquals(nativeHeader.getBackground(), dockHeader.getBackground());
            assertEquals(nativeHeader.getBorder(), dockHeader.getBorder());
            assertEquals(reference.lookup(".tab-header-area").getLayoutBounds().getHeight(),
                docked.lookup(".tab-header-area").getLayoutBounds().getHeight());
            for (boolean selected : List.of(true, false)) {
                var expected = tabHeader(reference, selected);
                var actual = tabHeader(docked, selected);
                assertEquals(expected.getPadding(), actual.getPadding());
                assertEquals(expected.getBackground(), actual.getBackground());
                assertEquals(((Label) expected.lookup(".tab-label")).getFont(),
                    ((Label) actual.lookup(".label")).getFont());
            }
        });
    }

    @Test
    void testSplitterScopePreservesNestedApplicationControlsAndRestoresNativeStyle() {
        runOnFxThreadAndWait(() -> {
            Stage stage = new Stage();
            try {
                var nested = new SplitPane(new Pane(), new Pane());
                var first = snapFX.dock(nested, "Editor");
                snapFX.dock(new Pane(), "Console", first, DockPosition.RIGHT);
                var layout = snapFX.buildLayout();
                var outer = new SplitPane(layout, new Pane());
                stage.setScene(new Scene(outer, 800, 480));
                snapFX.initialize(stage);
                outer.applyCss();
                outer.layout();
                var dock = assertInstanceOf(SplitPane.class, layout.lookup(".dock-split-pane"));
                var nativeBackground = divider(outer).getBackground();
                var compactBackground = divider(dock).getBackground();
                assertEquals(DockSplitterStyleMode.DOCK_ONLY, snapFX.getSplitterStyleMode());
                assertNotEquals(nativeBackground, compactBackground);
                assertEquals(nativeBackground, divider(nested).getBackground());
                snapFX.setSplitterStyleMode(DockSplitterStyleMode.SCENE_WIDE);
                outer.applyCss();
                assertEquals(compactBackground, divider(outer).getBackground());
                assertEquals(compactBackground, divider(nested).getBackground());
                snapFX.setSplitterStyleMode(DockSplitterStyleMode.NATIVE);
                outer.applyCss();
                assertEquals(nativeBackground, divider(dock).getBackground());
                assertEquals(nativeBackground, divider(outer).getBackground());
                snapFX.setSplitterStyleMode(null);
                outer.applyCss();
                assertEquals(compactBackground, divider(dock).getBackground());
                assertEquals(nativeBackground, divider(nested).getBackground());
            } finally {
                stage.close();
                closeGhostStage(snapFX);
            }
        });
    }

    @Test
    void testSceneWideSplitterStyleIsReleasedOnSceneReplacement() {
        runOnFxThreadAndWait(() -> {
            var stage = new Stage();
            try {
                var previous = new Scene(new Pane());
                stage.setScene(previous);
                snapFX.setSplitterStyleMode(DockSplitterStyleMode.SCENE_WIDE);
                snapFX.initialize(stage);
                String url = SnapFX.class.getResource("/snapfx-splitters-scene.css").toExternalForm();
                assertTrue(previous.getStylesheets().contains(url));
                stage.setScene(new Scene(new Pane()));
                assertFalse(previous.getStylesheets().contains(url));
                assertTrue(stage.getScene().getStylesheets().contains(url));
            } finally {
                stage.close();
                closeGhostStage(snapFX);
            }
        });
    }

    @Test
    void testSplitterModeUpdatesOpenAndNewFloatingWindows() {
        runOnFxThreadAndWait(() -> {
            var stage = new Stage();
            try {
                var main = snapFX.dock(new Pane(), "Main");
                var first = snapFX.dock(new Pane(), "First", main, DockPosition.RIGHT);
                var second = snapFX.dock(new Pane(), "Second", main, DockPosition.BOTTOM);
                stage.setScene(new Scene(snapFX.buildLayout(), 640, 480));
                snapFX.initialize(stage);
                var open = snapFX.floatNode(first);
                snapFX.setSplitterStyleMode(DockSplitterStyleMode.SCENE_WIDE);
                var added = snapFX.floatNode(second);
                snapFX.refreshUserAgentThemeIntegration();
                String url = SnapFX.class.getResource("/snapfx-splitters-scene.css").toExternalForm();
                for (Scene scene : List.of(stage.getScene(), open.getScene(), added.getScene())) {
                    assertEquals(1, scene.getStylesheets().stream().filter(url::equals).count());
                }
                snapFX.setSplitterStyleMode(DockSplitterStyleMode.NATIVE);
                assertFalse(open.getScene().getStylesheets().contains(url));
                assertFalse(added.getScene().getStylesheets().contains(url));
            } finally {
                snapFX.closeFloatingWindows(false);
                stage.close();
                closeGhostStage(snapFX);
            }
        });
    }

    @Test
    void testCompactDividersHaveEqualHitAreasAndHoverInBothOrientations() {
        runOnFxThreadAndWait(() -> {
            var editor = snapFX.dock(new Pane(), "Editor");
            snapFX.dock(new Pane(), "Explorer", editor, DockPosition.RIGHT);
            snapFX.dock(new Pane(), "Console", editor, DockPosition.BOTTOM);
            var root = snapFX.buildLayout();
            new Scene(root, 800, 480);
            for (var mode : List.of(DockSplitterStyleMode.DOCK_ONLY, DockSplitterStyleMode.SCENE_WIDE)) {
                snapFX.setSplitterStyleMode(mode);
                root.applyCss();
                root.layout();
                var splits = root.lookupAll(".dock-split-pane");
                assertEquals(2, splits.size());
                for (Node node : splits) {
                    var split = (SplitPane) node;
                    var bar = divider(split);
                    boolean horizontal = split.getOrientation() == Orientation.HORIZONTAL;
                    assertEquals(4, horizontal ? bar.getWidth() : bar.getHeight(), split.getOrientation().name());
                    assertTrue(bar.contains(bar.getWidth() / 2, bar.getHeight() / 2));
                    var normal = bar.getBackground();
                    var hover = PseudoClass.getPseudoClass("hover");
                    bar.pseudoClassStateChanged(hover, true);
                    root.applyCss();
                    assertNotEquals(normal, bar.getBackground());
                    bar.pseudoClassStateChanged(hover, false);
                    root.applyCss();
                    assertEquals(normal, bar.getBackground());
                }
            }
        });
    }

    @Test
    void testSceneWideDividerContrastsWithLightAndDarkPanelBackgrounds() {
        runOnFxThreadAndWait(() -> {
            var panel = new Pane();
            panel.getStyleClass().add("dock-node-content");
            var split = new SplitPane(snapFX.buildLayout(), panel);
            var scene = new Scene(split, 640, 480);
            snapFX.setSplitterStyleMode(DockSplitterStyleMode.SCENE_WIDE);
            for (String theme : List.of("/snapfx.css", "/snapfx-dark.css")) {
                String url = SnapFX.class.getResource(theme).toExternalForm();
                scene.getStylesheets().add(url);
                split.applyCss();
                split.layout();
                var background = (Color) panel.getBackground().getFills().getFirst().getFill();
                var gradient = (LinearGradient) divider(split).getBackground().getFills().getFirst().getFill();
                for (var stop : gradient.getStops()) {
                    if (background.getBrightness() < 0.5) {
                        assertTrue(stop.getColor().getBrightness() > background.getBrightness(), theme);
                    } else {
                        assertTrue(stop.getColor().getBrightness() < background.getBrightness(), theme);
                    }
                }
                scene.getStylesheets().remove(url);
            }
        });
    }

    private Region divider(SplitPane pane) {
        return pane.getChildrenUnmodifiable().stream()
            .filter(child -> child.getStyleClass().contains("split-pane-divider"))
            .map(Region.class::cast).findFirst().orElseThrow();
    }

    private Region tabHeader(TabPane pane, boolean selected) {
        Node active = pane.lookup(".tab:selected");
        assertNotNull(active);
        return (Region) pane.lookupAll(".tab").stream()
            .filter(header -> (header == active) == selected)
            .findFirst().orElseThrow();
    }

    @Test
    void testAtlantaFxCompatStylesheetKeepsTitleTextAndCloseGlyphVisible() throws Exception {
        try (var stream = SnapFX.class.getResourceAsStream("/snapfx-atlantafx-compat.css")) {
            assertNotNull(stream, "Expected AtlantaFX compatibility stylesheet resource");
            String css = new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");

            assertFalse(css.contains(".dock-tab-pane"), "AtlantaFX owns tab styling");
            assertTrue(css.contains(".dock-control-icon-close"));
            assertTrue(css.contains(".dock-node-title-label"));
            assertFalse(
                css.contains(".dock-node-title-label,\n.dock-sidebar-panel-title-label,\n.dock-control-icon"),
                "Title labels must not share icon background-color styling"
            );
        }
    }

    @Test
    void testLocalizationDefaultsExposeBuiltInLocales() {
        assertEquals(Locale.ENGLISH, SnapFX.getDefaultLocale());
        assertEquals(Locale.ENGLISH, snapFX.getLocale());
        assertEquals(List.of(Locale.ENGLISH, Locale.GERMAN), SnapFX.getAvailableLocales());
        assertThrows(UnsupportedOperationException.class, () -> SnapFX.getAvailableLocales().add(Locale.FRENCH));
    }

    @Test
    void testLocalePropertyAndSetterStayInSyncOnFxThread() {
        runOnFxThreadAndWait(() -> {
            SnapFX framework = new SnapFX();
            assertEquals(Locale.ENGLISH, framework.getLocale());

            framework.setLocale(Locale.GERMAN);
            assertEquals(Locale.GERMAN, framework.getLocale());
            assertEquals(Locale.GERMAN, framework.localeProperty().get());

            framework.localeProperty().set(Locale.ENGLISH);
            assertEquals(Locale.ENGLISH, framework.getLocale());
        });
    }

    @Test
    void testLocalizationBindingsRequireFxThread() {
        var source = new SimpleObjectProperty<>(Locale.GERMAN);
        var provider = new SimpleObjectProperty<DockLocalizationProvider>();
        assertThrows(IllegalStateException.class, () -> snapFX.localeProperty().bind(source));
        assertThrows(IllegalStateException.class, () -> snapFX.localizationProviderProperty().bindBidirectional(provider));
        runOnFxThreadAndWait(() -> {
            snapFX.localeProperty().bind(source);
            snapFX.localizationProviderProperty().bindBidirectional(provider);
        });
        assertThrows(IllegalStateException.class, () -> snapFX.localeProperty().unbind());
        assertThrows(IllegalStateException.class, () -> snapFX.localizationProviderProperty().unbindBidirectional(provider));
        runOnFxThreadAndWait(() -> {
            assertEquals(Locale.GERMAN, snapFX.getLocale());
            source.set(Locale.ENGLISH);
            assertEquals(Locale.ENGLISH, snapFX.getLocale());
            snapFX.localeProperty().unbind();
            snapFX.localizationProviderProperty().unbindBidirectional(provider);
            source.set(Locale.GERMAN);
            assertEquals(Locale.ENGLISH, snapFX.getLocale());
        });
    }

    @Test
    void testBoundLocaleRejectsBackgroundUpdatesAndRecovers() {
        var source = new SimpleObjectProperty<>(Locale.ENGLISH);
        runOnFxThreadAndWait(() -> snapFX.localeProperty().bind(source));
        Thread thread = Thread.currentThread();
        var previous = thread.getUncaughtExceptionHandler();
        var failure = new AtomicReference<Throwable>();
        try {
            // JavaFX reports listener failures to the notifying thread's exception handler.
            thread.setUncaughtExceptionHandler((ignored, error) -> failure.set(error));
            source.set(Locale.GERMAN);
        } finally {
            thread.setUncaughtExceptionHandler(previous);
        }
        runOnFxThreadAndWait(() -> {
            assertEquals(Locale.ENGLISH, snapFX.getLocale());
            assertInstanceOf(IllegalStateException.class, failure.get());
            source.set(Locale.FRENCH);
            assertEquals(Locale.FRENCH, snapFX.getLocale());
            snapFX.localeProperty().unbind();
        });
    }

    @Test
    void testSetLocaleOutsideFxThreadThrowsIllegalStateException() {
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> snapFX.setLocale(Locale.GERMAN)
        );
        assertTrue(exception.getMessage().contains("locale"));
    }

    @Test
    void testSetLocalizationProviderOutsideFxThreadThrowsIllegalStateException() {
        DockLocalizationProvider provider = (locale, key) -> null;
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> snapFX.setLocalizationProvider(provider)
        );
        assertTrue(exception.getMessage().contains("localizationProvider"));
    }

    @Test
    void testLocalizationProviderPropertyMutationOutsideFxThreadThrowsIllegalStateException() {
        DockLocalizationProvider provider = (locale, key) -> null;
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> snapFX.localizationProviderProperty().set(provider)
        );
        assertTrue(exception.getMessage().contains("localizationProvider"));
    }

    @Test
    void testLocaleSwitchUpdatesExistingFloatingWindowTooltips() {
        runOnFxThreadAndWait(() -> {
            SnapFX framework = new SnapFX();
            DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
            DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");
            framework.dock(nodeMain, null, DockPosition.CENTER);
            framework.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
            DockFloatingWindow floatingWindow = framework.floatNode(nodeFloat);

            Stage stage = new Stage();
            try {
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);
                stage.show();
                waitForFxEvents();

                assertEquals("Attach to layout", readFloatingTooltipText(floatingWindow, "attachButton"));

                framework.setLocale(Locale.GERMAN);
                waitForFxEvents();

                assertEquals("An Layout andocken", readFloatingTooltipText(floatingWindow, "attachButton"));
                assertEquals("Schwebendes Fenster schließen", readFloatingTooltipText(floatingWindow, "closeButton"));
            } finally {
                stage.close();
                closeGhostStage(framework);
            }
        });
    }

    @Test
    void testLocalizationProviderOverridesAndFallsBackForFloatingWindowTooltips() {
        runOnFxThreadAndWait(() -> {
            SnapFX framework = new SnapFX();
            DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
            DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");
            framework.dock(nodeMain, null, DockPosition.CENTER);
            framework.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
            DockFloatingWindow floatingWindow = framework.floatNode(nodeFloat);

            Stage stage = new Stage();
            try {
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);
                stage.show();
                waitForFxEvents();

                DockLocalizationProvider provider = (locale, key) -> {
                    if ("dock.floating.tooltip.attachToLayout".equals(key)) {
                        return "Custom Attach";
                    }
                    return null;
                };
                framework.setLocalizationProvider(provider);
                waitForFxEvents();

                assertEquals("Custom Attach", readFloatingTooltipText(floatingWindow, "attachButton"));
                assertEquals("Close floating window", readFloatingTooltipText(floatingWindow, "closeButton"));

                framework.setLocale(Locale.GERMAN);
                waitForFxEvents();

                assertEquals("Custom Attach", readFloatingTooltipText(floatingWindow, "attachButton"));
                assertEquals("Schwebendes Fenster schließen", readFloatingTooltipText(floatingWindow, "closeButton"));
            } finally {
                stage.close();
                closeGhostStage(framework);
            }
        });
    }

    @Test
    void testInitializeAppliesDefaultThemeStylesheetToPrimaryScene() {
        runOnFxThreadAndWait(() -> {
            SnapFX framework = new SnapFX();
            DockNode node = new DockNode("node", new Label("Node"), "Node");
            framework.dock(node, null, DockPosition.CENTER);

            Stage stage = new Stage();
            try {
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);

                String defaultStylesheetUrl = SnapFX.class
                    .getResource(SnapFX.getDefaultThemeStylesheetResourcePath())
                    .toExternalForm();
                assertTrue(scene.getStylesheets().contains(defaultStylesheetUrl));
            } finally {
                stage.close();
                closeGhostStage(framework);
            }
        });
    }

    @Test
    void testSetThemeStylesheetUpdatesPrimaryAndFloatingScenes() {
        AtomicReference<SnapFX> frameworkRef = new AtomicReference<>();
        AtomicReference<Scene> sceneRef = new AtomicReference<>();
        AtomicReference<DockFloatingWindow> floatingWindowRef = new AtomicReference<>();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        String defaultStylesheetUrl = SnapFX.class
            .getResource(SnapFX.getDefaultThemeStylesheetResourcePath())
            .toExternalForm();
        String darkStylesheetUrl = SnapFX.class
            .getResource("/snapfx-dark.css")
            .toExternalForm();

        try {
            runOnFxThreadAndWait(() -> {
                SnapFX framework = new SnapFX();
                DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
                DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");
                framework.dock(nodeMain, null, DockPosition.CENTER);
                framework.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
                DockFloatingWindow floatingWindow = framework.floatNode(nodeFloat);

                Stage stage = new Stage();
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);

                frameworkRef.set(framework);
                sceneRef.set(scene);
                floatingWindowRef.set(floatingWindow);
                stageRef.set(stage);

                framework.setThemeStylesheet("/snapfx-dark.css");
            });

            waitForFxDelay(220);

            runOnFxThreadAndWait(() -> {
                Scene scene = sceneRef.get();
                DockFloatingWindow floatingWindow = floatingWindowRef.get();
                assertNotNull(scene);
                assertNotNull(floatingWindow);
                assertTrue(scene.getStylesheets().contains(darkStylesheetUrl));
                assertFalse(scene.getStylesheets().contains(defaultStylesheetUrl));
                assertNotNull(floatingWindow.getScene());
                assertTrue(floatingWindow.getScene().getStylesheets().contains(darkStylesheetUrl));
                assertFalse(floatingWindow.getScene().getStylesheets().contains(defaultStylesheetUrl));
            });
        } finally {
            runOnFxThreadAndWait(() -> {
                SnapFX framework = frameworkRef.get();
                Stage stage = stageRef.get();
                if (framework != null) {
                    framework.closeFloatingWindows(false);
                }
                if (stage != null) {
                    stage.close();
                }
                closeGhostStage(framework);
            });
        }
    }

    @Test
    void testSetThemeStylesheetBlankResetsToDefault() {
        AtomicReference<SnapFX> frameworkRef = new AtomicReference<>();
        AtomicReference<Scene> sceneRef = new AtomicReference<>();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        String defaultStylesheetUrl = SnapFX.class
            .getResource(SnapFX.getDefaultThemeStylesheetResourcePath())
            .toExternalForm();
        String darkStylesheetUrl = SnapFX.class
            .getResource("/snapfx-dark.css")
            .toExternalForm();

        try {
            runOnFxThreadAndWait(() -> {
                SnapFX framework = new SnapFX();
                DockNode node = new DockNode("node", new Label("Node"), "Node");
                framework.dock(node, null, DockPosition.CENTER);

                Stage stage = new Stage();
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);

                frameworkRef.set(framework);
                sceneRef.set(scene);
                stageRef.set(stage);

                framework.setThemeStylesheet("/snapfx-dark.css");
                framework.setThemeStylesheet(" ");
            });

            waitForFxDelay(220);

            runOnFxThreadAndWait(() -> {
                Scene scene = sceneRef.get();
                assertNotNull(scene);
                assertTrue(scene.getStylesheets().contains(defaultStylesheetUrl));
                assertFalse(scene.getStylesheets().contains(darkStylesheetUrl));
            });
        } finally {
            runOnFxThreadAndWait(() -> {
                Stage stage = stageRef.get();
                if (stage != null) {
                    stage.close();
                }
                closeGhostStage(frameworkRef.get());
            });
        }
    }

    @Test
    void testSetThemeStylesheetThrowsForMissingResource() {
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> snapFX.setThemeStylesheet("/missing-theme.css")
        );

        assertTrue(exception.getMessage().contains("/missing-theme.css"));
    }

    @Test
    void testSetThemeStylesheetDebouncesRapidChangesAndKeepsManagedStylesheetsClean() {
        AtomicReference<SnapFX> frameworkRef = new AtomicReference<>();
        AtomicReference<Scene> sceneRef = new AtomicReference<>();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        String defaultStylesheetUrl = SnapFX.class
            .getResource(SnapFX.getDefaultThemeStylesheetResourcePath())
            .toExternalForm();
        String darkStylesheetUrl = SnapFX.class
            .getResource("/snapfx-dark.css")
            .toExternalForm();

        try {
            runOnFxThreadAndWait(() -> {
                SnapFX framework = new SnapFX();
                DockNode node = new DockNode("node", new Label("Node"), "Node");
                framework.dock(node, null, DockPosition.CENTER);

                Stage stage = new Stage();
                Scene scene = new Scene(framework.buildLayout(), 640, 480);
                stage.setScene(scene);
                framework.initialize(stage);

                frameworkRef.set(framework);
                sceneRef.set(scene);
                stageRef.set(stage);

                framework.setThemeStylesheet("/snapfx-dark.css");
                framework.setThemeStylesheet(" ");
                framework.setThemeStylesheet("/snapfx-dark.css");
            });

            waitForFxDelay(220);

            runOnFxThreadAndWait(() -> {
                Scene scene = sceneRef.get();
                assertNotNull(scene);
                assertTrue(scene.getStylesheets().contains(darkStylesheetUrl));
                assertFalse(scene.getStylesheets().contains(defaultStylesheetUrl));
                assertEquals(1, scene.getStylesheets().stream().filter(darkStylesheetUrl::equals).count());
            });
        } finally {
            runOnFxThreadAndWait(() -> {
                Stage stage = stageRef.get();
                if (stage != null) {
                    stage.close();
                }
                closeGhostStage(frameworkRef.get());
            });
        }
    }

    /**
     * Test that hiding a DockNode removes it from layout and adds it to hidden list.
     * Regression test: Bug where closing a window did not add it to hidden windows menu (2026-02-11).
     * Root cause: Close button was set up before setOnNodeCloseRequest handler was configured,
     * causing the close action to call undock() instead of hide().
     */
    @Test
    void testHideAddsToHiddenList() {
        // Create and dock nodes
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        // Verify initial state
        assertNotNull(snapFX.getDockGraph().getRoot());
        assertTrue(snapFX.getHiddenNodes().isEmpty());

        // Hide node1
        snapFX.hide(node1);

        // Verify node1 is now hidden
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));

        // Verify node1 is no longer in graph
        assertFalse(isInGraph(snapFX, node1));
    }

    /**
     * Test that restore brings a hidden node back into the layout.
     */
    @Test
    void testRestoreFromHidden() {
        // Create and dock nodes
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        // Hide node1
        snapFX.hide(node1);
        assertEquals(1, snapFX.getHiddenNodes().size());

        // Restore node1
        snapFX.restore(node1);

        // Verify node1 is no longer hidden
        assertTrue(snapFX.getHiddenNodes().isEmpty());

        // Verify node1 is back in graph
        assertTrue(isInGraph(snapFX, node1));
    }

    /**
     * Test that hide() stores last known position for later restore.
     */
    @Test
    void testHideStoresLastPosition() {
        // Create and dock nodes
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        // Hide node1
        snapFX.hide(node1);

        // Verify last known position was stored
        assertNotNull(node1.getLastKnownTarget());
        assertNotNull(node1.getLastKnownPosition());
    }

    /**
     * Test that multiple nodes can be hidden and restored independently.
     */
    @Test
    void testMultipleHideRestore() {
        // Create and dock 3 nodes
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");
        DockNode node3 = new DockNode("node3", new Label("Node 3"), "Node 3");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);
        snapFX.dock(node3, node2, DockPosition.BOTTOM);

        // Hide two nodes
        snapFX.hide(node1);
        snapFX.hide(node3);

        // Verify both are hidden
        assertEquals(2, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));
        assertTrue(snapFX.getHiddenNodes().contains(node3));

        // Restore one
        snapFX.restore(node1);

        // Verify only node3 is still hidden
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node3));
        assertFalse(snapFX.getHiddenNodes().contains(node1));
    }

    /**
     * Test that hiding an already hidden node has no effect.
     */
    @Test
    void testHideAlreadyHidden() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        // Hide once
        snapFX.hide(node1);
        assertEquals(1, snapFX.getHiddenNodes().size());

        // Hide again (should have no effect)
        snapFX.hide(node1);
        assertEquals(1, snapFX.getHiddenNodes().size());
    }

    /**
     * Test that restoring a non-hidden node has no effect.
     */
    @Test
    void testRestoreNonHidden() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        // Try to restore (should have no effect)
        snapFX.restore(node1);

        // Verify still in graph and not in hidden list
        assertTrue(isInGraph(snapFX, node1));
        assertTrue(snapFX.getHiddenNodes().isEmpty());
    }

    /**
     * Test that close requests use configured callbacks and still resolve to hide by default.
     */
    @Test
    void testCloseRequestHandlerCallsHide() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        AtomicReference<DockCloseSource> sourceRef = new AtomicReference<>();
        snapFX.setOnCloseRequest(request -> {
            sourceRef.set(request.source());
            return DockCloseDecision.DEFAULT;
        });

        snapFX.close(node1);

        // Verify node is in hidden list
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));
        assertEquals(DockCloseSource.TITLE_BAR, sourceRef.get());
    }

    @Test
    void testCloseIgnoresOverlappingRequestsThroughBothCallbacks() {
        DockNode node = snapFX.dock(new Label("Panel"), "Panel");
        AtomicInteger requests = new AtomicInteger();
        AtomicInteger results = new AtomicInteger();
        snapFX.setOnCloseRequest(request -> {
            if (requests.incrementAndGet() == 1) {
                snapFX.close(node);
            }
            return DockCloseDecision.CANCEL;
        });
        snapFX.setOnCloseHandled(result -> {
            if (results.incrementAndGet() == 1) {
                snapFX.close(node);
            }
        });
        snapFX.close(node);
        assertEquals(1, requests.get());
        assertEquals(1, results.get());
        assertSame(node, snapFX.getDockGraph().getRoot());
        snapFX.close(node);
        assertEquals(2, results.get());
    }

    @Test
    void testCloseAllowsOtherNodesAndReleasesGuardAfterException() {
        DockNode first = snapFX.dock(new Label("First"), "First");
        DockNode second = snapFX.dock(new Label("Second"), "Second");
        snapFX.setOnCloseRequest(request -> {
            if (request.nodes().contains(first)) {
                snapFX.close(second);
                throw new IllegalStateException("Decision failed");
            }
            return DockCloseDecision.HIDE;
        });
        assertThrows(IllegalStateException.class, () -> snapFX.close(first));
        assertTrue(snapFX.getHiddenNodes().contains(second));
        assertFalse(snapFX.getHiddenNodes().contains(first));
        snapFX.setOnCloseRequest(null);
        snapFX.close(first);
        assertTrue(snapFX.getHiddenNodes().contains(first));
    }

    @Test
    void testFloatNodeRemovesNodeFromGraphAndTracksFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);

        assertNotNull(floatingWindow);
        assertEquals(node1, floatingWindow.getDockNode());
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertFalse(isInGraph(snapFX, node1));
    }

    @Test
    void testAttachFloatingWindowRestoresNodeToGraph() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);
        snapFX.attachFloatingWindow(floatingWindow);

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertTrue(isInGraph(snapFX, node1));
    }

    @Test
    void testClosingFloatingWindowMovesNodeToHiddenList() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);
        floatingWindow.close();

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertFalse(isInGraph(snapFX, node1));
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));
    }

    @Test
    void testProgrammaticCloseUsesHideBehaviorByDefault() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        snapFX.close(node1);

        assertFalse(isInGraph(snapFX, node1));
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));
    }

    @Test
    void testProgrammaticCloseUsesRemoveBehaviorWhenConfigured() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);
        snapFX.setDefaultCloseBehavior(DockCloseBehavior.REMOVE);

        snapFX.close(node1);

        assertFalse(isInGraph(snapFX, node1));
        assertTrue(snapFX.getHiddenNodes().isEmpty());
    }

    @Test
    void testProgrammaticCloseCanBeCancelledByCallback() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);
        snapFX.setOnCloseRequest(request -> DockCloseDecision.CANCEL);

        snapFX.close(node1);

        assertTrue(isInGraph(snapFX, node1));
        assertTrue(snapFX.getHiddenNodes().isEmpty());
    }

    @Test
    void testFloatingWindowCloseUsesRemoveBehaviorWhenConfigured() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);
        snapFX.setDefaultCloseBehavior(DockCloseBehavior.REMOVE);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);
        floatingWindow.close();

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertTrue(snapFX.getHiddenNodes().isEmpty());
        assertFalse(isInGraph(snapFX, node1));
    }

    @Test
    void testCloseIgnoresDiscardedFloatingWindowAfterRedocking() {
        DockNode node = snapFX.dock(new Label("Panel"), "Panel");
        DockFloatingWindow oldWindow = snapFX.floatNode(node);
        snapFX.closeFloatingWindows(false);
        snapFX.dock(node, null, DockPosition.CENTER);
        AtomicInteger requests = new AtomicInteger();
        snapFX.setOnCloseHandled(result -> requests.incrementAndGet());
        oldWindow.close();
        assertEquals(0, requests.get());
        assertSame(node, snapFX.getDockGraph().getRoot());
        assertTrue(snapFX.getHiddenNodes().isEmpty());
    }

    @Test
    void testCloseRejectsOverlappingFloatingGroupAsAWhole() {
        DockNode first = snapFX.dock(new Label("First"), "First");
        DockNode second = snapFX.dock(new Label("Second"), "Second");
        DockFloatingWindow window = snapFX.floatNode(first);
        snapFX.getDockGraph().undock(second);
        window.dockNode(second, first, DockPosition.CENTER, null);
        snapFX.setOnCloseRequest(request -> {
            if (request.nodes().size() == 1) {
                window.close();
                return DockCloseDecision.CANCEL;
            }
            return DockCloseDecision.REMOVE;
        });
        snapFX.close(first);
        assertTrue(window.containsNode(first));
        assertTrue(window.containsNode(second));
        window.close();
        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testFloatingWindowCloseCanBeCancelledByCallback() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);
        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);
        snapFX.setOnCloseRequest(request -> DockCloseDecision.CANCEL);

        floatingWindow.close();

        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(floatingWindow.containsNode(node1));
        assertTrue(snapFX.getHiddenNodes().isEmpty());
    }

    @Test
    void testCloseHandledCallbackReceivesResult() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        AtomicReference<DockCloseResult> resultRef = new AtomicReference<>();
        snapFX.setOnCloseHandled(resultRef::set);

        snapFX.close(node1);

        DockCloseResult result = resultRef.get();
        assertNotNull(result);
        assertEquals(DockCloseSource.TITLE_BAR, result.request().source());
        assertEquals(DockCloseBehavior.HIDE, result.appliedBehavior());
        assertFalse(result.canceled());
    }

    @Test
    void testHideFloatingNodeMovesItToHiddenList() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        snapFX.floatNode(node1);
        snapFX.hide(node1);

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertEquals(1, snapFX.getHiddenNodes().size());
        assertTrue(snapFX.getHiddenNodes().contains(node1));
    }

    @Test
    void testRestoreHiddenFloatingNodeReopensAsFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        snapFX.floatNode(node1, 420.0, 210.0);
        snapFX.setFloatingWindowAlwaysOnTop(snapFX.getFloatingWindows().getFirst(), false);
        snapFX.hide(node1);

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertTrue(snapFX.getHiddenNodes().contains(node1));

        snapFX.restore(node1);

        assertTrue(snapFX.getHiddenNodes().isEmpty());
        assertFalse(isInGraph(snapFX, node1));
        assertEquals(1, snapFX.getFloatingWindows().size());
        DockFloatingWindow restoredWindow = snapFX.getFloatingWindows().get(0);
        assertTrue(restoredWindow.containsNode(node1));
        assertEquals(420.0, restoredWindow.getPreferredX(), 0.0001);
        assertEquals(210.0, restoredWindow.getPreferredY(), 0.0001);
        assertFalse(restoredWindow.isAlwaysOnTop());
    }

    @Test
    void testRestoreAfterClosingFloatingWindowReopensAsFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1, 333.0, 144.0);
        snapFX.setFloatingWindowAlwaysOnTop(floatingWindow, false);
        floatingWindow.close();

        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertTrue(snapFX.getHiddenNodes().contains(node1));

        snapFX.restore(node1);

        assertTrue(snapFX.getHiddenNodes().isEmpty());
        assertFalse(isInGraph(snapFX, node1));
        assertEquals(1, snapFX.getFloatingWindows().size());
        DockFloatingWindow restoredWindow = snapFX.getFloatingWindows().get(0);
        assertTrue(restoredWindow.containsNode(node1));
        assertEquals(333.0, restoredWindow.getPreferredX(), 0.0001);
        assertEquals(144.0, restoredWindow.getPreferredY(), 0.0001);
        assertFalse(restoredWindow.isAlwaysOnTop());
    }

    @Test
    void testAttachAfterFloatFromTabRestoresNodeAsTab() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.CENTER);

        assertTrue(node1.getParent() instanceof DockTabPane);
        DockFloatingWindow floatingWindow = snapFX.floatNode(node2);
        snapFX.attachFloatingWindow(floatingWindow);

        assertTrue(node1.getParent() instanceof DockTabPane);
        assertEquals(node1.getParent(), node2.getParent());
    }

    @Test
    void testFloatAttachToggleKeepsRememberedFloatingPosition() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        DockFloatingWindow firstFloat = snapFX.floatNode(node1, 321.0, 222.0);
        snapFX.attachFloatingWindow(firstFloat);

        DockFloatingWindow secondFloat = snapFX.floatNode(node1);

        assertEquals(321.0, secondFloat.getPreferredX(), 0.0001);
        assertEquals(222.0, secondFloat.getPreferredY(), 0.0001);
    }

    @Test
    void testRequestFloatForNodeDetachesNodeFromFloatingSubLayout() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1, 300.0, 200.0);
        snapFX.getDockGraph().undock(node2);
        floatingWindow.dockNode(node2, node1, DockPosition.CENTER, null);

        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(floatingWindow.containsNode(node1));
        assertTrue(floatingWindow.containsNode(node2));

        floatingWindow.requestFloatForNode(node2);

        assertEquals(2, snapFX.getFloatingWindows().size());
        assertFalse(floatingWindow.containsNode(node2));
        DockFloatingWindow detachedWindow = snapFX.getFloatingWindows().stream()
            .filter(window -> window != floatingWindow && window.containsNode(node2))
            .findFirst()
            .orElse(null);
        assertNotNull(detachedWindow);
        assertTrue(detachedWindow.containsNode(node2));
        assertTrue(floatingWindow.containsNode(node1));
    }

    @Test
    void testAttachAfterButtonFloatFromFloatingSubLayoutRestoresIntoSourceFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow sourceWindow = snapFX.floatNode(node1, 300.0, 200.0);
        snapFX.getDockGraph().undock(node2);
        sourceWindow.dockNode(node2, node1, DockPosition.CENTER, null);

        sourceWindow.requestFloatForNode(node2);

        DockFloatingWindow detachedWindow = findFloatingWindowContainingNode(snapFX, node2);
        assertNotNull(detachedWindow);
        assertNotSame(sourceWindow, detachedWindow);
        assertTrue(sourceWindow.containsNode(node1));
        assertFalse(sourceWindow.containsNode(node2));

        snapFX.attachFloatingWindow(detachedWindow);

        assertTrue(sourceWindow.containsNode(node2));
        assertFalse(isInGraph(snapFX, node2));
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertSame(sourceWindow, snapFX.getFloatingWindows().getFirst());
    }

    @Test
    void testAttachAfterUnresolvedDragFloatFromFloatingSubLayoutRestoresIntoSourceFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow sourceWindow = snapFX.floatNode(node1, 300.0, 200.0);
        snapFX.getDockGraph().undock(node2);
        sourceWindow.dockNode(node2, node1, DockPosition.CENTER, null);

        assertTrue(requestFloatDetach(snapFX, node2, 900.0, 700.0));

        DockFloatingWindow detachedWindow = findFloatingWindowContainingNode(snapFX, node2);
        assertNotNull(detachedWindow);
        assertNotSame(sourceWindow, detachedWindow);
        assertTrue(sourceWindow.containsNode(node1));
        assertFalse(sourceWindow.containsNode(node2));

        snapFX.attachFloatingWindow(detachedWindow);

        assertTrue(sourceWindow.containsNode(node2));
        assertFalse(isInGraph(snapFX, node2));
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertSame(sourceWindow, snapFX.getFloatingWindows().getFirst());
    }

    @Test
    void testAttachAfterFloatFromFloatingSubLayoutFallsBackToMainLayoutWhenSourceWindowIsGone() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow sourceWindow = snapFX.floatNode(node1, 300.0, 200.0);
        snapFX.getDockGraph().undock(node2);
        sourceWindow.dockNode(node2, node1, DockPosition.CENTER, null);
        sourceWindow.requestFloatForNode(node2);

        DockFloatingWindow detachedWindow = findFloatingWindowContainingNode(snapFX, node2);
        assertNotNull(detachedWindow);
        assertNotSame(sourceWindow, detachedWindow);

        snapFX.attachFloatingWindow(sourceWindow);
        assertTrue(isInGraph(snapFX, node1));
        assertEquals(1, snapFX.getFloatingWindows().size());

        snapFX.attachFloatingWindow(detachedWindow);

        assertTrue(isInGraph(snapFX, node2));
        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testDetachAttachTopLeftNodeInThreeWindowFloatingLayoutRestoresOriginalStructure() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachAttachRestoresFloatingLayout(layout, layout.topLeft());
    }

    @Test
    void testDetachAttachTopRightNodeInThreeWindowFloatingLayoutRestoresOriginalStructure() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachAttachRestoresFloatingLayout(layout, layout.topRight());
    }

    @Test
    void testDetachAttachBottomNodeInThreeWindowFloatingLayoutRestoresOriginalStructure() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachAttachRestoresFloatingLayout(layout, layout.bottom());
    }

    @Test
    void testDetachCloseRemainingAttachTopLeftNodeReturnsToFloatingLayout() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachCloseRemainingAttachRestoresIntoFloatingHost(layout, layout.topLeft(), layout.topRight());
    }

    @Test
    void testDetachCloseRemainingAttachTopRightNodeReturnsToFloatingLayout() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachCloseRemainingAttachRestoresIntoFloatingHost(layout, layout.topRight(), layout.topLeft());
    }

    @Test
    void testDetachCloseRemainingAttachBottomNodeReturnsToFloatingLayout() {
        FloatingThreeWindowLayout layout = createThreeWindowFloatingLayout();
        assertDetachCloseRemainingAttachRestoresIntoFloatingHost(layout, layout.bottom(), layout.topLeft());
    }

    @Test
    void testRequestFloatForNodeDoesNothingForSingleNodeFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node1, null, DockPosition.CENTER);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1);
        assertEquals(1, snapFX.getFloatingWindows().size());

        floatingWindow.requestFloatForNode(node1);

        assertEquals(1, snapFX.getFloatingWindows().size());
        assertSame(floatingWindow, snapFX.getFloatingWindows().getFirst());
        assertTrue(floatingWindow.containsNode(node1));
    }

    @Test
    void testFloatingBottomDropOnSplitAndSiblingBothStackPanels() {
        runOnFxThreadAndWait(() -> {
            for (boolean wholeSplit : List.of(true, false)) {
                var framework = new SnapFX();
                var stage = new Stage();
                try {
                    var properties = framework.dock(new Label("Properties"), "Properties");
                    var tasks = framework.dock(new Label("Tasks"), "Tasks", properties, DockPosition.RIGHT);
                    var window = framework.floatNode(properties, 100.0, 100.0);
                    framework.getDockGraph().undock(tasks);
                    window.dockNode(tasks, properties, DockPosition.RIGHT, null);
                    stage.setScene(new Scene(framework.buildLayout(), 640, 480));
                    framework.initialize(stage);
                    Parent root = window.getScene().getRoot();
                    root.applyCss();
                    root.layout();
                    Node panel = root.lookup(".dock-split-pane");
                    Bounds bounds = panel.localToScreen(panel.getLayoutBounds());
                    double x = bounds.getMinX() + bounds.getWidth() * (wholeSplit ? 0.6 : 0.25);
                    double y = bounds.getMaxY() - bounds.getHeight() * 0.1;
                    var target = window.resolveDropTarget(x, y, tasks);
                    assertNotNull(target);
                    assertSame(wholeSplit ? window.getDockGraph().getRoot() : properties, target.target(),
                        () -> bounds + " " + target);
                    assertEquals(DockPosition.BOTTOM, target.position());
                    assertTrue(requestFloatDetach(framework, tasks, x, y));
                    var split = assertInstanceOf(DockSplitPane.class, window.getDockGraph().getRoot());
                    assertEquals(Orientation.VERTICAL, split.getOrientation());
                    assertEquals(List.of(properties, tasks), split.getChildren());
                    assertEquals(List.of(window), framework.getFloatingWindows());
                } finally {
                    framework.closeFloatingWindows(false);
                    stage.close();
                    closeGhostStage(framework);
                }
            }
        });
    }

    @Test
    void testUnresolvedDropFromFloatingSubLayoutDetachesNodeToNewFloatingWindow() {
        DockNode node1 = new DockNode("node1", new Label("Node 1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Node 2"), "Node 2");

        snapFX.dock(node1, null, DockPosition.CENTER);
        snapFX.dock(node2, node1, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(node1, 300.0, 200.0);
        snapFX.getDockGraph().undock(node2);
        floatingWindow.dockNode(node2, node1, DockPosition.CENTER, null);

        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(floatingWindow.containsNode(node1));
        assertTrue(floatingWindow.containsNode(node2));

        assertTrue(requestFloatDetach(snapFX, node2, 900.0, 700.0));

        assertEquals(2, snapFX.getFloatingWindows().size());
        assertFalse(floatingWindow.containsNode(node2));
        DockFloatingWindow detachedWindow = snapFX.getFloatingWindows().stream()
            .filter(window -> window != floatingWindow && window.containsNode(node2))
            .findFirst()
            .orElse(null);
        assertNotNull(detachedWindow);
        assertTrue(detachedWindow.containsNode(node2));
        assertTrue(floatingWindow.containsNode(node1));
    }

    @Test
    void nestedSplitRatiosUpdateTheVisiblePanelsWithoutRebuildingTheLayout() {
        var scene = new AtomicReference<Scene>();
        var split = new AtomicReference<SplitPane>();
        runOnFxThreadAndWait(() -> {
            var database = snapFX.dock(new Pane(), "Database");
            snapFX.dock(new Pane(), "System", database, DockPosition.BOTTOM);
            snapFX.dock(new Pane(), "Search", database, DockPosition.RIGHT);
            var root = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
            var top = assertInstanceOf(DockSplitPane.class, root.getChildren().getFirst());
            var layout = snapFX.buildLayout();
            scene.set(new Scene(layout, 900, 600));
            layout.applyCss();
            layout.layout();
            var outer = assertInstanceOf(SplitPane.class, layout.lookup(".dock-split-pane"));
            var inner = assertInstanceOf(SplitPane.class, outer.getItems().getFirst());
            split.set(inner);
            double heightRatio = outer.getDividerPositions()[0];

            assertTrue(snapFX.setSplitRatios(top, 1, 3));
            layout.layout();

            assertEquals(0.25, inner.getDividerPositions()[0], 0.002);
            assertEquals(heightRatio, outer.getDividerPositions()[0], 0.002);
        });
        runOnFxThreadAndWait(() -> assertSame(scene.get(), split.get().getScene()));
    }

    @Test
    void testSetRootSplitRatiosAppliesNormalizedValues() {
        DockNode left = new DockNode("left", new Label("Left"), "Left");
        DockNode center = new DockNode("center", new Label("Center"), "Center");
        DockNode right = new DockNode("right", new Label("Right"), "Right");

        snapFX.dock(left, null, DockPosition.CENTER);
        snapFX.dock(center, left, DockPosition.RIGHT);
        snapFX.dock(right, center, DockPosition.RIGHT);

        assertTrue(snapFX.setRootSplitRatios(25, 50, 25));

        DockSplitPane rootSplit = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
        assertEquals(0.25, rootSplit.getDividerPositions().get(0).get(), 0.0001);
        assertEquals(0.75, rootSplit.getDividerPositions().get(1).get(), 0.0001);
    }

    @Test
    void testSetRootSplitRatiosReturnsFalseWhenRootIsNotSplit() {
        DockNode onlyNode = new DockNode("single", new Label("Single"), "Single");
        snapFX.dock(onlyNode, null, DockPosition.CENTER);

        assertFalse(snapFX.setRootSplitRatios(1, 1));
    }

    @Test
    void testSetRootSplitRatiosRejectsInvalidInput() {
        DockNode left = new DockNode("left", new Label("Left"), "Left");
        DockNode center = new DockNode("center", new Label("Center"), "Center");
        DockNode right = new DockNode("right", new Label("Right"), "Right");

        snapFX.dock(left, null, DockPosition.CENTER);
        snapFX.dock(center, left, DockPosition.RIGHT);
        snapFX.dock(right, center, DockPosition.RIGHT);

        assertFalse(snapFX.setRootSplitRatios(1, 1));
        assertFalse(snapFX.setRootSplitRatios(1, 0, 1));
        assertFalse(snapFX.setRootSplitRatios(1, Double.NaN, 1));
        assertFalse(snapFX.setRootSplitRatios(1, Double.POSITIVE_INFINITY, 1));
    }

    @Test
    void testDefaultFloatingAlwaysOnTopAppliesToNewWindow() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        snapFX.setDefaultFloatingAlwaysOnTop(false);

        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);

        assertNotNull(floatingWindow);
        assertFalse(floatingWindow.isAlwaysOnTop());
    }

    @Test
    void testFloatingWindowAlwaysOnTopCanBeChangedViaApiAndEmitsEvent() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);

        AtomicReference<DockFloatingPinChangeEvent> eventRef = new AtomicReference<>();
        snapFX.setOnFloatingPinChanged(eventRef::set);

        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);
        snapFX.setFloatingWindowAlwaysOnTop(floatingWindow, false);

        DockFloatingPinChangeEvent event = eventRef.get();
        assertNotNull(event);
        assertEquals(floatingWindow, event.window());
        assertFalse(event.alwaysOnTop());
        assertEquals(DockFloatingPinSource.API, event.source());
    }

    @Test
    void testFloatingPinSettingsApplyToOpenWindows() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);

        snapFX.setFloatingPinButtonMode(DockFloatingPinButtonMode.ALWAYS);
        snapFX.setAllowFloatingPinToggle(false);
        snapFX.setFloatingPinLockedBehavior(DockFloatingPinLockedBehavior.HIDE_BUTTON);

        assertEquals(DockFloatingPinButtonMode.ALWAYS, floatingWindow.getPinButtonMode());
        assertFalse(floatingWindow.isPinToggleEnabled());
        assertEquals(DockFloatingPinLockedBehavior.HIDE_BUTTON, floatingWindow.getPinLockedBehavior());
    }

    @Test
    void testFloatingSnapSettingsApplyToOpenAndNewWindows() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloatA = new DockNode("nodeFloatA", new Label("Float A"), "Float A");
        DockNode nodeFloatB = new DockNode("nodeFloatB", new Label("Float B"), "Float B");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloatA, nodeMain, DockPosition.RIGHT);
        snapFX.dock(nodeFloatB, nodeMain, DockPosition.BOTTOM);

        DockFloatingWindow firstWindow = snapFX.floatNode(nodeFloatA);
        assertTrue(firstWindow.isSnappingEnabled());

        snapFX.setFloatingWindowSnappingEnabled(false);
        snapFX.setFloatingWindowSnapDistance(20.0);
        snapFX.setFloatingWindowSnapTargets(Set.of(DockFloatingSnapTarget.FLOATING_WINDOWS));

        assertFalse(firstWindow.isSnappingEnabled());
        assertEquals(20.0, firstWindow.getSnapDistance(), 0.0001);
        assertEquals(Set.of(DockFloatingSnapTarget.FLOATING_WINDOWS), firstWindow.getSnapTargets());

        DockFloatingWindow secondWindow = snapFX.floatNode(nodeFloatB);
        assertFalse(secondWindow.isSnappingEnabled());
        assertEquals(20.0, secondWindow.getSnapDistance(), 0.0001);
        assertEquals(Set.of(DockFloatingSnapTarget.FLOATING_WINDOWS), secondWindow.getSnapTargets());
    }

    @Test
    void testFloatingSnapDistanceRejectsInvalidInput() {
        assertEquals(12.0, snapFX.getFloatingWindowSnapDistance(), 0.0001);

        snapFX.setFloatingWindowSnapDistance(Double.NaN);
        assertEquals(12.0, snapFX.getFloatingWindowSnapDistance(), 0.0001);

        snapFX.setFloatingWindowSnapDistance(-1.0);
        assertEquals(12.0, snapFX.getFloatingWindowSnapDistance(), 0.0001);
    }

    @Test
    void testSideBarApiPinsAndRestoresDockedNode() {
        DockNode left = new DockNode("left", new Label("Left"), "Left");
        DockNode right = new DockNode("right", new Label("Right"), "Right");

        snapFX.dock(left, null, DockPosition.CENTER);
        snapFX.dock(right, left, DockPosition.RIGHT);

        snapFX.pinToSideBar(left, Side.LEFT);

        assertTrue(snapFX.isPinnedToSideBar(left));
        assertEquals(Side.LEFT, snapFX.getPinnedSide(left));
        assertFalse(snapFX.isSideBarPinnedOpen(Side.LEFT));
        assertTrue(snapFX.getSideBarNodes(Side.LEFT).contains(left));
        assertFalse(isInGraph(snapFX, left));
        assertTrue(isInGraph(snapFX, right));

        snapFX.restoreFromSideBar(left);

        assertFalse(snapFX.isPinnedToSideBar(left));
        assertTrue(snapFX.getSideBarNodes(Side.LEFT).isEmpty());
        assertTrue(isInGraph(snapFX, left));
        DockSplitPane split = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
        assertEquals(left, split.getChildren().getFirst());
        assertEquals(right, split.getChildren().getLast());
    }

    @Test
    void testPinnedOpenSideBarApiDelegatesAndRespectsLock() {
        assertFalse(snapFX.isSideBarPinnedOpen(Side.LEFT));

        snapFX.pinOpenSideBar(Side.LEFT);
        assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT));

        snapFX.setLocked(true);
        snapFX.collapsePinnedSideBar(Side.LEFT);
        assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT), "Pinned-open sidebar change should be blocked while locked");

        snapFX.setLocked(false);
        snapFX.collapsePinnedSideBar(Side.LEFT);
        assertFalse(snapFX.isSideBarPinnedOpen(Side.LEFT));
    }

    @Test
    void testSideBarPanelWidthApiValidatesAndAllowsChangesWhileLocked() {
        assertEquals(DockGraph.DEFAULT_SIDE_BAR_PANEL_WIDTH, snapFX.getSideBarPanelWidth(Side.LEFT), 0.0001);

        snapFX.setSideBarPanelWidth(Side.LEFT, 360.0);
        assertEquals(360.0, snapFX.getSideBarPanelWidth(Side.LEFT), 0.0001);

        snapFX.setLocked(true);
        snapFX.setSideBarPanelWidth(Side.LEFT, 340.0);
        assertEquals(340.0, snapFX.getSideBarPanelWidth(Side.LEFT), 0.0001);

        snapFX.setSideBarPanelWidth(Side.LEFT, Double.NaN);
        snapFX.setSideBarPanelWidth(Side.LEFT, -5.0);
        snapFX.setSideBarPanelWidth(null, 220.0);
        assertEquals(340.0, snapFX.getSideBarPanelWidth(Side.LEFT), 0.0001);
    }

    @Test
    void testSaveLoadRoundTripPreservesPinnedSideBarsViaSnapFxApi() throws DockLayoutLoadException {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode sideTool = new DockNode("sideTool", new Label("Side Tool"), "Side Tool");

        snapFX.setNodeFactory(this::createFactoryNode);
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(sideTool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(sideTool, Side.RIGHT);
        snapFX.collapsePinnedSideBar(Side.RIGHT);
        snapFX.setSideBarPanelWidth(Side.LEFT, 345.0);
        snapFX.setSideBarPanelWidth(Side.RIGHT, 288.0);

        String json = snapFX.saveLayout();

        SnapFX restored = new SnapFX();
        restored.setNodeFactory(this::createFactoryNode);
        restored.loadLayout(json);

        assertEquals(1, restored.getSideBarNodes(Side.RIGHT).size());
        DockNode restoredPinnedNode = restored.getSideBarNodes(Side.RIGHT).getFirst();
        assertEquals("sideTool", restoredPinnedNode.getDockNodeId());
        assertFalse(restored.isSideBarPinnedOpen(Side.RIGHT));
        assertFalse(isInGraph(restored, restoredPinnedNode));
        assertEquals(345.0, restored.getSideBarPanelWidth(Side.LEFT), 0.0001);
        assertEquals(288.0, restored.getSideBarPanelWidth(Side.RIGHT), 0.0001);

        DockNode restoredMainNode = assertInstanceOf(DockNode.class, restored.getDockGraph().getRoot());
        assertEquals("main", restoredMainNode.getDockNodeId());
    }

    @Test
    void testBuildLayoutShowsCollapsedSideBarStripWithoutPinnedPanel() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");

        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.collapsePinnedSideBar(Side.LEFT);

        Node root = snapFX.buildLayout();

        assertTrue(countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_STRIP) >= 1);
        assertEquals(0, countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED));
        assertEquals(0, countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_ICON_BUTTON_ACTIVE));
    }

    @Test
    void testBuildLayoutShowsPinnedSideBarPanelWhenSideBarIsPinnedOpen() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");

        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.pinOpenSideBar(Side.LEFT);

        Node root = snapFX.buildLayout();

        assertTrue(countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_STRIP) >= 1);
        assertTrue(countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL) >= 1);
        assertTrue(countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED) >= 1);
        assertTrue(countNodesWithStyleClass(root, DockThemeStyleClasses.DOCK_SIDEBAR_ICON_BUTTON_ACTIVE) >= 1);
    }

    @Test
    void testPinnedSideBarActiveIconClickCollapsesPanelByDefault() {
        runOnFxThreadAndWait(() -> {
            DockNode main = new DockNode("main", new Label("Main"), "Main");
            DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");

            snapFX.dock(main, null, DockPosition.CENTER);
            snapFX.dock(tool, main, DockPosition.RIGHT);
            snapFX.pinToSideBar(tool, Side.LEFT);
            snapFX.pinOpenSideBar(Side.LEFT);
            snapFX.buildLayout(); // Seeds sidebar selection state used by the icon-click handler

            assertTrue(snapFX.isCollapsePinnedSideBarOnActiveIconClick());
            assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT));

            invokeSideBarIconClick(snapFX, Side.LEFT, tool);

            assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT), "Pin mode should be preserved while the pinned panel is temporarily collapsed");
            Node rootAfterCollapse = snapFX.buildLayout();
            assertEquals(0, countNodesWithStyleClass(rootAfterCollapse, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED));
            assertEquals(0, countNodesWithStyleClass(rootAfterCollapse, DockThemeStyleClasses.DOCK_SIDEBAR_ICON_BUTTON_ACTIVE));

            invokeSideBarIconClick(snapFX, Side.LEFT, tool);

            Node rootAfterReopen = snapFX.buildLayout();
            assertTrue(countNodesWithStyleClass(rootAfterReopen, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED) >= 1);
        });
    }

    @Test
    void testPinnedSideBarActiveIconClickCanStayOpenWhenConfigured() {
        runOnFxThreadAndWait(() -> {
            DockNode main = new DockNode("main", new Label("Main"), "Main");
            DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");

            snapFX.dock(main, null, DockPosition.CENTER);
            snapFX.dock(tool, main, DockPosition.RIGHT);
            snapFX.pinToSideBar(tool, Side.LEFT);
            snapFX.pinOpenSideBar(Side.LEFT);
            snapFX.setCollapsePinnedSideBarOnActiveIconClick(false);
            snapFX.buildLayout(); // Seeds sidebar selection state used by the icon-click handler

            invokeSideBarIconClick(snapFX, Side.LEFT, tool);

            assertFalse(snapFX.isCollapsePinnedSideBarOnActiveIconClick());
            assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT));
            Node rootAfterClick = snapFX.buildLayout();
            assertTrue(countNodesWithStyleClass(rootAfterClick, DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED) >= 1);
        });
    }

    @Test
    void testRestoreFromSideBarUsesNeighborFallbackWhenTabbedParentCollapsed() {
        DockNode firstTab = new DockNode("firstTab", new Label("First"), "First");
        DockNode secondTab = new DockNode("secondTab", new Label("Second"), "Second");

        snapFX.dock(firstTab, null, DockPosition.CENTER);
        snapFX.dock(secondTab, firstTab, DockPosition.CENTER);

        assertInstanceOf(DockTabPane.class, snapFX.getDockGraph().getRoot());

        snapFX.pinToSideBar(secondTab, Side.RIGHT);
        assertInstanceOf(DockNode.class, snapFX.getDockGraph().getRoot(), "Single remaining tab should flatten after pin");

        snapFX.restoreFromSideBar(secondTab);

        DockTabPane restoredTabs = assertInstanceOf(DockTabPane.class, snapFX.getDockGraph().getRoot());
        assertEquals(2, restoredTabs.getChildren().size());
        assertTrue(restoredTabs.getChildren().contains(firstTab));
        assertTrue(restoredTabs.getChildren().contains(secondTab));
    }

    @Test
    void testSidebarDropAtScenePointPinsDockedNodeAtExactInsertIndex() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode toolA = new DockNode("toolA", new Label("Tool A"), "Tool A");
        DockNode toolB = new DockNode("toolB", new Label("Tool B"), "Tool B");

        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(toolA, main, DockPosition.RIGHT);
        snapFX.dock(toolB, main, DockPosition.BOTTOM);
        snapFX.pinToSideBar(toolA, Side.LEFT);
        snapFX.pinToSideBar(toolB, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        List<Button> iconButtons = findSideBarIconButtons(leftStrip);
        assertEquals(2, iconButtons.size());

        Bounds firstBounds = iconButtons.get(0).localToScene(iconButtons.get(0).getBoundsInLocal());
        Bounds secondBounds = iconButtons.get(1).localToScene(iconButtons.get(1).getBoundsInLocal());
        double sceneX = (firstBounds.getMinX() + firstBounds.getMaxX()) / 2.0;
        double sceneY = (firstBounds.getMaxY() + secondBounds.getMinY()) / 2.0;

        main.setMinimizable(false);
        assertFalse(tryDropIntoSideBarAtScenePoint(snapFX, main, sceneX, sceneY));
        assertTrue(isInGraph(snapFX, main));
        main.setMinimizable(true);
        assertTrue(tryDropIntoSideBarAtScenePoint(snapFX, main, sceneX, sceneY));
        assertEquals(List.of(toolA, main, toolB), List.copyOf(snapFX.getSideBarNodes(Side.LEFT)));
        assertTrue(snapFX.isPinnedToSideBar(main));
        assertFalse(isInGraph(snapFX, main));
    }

    @Test
    void testSidebarDropAtScenePointReordersPinnedNodeWithinStrip() {
        DockNode toolA = new DockNode("toolA", new Label("Tool A"), "Tool A");
        DockNode toolB = new DockNode("toolB", new Label("Tool B"), "Tool B");
        DockNode toolC = new DockNode("toolC", new Label("Tool C"), "Tool C");

        snapFX.pinToSideBar(toolA, Side.LEFT);
        snapFX.pinToSideBar(toolB, Side.LEFT);
        snapFX.pinToSideBar(toolC, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        List<Button> iconButtons = findSideBarIconButtons(leftStrip);
        assertEquals(3, iconButtons.size());

        Button lastButton = iconButtons.getLast();
        Bounds lastBounds = lastButton.localToScene(lastButton.getBoundsInLocal());
        double sceneX = (lastBounds.getMinX() + lastBounds.getMaxX()) / 2.0;
        double sceneY = lastBounds.getMaxY() + 8.0;

        assertTrue(tryDropIntoSideBarAtScenePoint(snapFX, toolB, sceneX, sceneY));
        assertEquals(List.of(toolA, toolC, toolB), List.copyOf(snapFX.getSideBarNodes(Side.LEFT)));
    }

    @Test
    void testSidebarStripIconButtonsExposeDragHandlersForDnDSourceParity() {
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.pinToSideBar(tool, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        Button iconButton = assertDoesNotThrow(() -> findSideBarIconButtons(leftStrip).getFirst());

        assertNotNull(iconButton.getOnMousePressed());
        assertNotNull(iconButton.getOnMouseDragged());
        assertNotNull(iconButton.getOnMouseReleased());
    }

    @Test
    void testSidebarStripIconContextMenuCanMovePinnedNodeToOtherSide() {
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.pinToSideBar(tool, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        Button iconButton = assertDoesNotThrow(() -> findSideBarIconButtons(leftStrip).getFirst());
        ContextMenu contextMenu = iconButton.getContextMenu();
        assertNotNull(contextMenu);

        invokeContextMenuOnShowing(contextMenu);
        MenuItem moveLeftItem = findMenuItem(contextMenu, "Move to Left Sidebar");
        MenuItem moveRightItem = findMenuItem(contextMenu, "Move to Right Sidebar");
        assertNotNull(moveLeftItem);
        assertNotNull(moveRightItem);
        assertTrue(moveLeftItem.getGraphic().getStyleClass().contains("dock-control-icon-sidebar-left"));
        assertTrue(moveRightItem.getGraphic().getStyleClass().contains("dock-control-icon-sidebar-right"));
        assertTrue(moveLeftItem.isDisable());
        assertFalse(moveRightItem.isDisable());

        moveRightItem.fire();

        assertEquals(Side.RIGHT, snapFX.getPinnedSide(tool));
        assertTrue(snapFX.getSideBarNodes(Side.LEFT).isEmpty());
        assertEquals(List.of(tool), List.copyOf(snapFX.getSideBarNodes(Side.RIGHT)));
    }

    @Test
    void testSidebarStripIconContextMenuSupportsRestoreAndPinPanelActions() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        Button iconButton = assertDoesNotThrow(() -> findSideBarIconButtons(leftStrip).getFirst());
        ContextMenu contextMenu = iconButton.getContextMenu();
        assertNotNull(contextMenu);

        invokeContextMenuOnShowing(contextMenu);
        MenuItem pinPanelItem = findMenuItem(contextMenu, "Pin Sidebar Panel");
        MenuItem restoreItem = findMenuItem(contextMenu, "Restore from Sidebar");
        assertNotNull(pinPanelItem);
        assertNotNull(restoreItem);

        pinPanelItem.fire();
        assertTrue(snapFX.isSideBarPinnedOpen(Side.LEFT));

        restoreItem.fire();
        assertFalse(snapFX.isPinnedToSideBar(tool));
        assertTrue(isInGraph(snapFX, tool));
    }

    @Test
    void testSidebarPanelHeaderContextMenuExistsAndIsLockAware() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.pinOpenSideBar(Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        Node headerNode = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_HEADER);
        assertInstanceOf(javafx.scene.layout.HBox.class, headerNode);
        ContextMenu contextMenu = readContextMenuFromNodeProperties(headerNode);
        assertNotNull(contextMenu);

        invokeContextMenuOnShowing(contextMenu);
        MenuItem restoreItem = findMenuItem(contextMenu, "Restore from Sidebar");
        MenuItem moveRightItem = findMenuItem(contextMenu, "Move to Right Sidebar");
        MenuItem pinPanelItem = findMenuItem(contextMenu, "Unpin Sidebar Panel");
        assertNotNull(restoreItem);
        assertNotNull(moveRightItem);
        assertNotNull(pinPanelItem);
        assertFalse(restoreItem.isDisable());
        assertFalse(moveRightItem.isDisable());
        assertFalse(pinPanelItem.isDisable());

        snapFX.setLocked(true);
        invokeContextMenuOnShowing(contextMenu);

        assertTrue(restoreItem.isDisable());
        assertTrue(moveRightItem.isDisable());
        assertTrue(pinPanelItem.isDisable());
    }

    @Test
    void testPinnedSideBarPanelUsesConfiguredWidthAndRendersResizeHandle() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.setSideBarPanelWidth(Side.LEFT, 420.0);
        snapFX.pinOpenSideBar(Side.LEFT);

        Scene pinnedScene = new Scene(snapFX.buildLayout(), 800, 600);
        pinnedScene.getRoot().applyCss();
        pinnedScene.getRoot().layout();

        Node pinnedPanel = findNodeWithStyleClass(pinnedScene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED);
        assertInstanceOf(javafx.scene.layout.VBox.class, pinnedPanel);
        assertEquals(420.0, ((javafx.scene.layout.VBox) pinnedPanel).getPrefWidth(), 0.0001);
        assertNotNull(findNodeWithStyleClass(pinnedScene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_RESIZE_HANDLE));
    }

    @Test
    void testOverlaySideBarPanelUsesConfiguredWidthAndRendersResizeHandle() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.setSideBarPanelWidth(Side.LEFT, 420.0);
        // Prebuilding here can schedule an async sidebar rebuild via icon-click handling and race the next buildLayout().
        invokeSideBarIconClick(snapFX, Side.LEFT, tool);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        Node overlayPanel = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_OVERLAY);
        assertInstanceOf(javafx.scene.layout.VBox.class, overlayPanel);
        assertEquals(420.0, ((javafx.scene.layout.VBox) overlayPanel).getPrefWidth(), 0.0001);

        Node overlayHost = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_OVERLAY_HOST);
        assertInstanceOf(javafx.scene.layout.HBox.class, overlayHost);
        assertEquals(461.0, ((javafx.scene.layout.HBox) overlayHost).getPrefWidth(), 0.5);
        assertNotNull(findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_RESIZE_HANDLE));
    }

    @Test
    void testRightOverlaySideBarResizeHandleIsPickableAndUpdatesWidth() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.RIGHT);
        snapFX.setSideBarPanelWidth(Side.RIGHT, 300.0);
        // Keep rootContainer uninitialized until the final scene build to avoid async rebuild races in CI.
        invokeSideBarIconClick(snapFX, Side.RIGHT, tool);

        Scene scene = new Scene(snapFX.buildLayout(), 1000, 700);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        Node handle = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_RESIZE_HANDLE);
        assertNotNull(handle);

        Bounds handleBounds = handle.localToScene(handle.getBoundsInLocal());
        double centerSceneX = (handleBounds.getMinX() + handleBounds.getMaxX()) / 2.0;
        double centerSceneY = (handleBounds.getMinY() + handleBounds.getMaxY()) / 2.0;

        Node overlayPanel = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_OVERLAY);
        assertNotNull(overlayPanel);
        assertTrue(handle.isPickOnBounds());
        assertTrue(handle.getViewOrder() < overlayPanel.getViewOrder());

        double startWidth = snapFX.getSideBarPanelWidth(Side.RIGHT);
        Event.fireEvent(handle, createMouseEvent(handle, handle, MouseEvent.MOUSE_PRESSED, centerSceneX, centerSceneY, centerSceneX, centerSceneY));
        Event.fireEvent(handle, createMouseEvent(handle, handle, MouseEvent.MOUSE_DRAGGED, centerSceneX - 40.0, centerSceneY, centerSceneX - 40.0, centerSceneY));
        Event.fireEvent(handle, createMouseEvent(handle, handle, MouseEvent.MOUSE_RELEASED, centerSceneX - 40.0, centerSceneY, centerSceneX - 40.0, centerSceneY));

        assertTrue(snapFX.getSideBarPanelWidth(Side.RIGHT) > startWidth);
    }

    @Test
    void testSideBarPanelWidthIsRuntimeClampedByAvailableLayoutWidth() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);
        snapFX.pinOpenSideBar(Side.LEFT);
        snapFX.setSideBarPanelWidth(Side.LEFT, 1000.0);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        Node pinnedPanel = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_PANEL_PINNED);
        assertInstanceOf(javafx.scene.layout.VBox.class, pinnedPanel);
        assertEquals(480.0, ((javafx.scene.layout.VBox) pinnedPanel).getPrefWidth(), 0.5);
    }

    @Test
    void testSidebarDropPreviewLineIsShownForStripHoverAndClearedOutsideStrip() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode toolA = new DockNode("toolA", new Label("Tool A"), "Tool A");
        DockNode toolB = new DockNode("toolB", new Label("Tool B"), "Tool B");

        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(toolA, main, DockPosition.RIGHT);
        snapFX.dock(toolB, main, DockPosition.BOTTOM);
        snapFX.pinToSideBar(toolA, Side.LEFT);
        snapFX.pinToSideBar(toolB, Side.LEFT);

        Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
        scene.getRoot().applyCss();
        scene.getRoot().layout();

        javafx.scene.layout.VBox leftStrip = findSideBarStrip(scene.getRoot(), Side.LEFT);
        assertNotNull(leftStrip);
        List<Button> iconButtons = findSideBarIconButtons(leftStrip);
        assertEquals(2, iconButtons.size());

        Bounds firstBounds = iconButtons.get(0).localToScene(iconButtons.get(0).getBoundsInLocal());
        Bounds secondBounds = iconButtons.get(1).localToScene(iconButtons.get(1).getBoundsInLocal());
        double stripSceneX = (firstBounds.getMinX() + firstBounds.getMaxX()) / 2.0;
        double betweenSceneY = (firstBounds.getMaxY() + secondBounds.getMinY()) / 2.0;

        assertTrue(updateSideBarDropPreviewAtScenePoint(snapFX, main, stripSceneX, betweenSceneY));
        Node previewLine = findNodeWithStyleClass(scene.getRoot(), DockThemeStyleClasses.DOCK_SIDEBAR_DROP_INSERT_LINE);
        assertNotNull(previewLine);
        assertTrue(previewLine.isVisible());

        assertFalse(updateSideBarDropPreviewAtScenePoint(snapFX, main, 400.0, 300.0));
        assertFalse(previewLine.isVisible());
    }

    @ParameterizedTest
    @ValueSource(strings = {"AnchorPane", "BorderPane", "StackPane", "GridPane", "HBox", "VBox",
        "FlowPane", "TilePane", "Pane", "ScrollPane", "SplitPane", "TabPane", "TitledPane",
        "scaled", "repeat", "lateScene", "replaceScene", "replaceRoot", "existingScene"})
    void testEmbeddedDropZones(String host) {
        runOnFxThreadAndWait(() -> {
            Stage stage = new Stage();
            DockDragService drag = snapFX.getDragService();
            try {
                DockNode left = new DockNode(new Label("Left"), "Left");
                DockNode right = new DockNode(new Label("Right"), "Right");
                snapFX.getDockGraph().setRoot(left);
                snapFX.getDockGraph().dock(right, left, DockPosition.RIGHT);
                if (host.equals("existingScene")) {
                    DockNode output = new DockNode(new Label("Output"), "Output");
                    DockNode service = new DockNode(new Label("Service"), "Service");
                    snapFX.getDockGraph().dock(output, left, DockPosition.BOTTOM);
                    snapFX.getDockGraph().dock(service, output, DockPosition.RIGHT);
                    stage.setScene(new Scene(new StackPane(new Label("Loading")), 700, 420));
                    stage.show();
                }
                snapFX.setDropVisualizationMode(DockDropVisualizationMode.ALL_ZONES);
                if (host.equals("lateScene")) snapFX.initialize(stage);
                Pane layout = (Pane) snapFX.buildLayout();
                layout.setPrefSize(540, 320);
                Parent root = embeddedHost(host, layout);
                attachEmbeddedLayout(host, stage, root);
                stage.show();
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                assertEmbeddedDrag(layout, left, right, drag);
            } finally {
                drag.cancelDrag();
                stage.close();
            }
        });
    }

    private Parent embeddedHost(String host, Pane layout) {
        AnchorPane anchor = new AnchorPane(layout);
        AnchorPane.setTopAnchor(layout, 0.0);
        AnchorPane.setBottomAnchor(layout, 0.0);
        AnchorPane.setLeftAnchor(layout, 0.0);
        AnchorPane.setRightAnchor(layout, 0.0);
        return switch (host) {
            case "AnchorPane" -> anchor;
            case "TabPane" -> new TabPane(new Tab("Dock", anchor));
            case "TitledPane" -> new TitledPane("Dock", anchor);
            case "scaled" -> {
                anchor.setScaleX(0.85);
                anchor.setTranslateX(24);
                yield anchor;
            }
            case "BorderPane" -> new BorderPane(anchor);
            case "StackPane" -> new StackPane(anchor);
            case "GridPane" -> {
                GridPane grid = new GridPane();
                grid.add(anchor, 0, 0);
                yield grid;
            }
            case "HBox" -> new HBox(anchor);
            case "VBox" -> new VBox(anchor);
            case "FlowPane" -> new FlowPane(anchor);
            case "TilePane" -> new TilePane(anchor);
            case "Pane" -> new Pane(anchor);
            case "ScrollPane" -> new ScrollPane(anchor);
            case "SplitPane" -> new SplitPane(anchor);
            default -> new BorderPane(anchor, new Label("Toolbar"), null, null, new Label("Navigation"));
        };
    }

    private void attachEmbeddedLayout(String host, Stage stage, Parent root) {
        switch (host) {
            case "existingScene" -> {
                StackPane shell = (StackPane) stage.getScene().getRoot();
                shell.getChildren().setAll(root);
                snapFX.initialize(stage);
                assertSame(shell, stage.getScene().getRoot());
                return;
            }
            case "replaceScene", "replaceRoot" -> {
                stage.setScene(new Scene(new StackPane(), 700, 420));
                snapFX.initialize(stage);
                if (host.equals("replaceRoot")) {
                    stage.getScene().setRoot(root);
                } else {
                    stage.setScene(new Scene(root, 700, 420));
                }
            }
            case "lateScene" -> stage.setScene(new Scene(root, 700, 420));
            default -> {
                stage.setScene(new Scene(root, 700, 420));
                snapFX.initialize(stage);
                if (host.equals("repeat")) snapFX.initialize(stage);
            }
        }
        assertSame(root, stage.getScene().getRoot());
    }

    private void assertEmbeddedDrag(Pane layout, DockNode left, DockNode right, DockDragService drag) {
        Node target = snapFX.getLayoutEngine().getViewForElement(right);
        Bounds screen = target.localToScreen(target.getLayoutBounds());
        double x = screen.getCenterX(), y = screen.getCenterY();
        drag.startDrag(left, createMouseEvent(layout, layout, MouseEvent.MOUSE_PRESSED, 0, 0, x - 100, y));
        drag.updateDrag(createMouseEvent(layout, layout, MouseEvent.MOUSE_DRAGGED, 100, 0, x, y));
        assertSame(right, drag.getCurrentDrag().getDropTarget());
        List<Node> overlays = layout.getChildren().stream()
            .filter(child -> !child.isManaged() && child.isMouseTransparent() && child.isVisible()).toList();
        assertEquals(2, overlays.size());
        for (Node overlay : overlays) {
            assertTrue(((Parent) overlay).getChildrenUnmodifiable().stream()
                .anyMatch(shape -> shape.isVisible() && shape.localToScreen(shape.getBoundsInLocal()).contains(x, y)),
                "Expected a visible drop rectangle at the target");
        }
        for (DockDropVisualizationMode mode : DockDropVisualizationMode.values()) {
            snapFX.setDropVisualizationMode(mode);
            drag.updateDrag(createMouseEvent(layout, layout, MouseEvent.MOUSE_DRAGGED, 100, 0, x, y));
            int expected = switch (mode) {
                case OFF -> 0;
                case ACTIVE_ONLY -> 1;
                default -> 2;
            };
            assertEquals(expected, overlays.stream().filter(Node::isVisible).count(), mode.name());
            assertSame(right, drag.getCurrentDrag().getDropTarget());
        }
        drag.endDrag(null);
        assertInstanceOf(DockTabPane.class, right.getParent());
        assertSame(right.getParent(), left.getParent());
        assertTrue(overlays.stream().noneMatch(Node::isVisible));
    }

    @Test
    void testDropOverlaysSurviveLayoutRebuildWhenLayoutIsSceneRoot() {
        AtomicReference<Scene> sceneRef = new AtomicReference<>();
        AtomicReference<List<Node>> overlaysRef = new AtomicReference<>();

        runOnFxThreadAndWait(() -> {
            DockNode left = snapFX.dock(new Label("Left"), "Left");
            DockNode right = snapFX.dock(new Label("Right"), "Right");
            Scene scene = new Scene(snapFX.buildLayout());
            Stage stage = new Stage();
            stage.setScene(scene);
            snapFX.initialize(stage);

            List<Node> overlays = scene.getRoot().getChildrenUnmodifiable().stream()
                .filter(child -> !child.isManaged() && child.isMouseTransparent())
                .toList();
            assertEquals(2, overlays.size(), "Expected drop zones and the active drop indicator");
            sceneRef.set(scene);
            overlaysRef.set(overlays);

            invokeResolvedDropRequest(snapFX, new DockDragService.DropRequest(right, left, DockPosition.LEFT, null));
            DockSplitPane split = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
            assertSame(right, split.getChildren().getFirst());
        });

        // The layout rebuild is queued on the JavaFX thread by the graph change.
        runOnFxThreadAndWait(() -> {
            Scene scene = sceneRef.get();
            for (Node overlay : overlaysRef.get()) {
                assertSame(scene.getRoot(), overlay.getParent(), "Drop overlay was detached during the rebuild");
            }
        });
    }

    @Test
    void testResolvedDropRequestUnpinsSidebarNodeBeforeDockingToMainLayout() {
        DockNode left = new DockNode("left", new Label("Left"), "Left");
        DockNode right = new DockNode("right", new Label("Right"), "Right");

        snapFX.dock(left, null, DockPosition.CENTER);
        snapFX.dock(right, left, DockPosition.RIGHT);
        snapFX.pinToSideBar(left, Side.LEFT);

        invokeResolvedDropRequest(
            snapFX,
            new DockDragService.DropRequest(left, right, DockPosition.LEFT, null)
        );

        assertFalse(snapFX.isPinnedToSideBar(left));
        DockSplitPane split = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
        assertEquals(left, split.getChildren().getFirst());
        assertEquals(right, split.getChildren().getLast());
    }

    @Test
    void testResolvedDropRequestDocksFloatingNodeIntoEmptyMainLayout() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        snapFX.dock(main, null, DockPosition.CENTER);

        DockFloatingWindow floatingWindow = snapFX.floatNode(main);
        assertNull(snapFX.getDockGraph().getRoot());
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(floatingWindow.containsNode(main));

        invokeResolvedDropRequest(
            snapFX,
            new DockDragService.DropRequest(main, null, DockPosition.CENTER, null)
        );

        assertSame(main, snapFX.getDockGraph().getRoot());
        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testNonFloatableNodeCanStillBeDraggedToSidebar() {
        runOnFxThreadAndWait(() -> {
            DockNode node = snapFX.dock(new Label("Main"), "Main");
            node.setFloatable(false);
            snapFX.setSideBarMode(DockSideBarMode.ALWAYS);
            Stage stage = new Stage();
            Scene scene = new Scene(snapFX.buildLayout(), 800, 600);
            stage.setScene(scene);
            stage.show();
            try {
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                Node strip = findSideBarStrip(scene.getRoot(), Side.LEFT);
                assertNotNull(strip);
                Bounds bounds = strip.localToScreen(strip.getBoundsInLocal());
                assertNotNull(bounds);

                assertTrue(requestFloatDetach(snapFX, node, bounds.getCenterX(), bounds.getCenterY()));
                assertEquals(List.of(node), List.copyOf(snapFX.getSideBarNodes(Side.LEFT)));
                assertTrue(snapFX.getFloatingWindows().isEmpty());
            } finally {
                stage.close();
            }
        });
    }

    @Test
    void testNonFloatableNodeCannotOpenNewWindowByDragging() {
        DockNode node = snapFX.dock(new Label("Main"), "Main");
        node.setFloatable(false);

        requestFloatDetach(snapFX, node, -10_000.0, -10_000.0);

        assertSame(node, snapFX.getDockGraph().getRoot());
        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testExplicitFloatCanStillOpenWindowForNonFloatableNode() {
        DockNode node = snapFX.dock(new Label("Main"), "Main");
        node.setFloatable(false);

        DockFloatingWindow window = snapFX.floatNode(node);

        assertNotNull(window);
        assertTrue(window.containsNode(node));
        assertFalse(node.isFloatable());
    }

    @Test
    void testUnresolvedDropRequestCanFloatPinnedSidebarNode() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");

        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(tool, main, DockPosition.RIGHT);
        snapFX.pinToSideBar(tool, Side.LEFT);

        invokeUnresolvedDropRequest(
            snapFX,
            new DockDragService.FloatDetachRequest(tool, -10_000.0, -10_000.0)
        );

        assertFalse(snapFX.isPinnedToSideBar(tool));
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(snapFX.getFloatingWindows().getFirst().getDockNodes().contains(tool));
    }

    @Test
    void testSaveLayoutWithFloatingWindowIncludesSnapshotSection() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat, 420.0, 210.0);
        floatingWindow.setPreferredSize(640.0, 420.0);

        String json = snapFX.saveLayout();

        assertTrue(json.contains("\"mainLayout\""));
        assertTrue(json.contains("\"floatingWindows\""));
        assertTrue(json.contains("\"layout\""));
        assertTrue(json.contains("\"alwaysOnTop\""));
    }

    @Test
    void testSaveLoadRoundTripRestoresFloatingWindowBoundsAndNode() throws DockLayoutLoadException {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.setNodeFactory(this::createFactoryNode);
        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);

        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat, 333.0, 144.0);
        floatingWindow.setPreferredSize(610.0, 390.0);
        snapFX.setFloatingWindowAlwaysOnTop(floatingWindow, false);

        String json = snapFX.saveLayout();

        SnapFX restored = new SnapFX();
        restored.setNodeFactory(this::createFactoryNode);
        restored.loadLayout(json);

        assertEquals(1, restored.getFloatingWindows().size());
        DockFloatingWindow restoredWindow = restored.getFloatingWindows().get(0);
        assertEquals(333.0, restoredWindow.getPreferredX(), 0.0001);
        assertEquals(144.0, restoredWindow.getPreferredY(), 0.0001);
        assertEquals(610.0, restoredWindow.getPreferredWidth(), 0.0001);
        assertEquals(390.0, restoredWindow.getPreferredHeight(), 0.0001);
        assertFalse(restoredWindow.isAlwaysOnTop());

        List<DockNode> floatingNodes = restoredWindow.getDockNodes();
        assertEquals(1, floatingNodes.size());
        assertEquals("nodeFloat", floatingNodes.get(0).getDockNodeId());
        assertFalse(isInGraph(restored, floatingNodes.get(0)));

        DockNode restoredMainNode = assertInstanceOf(DockNode.class, restored.getDockGraph().getRoot());
        assertEquals("nodeMain", restoredMainNode.getDockNodeId());
    }

    @Test
    void testLoadLayoutRemainsCompatibleWithLegacyMainLayoutJson() throws DockLayoutLoadException {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeRight = new DockNode("nodeRight", new Label("Right"), "Right");

        snapFX.setNodeFactory(this::createFactoryNode);
        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeRight, nodeMain, DockPosition.RIGHT);

        String legacyJson = snapFX.saveLayout();
        assertFalse(legacyJson.contains("\"mainLayout\""));

        SnapFX restored = new SnapFX();
        restored.setNodeFactory(this::createFactoryNode);
        restored.loadLayout(legacyJson);

        assertTrue(restored.getFloatingWindows().isEmpty());
        assertNotNull(restored.getDockGraph().getRoot());
    }

    @Test
    void testSaveLoadRoundTripRestoresComplexFloatingSubtrees() throws DockLayoutLoadException {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloatA = new DockNode("nodeFloatA", new Label("Float A"), "Float A");
        DockNode nodeFloatATab = new DockNode("nodeFloatATab", new Label("Float A Tab"), "Float A Tab");
        DockNode nodeFloatSplit = new DockNode("nodeFloatSplit", new Label("Float Split"), "Float Split");
        DockNode nodeFloatB = new DockNode("nodeFloatB", new Label("Float B"), "Float B");
        DockNode nodeFloatBTab = new DockNode("nodeFloatBTab", new Label("Float B Tab"), "Float B Tab");

        snapFX.setNodeFactory(this::createFactoryNode);
        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloatA, nodeMain, DockPosition.RIGHT);
        snapFX.dock(nodeFloatB, nodeMain, DockPosition.BOTTOM);

        DockFloatingWindow windowA = snapFX.floatNode(nodeFloatA, 280.0, 160.0);
        windowA.dockNode(nodeFloatATab, nodeFloatA, DockPosition.CENTER, null);
        windowA.dockNode(nodeFloatSplit, nodeFloatA, DockPosition.RIGHT, null);
        DockTabPane tabPaneA = findFirstTabPane(windowA.getDockGraph().getRoot());
        assertNotNull(tabPaneA);
        tabPaneA.setSelectedIndex(1);

        DockFloatingWindow windowB = snapFX.floatNode(nodeFloatB, 760.0, 220.0);
        windowB.dockNode(nodeFloatBTab, nodeFloatB, DockPosition.CENTER, null);
        DockTabPane tabPaneB = assertInstanceOf(DockTabPane.class, windowB.getDockGraph().getRoot());
        tabPaneB.setSelectedIndex(1);

        String json = snapFX.saveLayout();

        SnapFX restored = new SnapFX();
        restored.setNodeFactory(this::createFactoryNode);
        restored.loadLayout(json);

        assertEquals(2, restored.getFloatingWindows().size());

        List<List<String>> floatingNodeIds = restored.getFloatingWindows().stream()
            .map(window -> window.getDockNodes().stream()
                .map(DockNode::getDockNodeId)
                .sorted()
                .toList())
            .toList();

        assertTrue(floatingNodeIds.contains(List.of("nodeFloatA", "nodeFloatATab", "nodeFloatSplit")));
        assertTrue(floatingNodeIds.contains(List.of("nodeFloatB", "nodeFloatBTab")));

        for (DockFloatingWindow restoredWindow : restored.getFloatingWindows()) {
            DockTabPane restoredTabPane = findFirstTabPane(restoredWindow.getDockGraph().getRoot());
            assertNotNull(restoredTabPane);
            assertEquals(1, restoredTabPane.getSelectedIndex());
        }

        DockNode restoredMainNode = assertInstanceOf(DockNode.class, restored.getDockGraph().getRoot());
        assertEquals("nodeMain", restoredMainNode.getDockNodeId());
        assertFalse(containsDockNodeId(restored.getDockGraph().getRoot(), "nodeFloatA"));
        assertFalse(containsDockNodeId(restored.getDockGraph().getRoot(), "nodeFloatB"));
    }

    @Test
    void testLoadLayoutCreatesEachPanelOnlyOnce() throws DockLayoutLoadException {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode floating = new DockNode("floating", new Label("Floating"), "Floating");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(floating, main, DockPosition.RIGHT);
        snapFX.floatNode(floating);
        SnapFX restored = new SnapFX();
        AtomicInteger calls = new AtomicInteger();
        restored.setNodeFactory(id -> {
            calls.incrementAndGet();
            return createFactoryNode(id);
        });
        restored.loadLayout(snapFX.saveLayout());
        assertEquals(2, calls.get());
        assertEquals(1, restored.getFloatingWindows().size());
        snapFX.closeFloatingWindows(false);
        restored.loadLayout(snapFX.saveLayout());
        assertEquals(3, calls.get());
        assertTrue(restored.getFloatingWindows().isEmpty());
    }

    @Test
    void testLoadLayoutReportsFactoryFailureWithoutReplacingWindows() {
        DockNode main = new DockNode("main", new Label("Main"), "Main");
        DockNode floating = new DockNode("floating", new Label("Floating"), "Floating");
        snapFX.dock(main, null, DockPosition.CENTER);
        snapFX.dock(floating, main, DockPosition.RIGHT);
        DockFloatingWindow window = snapFX.floatNode(floating);
        String json = snapFX.saveLayout();
        var failure = new IllegalArgumentException("Factory failed");
        for (String failingId : List.of("main", "floating")) {
            snapFX.setNodeFactory(id -> {
                if (failingId.equals(id)) {
                    throw failure;
                }
                return createFactoryNode(id);
            });
            var error = assertThrows(DockLayoutLoadException.class, () -> snapFX.loadLayout(json));
            assertSame(failure, error.getCause());
            assertEquals(failingId.equals("main") ? "$.mainLayout.root" : "$.floatingWindows[0].layout.root",
                error.getLocation());
            assertSame(main, snapFX.getDockGraph().getRoot());
            assertSame(window, snapFX.getFloatingWindows().getFirst());
        }
    }

    @Test
    void testLoadLayoutRejectsMissingFloatingLayoutBeforeReplacingRoot() {
        DockNode original = snapFX.dock(new Label("Original"), "Original");
        var error = assertThrows(DockLayoutLoadException.class, () -> snapFX.loadLayout(
            "{\"mainLayout\":{},\"floatingWindows\":[{}]}"));
        assertEquals("$.floatingWindows[0].layout", error.getLocation());
        assertSame(original, snapFX.getDockGraph().getRoot());
    }

    @Test
    void testLoadLayoutThrowsForInvalidFloatingSnapshotAndKeepsCurrentState() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        snapFX.floatNode(nodeFloat, 420.0, 210.0);

        String json = snapFX.saveLayout();
        JsonObject snapshot = JsonParser.parseString(json).getAsJsonObject();
        JsonArray floatingWindows = snapshot.getAsJsonArray("floatingWindows");
        JsonObject floatingLayout = floatingWindows.get(0).getAsJsonObject().getAsJsonObject("layout");
        floatingLayout.getAsJsonObject("root").remove("title");

        DockNode originalRoot = assertInstanceOf(DockNode.class, snapFX.getDockGraph().getRoot());
        int originalFloatingCount = snapFX.getFloatingWindows().size();

        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> snapFX.loadLayout(snapshot.toString())
        );

        assertEquals("$.floatingWindows[0].layout.root.title", exception.getLocation());
        assertTrue(exception.getMessage().contains("Missing required field"));
        assertSame(originalRoot, snapFX.getDockGraph().getRoot());
        assertEquals(originalFloatingCount, snapFX.getFloatingWindows().size());
    }

    @Test
    void testLoadLayoutWithUnknownDockNodeTypeCreatesPlaceholderInsteadOfThrowing() throws DockLayoutLoadException {
        String json = """
            {
              "mainLayout": {
                "locked": false,
                "layoutIdCounter": 9,
                "root": {
                  "id": "split-root",
                  "type": "DockSplitPane",
                  "orientation": "VERTICAL",
                  "children": [
                    {
                      "id": "dock-6",
                      "dockNodeId": "consolePanel!",
                      "type": "DockNode!!!",
                      "title": "Console",
                      "closeable": true
                    },
                    {
                      "id": "dock-5",
                      "dockNodeId": "tasks",
                      "type": "DockNode",
                      "title": "Tasks",
                      "closeable": true
                    }
                  ],
                  "dividerPositions": [
                    0.3
                  ]
                }
              },
              "floatingWindows": []
            }
            """;
        snapFX.setNodeFactory(nodeId -> "tasks".equals(nodeId) ? createFactoryNode(nodeId) : null);

        snapFX.loadLayout(json);

        DockSplitPane root = assertInstanceOf(DockSplitPane.class, snapFX.getDockGraph().getRoot());
        DockNode placeholderNode = assertInstanceOf(DockNode.class, root.getChildren().getFirst());
        assertEquals("consolePanel!", placeholderNode.getDockNodeId());
        Label placeholderLabel = assertInstanceOf(Label.class, placeholderNode.getContent());
        assertTrue(
            placeholderLabel.getText().contains("DockNode!!!"),
            "Unexpected placeholder text: " + placeholderLabel.getText()
        );
        assertTrue(
            placeholderLabel.getText().contains("$.root.children[0].type"),
            "Unexpected placeholder text: " + placeholderLabel.getText()
        );
    }

    @Test
    void testLoadLayoutThrowsForInvalidJsonAndKeepsCurrentLayout() {
        DockNode node = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node, null, DockPosition.CENTER);

        DockNode originalRoot = assertInstanceOf(DockNode.class, snapFX.getDockGraph().getRoot());

        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> snapFX.loadLayout("{ invalid")
        );

        assertTrue(exception.getMessage().contains("Invalid JSON syntax"));
        assertSame(originalRoot, snapFX.getDockGraph().getRoot());
    }

    @Test
    void testLoadLayoutThrowsForBlankContentAndKeepsCurrentLayout() {
        DockNode node = new DockNode("node1", new Label("Node 1"), "Node 1");
        snapFX.dock(node, null, DockPosition.CENTER);

        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> snapFX.loadLayout("   ")
        );

        assertTrue(exception.getMessage().contains("empty"));
        assertSame(node, snapFX.getDockGraph().getRoot());
    }

    @Test
    void testFloatingWindowsListIsStableAndNotifiesListeners() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);

        var floatingList = snapFX.getFloatingWindows();
        assertSame(floatingList, snapFX.getFloatingWindows());

        AtomicInteger additions = new AtomicInteger(0);
        floatingList.addListener((javafx.collections.ListChangeListener<DockFloatingWindow>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    additions.addAndGet(change.getAddedSize());
                }
            }
        });

        snapFX.floatNode(nodeFloat);

        assertEquals(1, additions.get());
        assertEquals(1, floatingList.size());
    }

    @Test
    void testCloseFloatingWindowsWithoutAttachClearsFloatingList() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        snapFX.floatNode(nodeFloat, 450.0, 250.0);

        assertEquals(1, snapFX.getFloatingWindows().size());

        snapFX.closeFloatingWindows(false);

        assertTrue(snapFX.getFloatingWindows().isEmpty());
    }

    @Test
    void testSetLockedPropagatesToFloatingWindowsAndBlocksClose() {
        DockNode nodeMain = new DockNode("nodeMain", new Label("Main"), "Main");
        DockNode nodeFloat = new DockNode("nodeFloat", new Label("Float"), "Float");

        snapFX.dock(nodeMain, null, DockPosition.CENTER);
        snapFX.dock(nodeFloat, nodeMain, DockPosition.RIGHT);
        DockFloatingWindow floatingWindow = snapFX.floatNode(nodeFloat);

        snapFX.setLocked(true);

        assertTrue(floatingWindow.getDockGraph().isLocked());
        floatingWindow.close();
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertTrue(snapFX.getHiddenNodes().isEmpty());

        snapFX.setLocked(false);
        assertFalse(floatingWindow.getDockGraph().isLocked());
        floatingWindow.close();
        assertTrue(snapFX.getFloatingWindows().isEmpty());
        assertTrue(snapFX.getHiddenNodes().contains(nodeFloat));
    }

    private TabPane buildRootTabPane(SnapFX framework) {
        var root = assertInstanceOf(javafx.scene.layout.StackPane.class, framework.buildLayout());
        TabPane tabPane = findFirstTabPaneInView(root);
        assertNotNull(tabPane);
        return tabPane;
    }

    private boolean requestFloatDetach(SnapFX framework, DockNode node, double screenX, double screenY) {
        try {
            Method requestFloatDetach = DockDragService.class.getDeclaredMethod(
                "requestFloatDetach",
                DockNode.class,
                double.class,
                double.class
            );
            requestFloatDetach.setAccessible(true);
            return (boolean) requestFloatDetach.invoke(framework.getDragService(), node, screenX, screenY);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to request float detach via drag service reflection: " + detail);
            return false;
        }
    }

    private void invokeSideBarIconClick(SnapFX framework, Side side, DockNode node) {
        try {
            Method method = SnapFX.class.getDeclaredMethod("onSideBarIconClicked", Side.class, DockNode.class);
            method.setAccessible(true);
            method.invoke(framework, side, node);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to invoke sidebar icon click handler via reflection: " + detail);
        }
    }

    private boolean tryDropIntoSideBarAtScenePoint(SnapFX framework, DockNode node, double sceneX, double sceneY) {
        try {
            Method method = SnapFX.class.getDeclaredMethod(
                "tryDropIntoSideBarAtScenePoint",
                DockNode.class,
                double.class,
                double.class
            );
            method.setAccessible(true);
            return (boolean) method.invoke(framework, node, sceneX, sceneY);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to invoke sidebar scene-point drop helper via reflection: " + detail);
            return false;
        }
    }

    private boolean updateSideBarDropPreviewAtScenePoint(SnapFX framework, DockNode node, double sceneX, double sceneY) {
        try {
            Method method = SnapFX.class.getDeclaredMethod(
                "updateSideBarDropPreviewAtScenePoint",
                DockNode.class,
                double.class,
                double.class
            );
            method.setAccessible(true);
            return (boolean) method.invoke(framework, node, sceneX, sceneY);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to invoke sidebar drop-preview helper via reflection: " + detail);
            return false;
        }
    }

    private void invokeResolvedDropRequest(SnapFX framework, DockDragService.DropRequest request) {
        try {
            Method method = SnapFX.class.getDeclaredMethod("handleResolvedDropRequest", DockDragService.DropRequest.class);
            method.setAccessible(true);
            method.invoke(framework, request);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to invoke resolved drop handler via reflection: " + detail);
        }
    }

    private void invokeUnresolvedDropRequest(SnapFX framework, DockDragService.FloatDetachRequest request) {
        try {
            Method method = SnapFX.class.getDeclaredMethod("handleUnresolvedDropRequest", DockDragService.FloatDetachRequest.class);
            method.setAccessible(true);
            method.invoke(framework, request);
        } catch (ReflectiveOperationException exception) {
            Throwable cause = exception.getCause();
            String detail = cause != null ? cause.toString() : exception.toString();
            fail("Failed to invoke unresolved drop handler via reflection: " + detail);
        }
    }

    private javafx.scene.layout.VBox findSideBarStrip(Node current, Side side) {
        if (current == null) {
            return null;
        }
        if (current instanceof javafx.scene.layout.VBox strip) {
            String sideStyle = side == Side.LEFT
                ? DockThemeStyleClasses.DOCK_SIDEBAR_STRIP_LEFT
                : DockThemeStyleClasses.DOCK_SIDEBAR_STRIP_RIGHT;
            if (strip.getStyleClass().contains(DockThemeStyleClasses.DOCK_SIDEBAR_STRIP)
                && strip.getStyleClass().contains(sideStyle)) {
                return strip;
            }
        }
        if (current instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                javafx.scene.layout.VBox match = findSideBarStrip(child, side);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private List<Button> findSideBarIconButtons(javafx.scene.layout.VBox strip) {
        List<Button> result = new java.util.ArrayList<>();
        if (strip == null) {
            return result;
        }
        for (Node child : strip.getChildren()) {
            if (child instanceof Button button
                && button.getStyleClass().contains(DockThemeStyleClasses.DOCK_SIDEBAR_ICON_BUTTON)) {
                result.add(button);
            }
        }
        return result;
    }

    private ContextMenu readContextMenuFromNodeProperties(Node node) {
        if (node == null) {
            return null;
        }
        for (Object value : node.getProperties().values()) {
            if (value instanceof ContextMenu contextMenu) {
                return contextMenu;
            }
        }
        return null;
    }

    private MenuItem findMenuItem(ContextMenu contextMenu, String label) {
        if (contextMenu == null || label == null) {
            return null;
        }
        return contextMenu.getItems().stream()
            .filter(item -> label.equals(item.getText()))
            .findFirst()
            .orElse(null);
    }

    private void invokeContextMenuOnShowing(ContextMenu contextMenu) {
        if (contextMenu != null && contextMenu.getOnShowing() != null) {
            contextMenu.getOnShowing().handle(null);
        }
    }

    private MouseEvent createMouseEvent(
        Node source,
        Node target,
        javafx.event.EventType<MouseEvent> type,
        double x,
        double y,
        double screenX,
        double screenY
    ) {
        return new MouseEvent(
            source,
            target,
            type,
            x,
            y,
            screenX,
            screenY,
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
            new PickResult(target, x, y)
        );
    }

    private Node findNodeWithStyleClass(Node current, String styleClass) {
        if (current == null || styleClass == null) {
            return null;
        }
        if (current.getStyleClass().contains(styleClass)) {
            return current;
        }
        if (current instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Node match = findNodeWithStyleClass(child, styleClass);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    // Helper method to check if node is in graph
    private boolean isInGraph(SnapFX snapFX, DockNode node) {
        return findInGraph(snapFX.getDockGraph().getRoot(), node);
    }

    private boolean findInGraph(DockElement current, DockNode target) {
        if (current == null) {
            return false;
        }
        if (current == target) {
            return true;
        }
        if (current instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                if (findInGraph(child, target)) {
                    return true;
                }
            }
        }
        return false;
    }

    private DockTabPane findFirstTabPane(DockElement current) {
        if (current == null) {
            return null;
        }
        if (current instanceof DockTabPane dockTabPane) {
            return dockTabPane;
        }
        if (current instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                DockTabPane tabPane = findFirstTabPane(child);
                if (tabPane != null) {
                    return tabPane;
                }
            }
        }
        return null;
    }

    private TabPane findFirstTabPaneInView(Node current) {
        if (current == null) {
            return null;
        }
        if (current instanceof TabPane tabPane) {
            return tabPane;
        }
        if (current instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                TabPane tabPane = findFirstTabPaneInView(child);
                if (tabPane != null) {
                    return tabPane;
                }
            }
        }
        return null;
    }

    private int countNodesWithStyleClass(Node current, String styleClass) {
        if (current == null || styleClass == null || styleClass.isBlank()) {
            return 0;
        }

        int count = current.getStyleClass().contains(styleClass) ? 1 : 0;
        if (current instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                count += countNodesWithStyleClass(child, styleClass);
            }
        }
        return count;
    }

    private boolean containsDockNodeId(DockElement current, String dockNodeId) {
        if (current == null || dockNodeId == null || dockNodeId.isBlank()) {
            return false;
        }
        if (current instanceof DockNode dockNode) {
            return dockNodeId.equals(dockNode.getDockNodeId());
        }
        if (current instanceof DockContainer container) {
            for (DockElement child : container.getChildren()) {
                if (containsDockNodeId(child, dockNodeId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private DockFloatingWindow findFloatingWindowContainingNode(SnapFX framework, DockNode node) {
        if (framework == null || node == null) {
            return null;
        }
        return framework.getFloatingWindows().stream()
            .filter(window -> window != null && window.containsNode(node))
            .findFirst()
            .orElse(null);
    }

    private FloatingThreeWindowLayout createThreeWindowFloatingLayout() {
        DockNode mainNode = new DockNode("main", new Label("Main"), "Main");
        DockNode topLeftNode = new DockNode("top-left", new Label("Top Left"), "Top Left");
        DockNode topRightNode = new DockNode("top-right", new Label("Top Right"), "Top Right");
        DockNode bottomNode = new DockNode("bottom", new Label("Bottom"), "Bottom");

        snapFX.dock(mainNode, null, DockPosition.CENTER);
        snapFX.dock(topLeftNode, mainNode, DockPosition.RIGHT);

        DockFloatingWindow sourceWindow = snapFX.floatNode(topLeftNode, 320.0, 220.0);
        sourceWindow.dockNode(topRightNode, topLeftNode, DockPosition.RIGHT, null);
        sourceWindow.dockNode(bottomNode, sourceWindow.getDockGraph().getRoot(), DockPosition.BOTTOM, null);

        return new FloatingThreeWindowLayout(sourceWindow, topLeftNode, topRightNode, bottomNode);
    }

    private void assertDetachAttachRestoresFloatingLayout(FloatingThreeWindowLayout layout, DockNode detachedNode) {
        assertNotNull(layout);
        assertNotNull(detachedNode);
        assertNotNull(layout.sourceWindow());
        assertTrue(layout.sourceWindow().containsNode(layout.topLeft()));
        assertTrue(layout.sourceWindow().containsNode(layout.topRight()));
        assertTrue(layout.sourceWindow().containsNode(layout.bottom()));

        String baselineLayoutFingerprint = describeLayout(layout.sourceWindow().getDockGraph().getRoot());

        layout.sourceWindow().requestFloatForNode(detachedNode);

        DockFloatingWindow detachedWindow = findFloatingWindowContainingNode(snapFX, detachedNode);
        assertNotNull(detachedWindow);
        assertNotSame(layout.sourceWindow(), detachedWindow);
        assertEquals(2, snapFX.getFloatingWindows().size());

        snapFX.attachFloatingWindow(detachedWindow);

        assertEquals(1, snapFX.getFloatingWindows().size());
        assertSame(layout.sourceWindow(), snapFX.getFloatingWindows().getFirst());
        assertTrue(layout.sourceWindow().containsNode(layout.topLeft()));
        assertTrue(layout.sourceWindow().containsNode(layout.topRight()));
        assertTrue(layout.sourceWindow().containsNode(layout.bottom()));
        assertEquals(
            baselineLayoutFingerprint,
            describeLayout(layout.sourceWindow().getDockGraph().getRoot())
        );
    }

    private void assertDetachCloseRemainingAttachRestoresIntoFloatingHost(
        FloatingThreeWindowLayout layout,
        DockNode detachedNode,
        DockNode nodeToClose
    ) {
        assertNotNull(layout);
        assertNotNull(detachedNode);
        assertNotNull(nodeToClose);
        assertNotSame(detachedNode, nodeToClose);
        assertNotNull(layout.sourceWindow());
        assertTrue(layout.sourceWindow().containsNode(detachedNode));
        assertTrue(layout.sourceWindow().containsNode(nodeToClose));

        layout.sourceWindow().requestFloatForNode(detachedNode);

        DockFloatingWindow detachedWindow = findFloatingWindowContainingNode(snapFX, detachedNode);
        assertNotNull(detachedWindow);
        assertNotSame(layout.sourceWindow(), detachedWindow);
        assertEquals(2, snapFX.getFloatingWindows().size());

        snapFX.close(nodeToClose);

        assertTrue(snapFX.getHiddenNodes().contains(nodeToClose));
        assertFalse(layout.sourceWindow().containsNode(nodeToClose));
        assertEquals(2, snapFX.getFloatingWindows().size());
        assertEquals(1, layout.sourceWindow().getDockNodes().size());

        snapFX.attachFloatingWindow(detachedWindow);

        DockFloatingWindow postAttachHost = findFloatingWindowContainingNode(snapFX, detachedNode);
        assertTrue(
            layout.sourceWindow().containsNode(detachedNode),
            "Expected detached node to reattach into source floating window, but host was: "
                + (postAttachHost == null ? "none" : (postAttachHost == layout.sourceWindow() ? "source" : "other"))
                + ", inMain=" + isInGraph(snapFX, detachedNode)
                + ", floatingWindowCount=" + snapFX.getFloatingWindows().size()
        );
        assertFalse(isInGraph(snapFX, detachedNode));
        assertEquals(1, snapFX.getFloatingWindows().size());
        assertSame(layout.sourceWindow(), snapFX.getFloatingWindows().getFirst());
    }

    private String readFloatingTooltipText(DockFloatingWindow floatingWindow, String buttonFieldName) {
        try {
            Field buttonField = DockFloatingWindow.class.getDeclaredField(buttonFieldName);
            buttonField.setAccessible(true);
            Button button = (Button) buttonField.get(floatingWindow);
            assertNotNull(button, "Expected floating window button '" + buttonFieldName + "' to exist");
            assertNotNull(button.getTooltip(), "Expected floating window button '" + buttonFieldName + "' to have a tooltip");
            return button.getTooltip().getText();
        } catch (ReflectiveOperationException exception) {
            fail("Failed to read floating window tooltip via reflection: " + exception);
            return "";
        }
    }

    private void waitForFxEvents() {
        if (Platform.isFxApplicationThread()) {
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for JavaFX events");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for JavaFX events", exception);
        }
    }

    private void waitForFxDelay(long millis) {
        if (Platform.isFxApplicationThread()) {
            throw new AssertionError("waitForFxDelay must be called from a non-FX test thread");
        }
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            PauseTransition delay = new PauseTransition(Duration.millis(millis));
            delay.setOnFinished(event -> latch.countDown());
            delay.playFromStart();
        });
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for delayed JavaFX events");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for delayed JavaFX events", exception);
        }
    }

    private String describeLayout(DockElement element) {
        if (element == null) {
            return "null";
        }
        if (element instanceof DockNode node) {
            return node.getDockNodeId();
        }
        if (element instanceof DockSplitPane splitPane) {
            StringBuilder builder = new StringBuilder();
            builder.append("S(").append(splitPane.getOrientation()).append(")[");
            List<DockElement> children = splitPane.getChildren();
            for (int i = 0; i < children.size(); i++) {
                if (i > 0) {
                    builder.append(",");
                }
                builder.append(describeLayout(children.get(i)));
            }
            builder.append("]");
            return builder.toString();
        }
        if (element instanceof DockTabPane tabPane) {
            StringBuilder builder = new StringBuilder();
            builder.append("T(").append(tabPane.getSelectedIndex()).append(")[");
            List<DockElement> children = tabPane.getChildren();
            for (int i = 0; i < children.size(); i++) {
                if (i > 0) {
                    builder.append(",");
                }
                builder.append(describeLayout(children.get(i)));
            }
            builder.append("]");
            return builder.toString();
        }
        return element.getClass().getSimpleName() + ":" + element.getId();
    }

    private record FloatingThreeWindowLayout(
        DockFloatingWindow sourceWindow,
        DockNode topLeft,
        DockNode topRight,
        DockNode bottom
    ) {
    }

    private void runOnFxThreadAndWait(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable throwable) {
                error.set(throwable);
            } finally {
                latch.countDown();
            }
        });
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for JavaFX thread");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for JavaFX thread", e);
        }
        if (error.get() != null) {
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    private void closeGhostStage(SnapFX framework) {
        if (framework == null) {
            return;
        }
        try {
            Field dragServiceField = SnapFX.class.getDeclaredField("dragService");
            dragServiceField.setAccessible(true);
            Object dragService = dragServiceField.get(framework);
            if (dragService == null) {
                return;
            }
            Field ghostStageField = DockDragService.class.getDeclaredField("ghostStage");
            ghostStageField.setAccessible(true);
            Object ghostStage = ghostStageField.get(dragService);
            if (ghostStage instanceof Stage stage) {
                stage.close();
            }
        } catch (ReflectiveOperationException ignored) {
            // Best-effort test cleanup.
        }
    }

    private DockNode createFactoryNode(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) {
            return null;
        }
        return new DockNode(nodeId, new Label("Factory: " + nodeId), nodeId);
    }
}

