package org.snapfx.demo.tools;

import atlantafx.base.theme.PrimerDark;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import org.snapfx.DockSplitterStyleMode;
import org.snapfx.DockUserAgentThemeMode;
import org.snapfx.SnapFX;
import org.snapfx.close.DockCloseDecision;
import org.snapfx.demo.MainDemo;
import org.snapfx.demo.factory.DemoNodeFactory;
import org.snapfx.floating.DockFloatingWindow;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPanelAction;
import org.snapfx.model.DockPosition;
import org.snapfx.model.DockSplitPane;
import org.snapfx.model.DockTabPane;
import org.snapfx.persistence.DockLayoutLoadException;
import org.snapfx.sidebar.DockSideBarMode;
import org.snapfx.view.DockNodeView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** A recording fixture with real controls. Resolve each target only after the previous layout settles. */
final class MediaScene {
    record Action(String label, Supplier<Point2D> start, Supplier<Point2D> end, BooleanSupplier done) {
        DockingGesture plan(Point2D origin, int index, int total) {
            Point2D handle = start.get();
            Point2D target = end == null ? handle : end.get();
            return DockingGesture.plan(origin, handle, target, new Point2D(515, 372),
                42L + index, index == 0, index == total - 1);
        }

        void verify() {
            if (!done.getAsBoolean()) throw new IllegalStateException("Unexpected result: " + label);
        }
    }

    private final Stage stage;
    private final SnapFX workspace = new SnapFX();
    private final DemoNodeFactory factory = new DemoNodeFactory();
    private final DockNode editor = factory.createMainEditorNode();
    private final DockNode console = factory.createConsoleNode();
    private final List<Action> actions = new ArrayList<>();
    private final ToolBar tools = new ToolBar();
    private DockFloatingWindow floating;
    private Alert prompt;
    private String saved;

    MediaScene(Stage stage) {
        this.stage = stage;
    }

    List<Action> open(String name) {
        stage.initStyle(StageStyle.UNDECORATED);
        if (name.equals("Overview")) {
            showOverview();
        } else {
            setExampleText();
            workspace.getDockGraph().setRoot(editor);
            workspace.dock(console, editor, DockPosition.RIGHT);
            workspace.setRootSplitRatios(60, 40);
            Parent root = workspace.buildLayout();
            if (name.equals("Debug")) root = withInspector(root);
            configure(name);
            if (!tools.getItems().isEmpty()) root = new BorderPane(root, tools, null, null, null);
            stage.setScene(new Scene(root, 960, 540));
            workspace.initialize(stage);
        }
        stage.setAlwaysOnTop(true);
        stage.show();
        stage.centerOnScreen();
        stage.requestFocus();
        return List.copyOf(actions);
    }

    private void configure(String name) {
        switch (name) {
            case "Docking", "Debug" -> dragConsole();
            case "Tabs" -> tabs();
            case "Maximize" -> maximize();
            case "Actions" -> panelActions();
            case "Floating" -> floating(false);
            case "Snapping" -> floating(true);
            case "Sidebars" -> sidebars();
            case "Lock" -> lock();
            case "Themes" -> themes(false);
            case "AtlantaFX" -> themes(true);
            case "Splitters" -> splitters();
            case "Closing" -> closing();
            case "Persistence" -> persistence();
            default -> throw new IllegalArgumentException("Unknown scenario: " + name);
        }
    }

    private void showOverview() {
        new MainDemo().start(stage);
        stage.setWidth(1280);
        stage.setHeight(720);
        for (String title : List.of("Debug", "Settings")) {
            click(title, () -> center(tab(title)), () -> selected(title));
        }
    }

    private boolean selected(String title) {
        return stage.getScene().getRoot().lookupAll(".tab-pane").stream()
            .filter(TabPane.class::isInstance).map(TabPane.class::cast)
            .anyMatch(tabs -> title.equals(tabs.getSelectionModel().getSelectedItem().getText()));
    }

    private Parent withInspector(Parent root) {
        var inspector = workspace.createGraphDebugView();
        inspector.setAutoExportOnDrop(false);
        var overlay = workspace.createDebugOverlay();
        StackPane.setAlignment(overlay, Pos.TOP_LEFT);
        SplitPane split = new SplitPane(new StackPane(root, overlay), inspector);
        split.setDividerPositions(0.65);
        return split;
    }

    private void maximize() {
        workspace.dock(factory.createTasksNode(), console, DockPosition.CENTER);
        var graph = workspace.getDockGraph();
        Supplier<Point2D> zoom = () -> center(tab("Console").lookup(".dock-tab-maximize-button"));
        click("Maximize tab group", zoom, () -> graph.maximizedElementProperty().get() == console.getParent());
        click("Restore split", zoom, () -> graph.maximizedElementProperty().get() == null
            && graph.getRoot() instanceof DockSplitPane);
    }

    private void panelActions() {
        TextArea log = (TextArea) console.getContent();
        console.getPanelActions().add(new DockPanelAction(new SimpleStringProperty("Clear"),
            log.textProperty().isEmpty(), DockPanelAction.Placement.BOTH, panel -> log.clear()));
        command("Lock layout", () -> workspace.setLocked(true), workspace::isLocked);
        click("Clear locked console", () -> center(view(console).getHeader().lookupAll(".button").stream()
            .filter(node -> node instanceof Button button && "Clear".equals(button.getText()))
            .findFirst().orElseThrow()), () -> workspace.isLocked() && log.getText().isEmpty());
        command("Unlock", () -> workspace.setLocked(false), () -> !workspace.isLocked());
    }

    private void tabs() {
        workspace.getDockGraph().move(console, editor, DockPosition.CENTER);
        DockNode tasks = factory.createTasksNode();
        workspace.dock(tasks, editor, DockPosition.CENTER);
        actions.add(new Action("Move Tasks before Editor", () -> center(tab("Tasks")),
            () -> point(tab("Main.java"), 0.13, 0.5),
            () -> editor.getParent() instanceof DockTabPane tabs && tabs.getChildren().getFirst() == tasks));
    }

    private Node tab(String title) {
        return stage.getScene().getRoot().lookupAll(".tab").stream()
            .filter(Node::isVisible)
            .filter(n -> n.lookupAll(".tab-label").stream()
                .anyMatch(label -> label instanceof Labeled text && title.equals(text.getText())))
            .findFirst().orElseThrow(() -> new IllegalStateException("Tab missing: " + title));
    }

    private void floating(boolean snap) {
        command("Float Console", this::openWindow, () -> floating != null && floating.isShowing());
        if (snap) {
            actions.add(new Action("Snap to the right edge", this::titlePoint, this::snapTarget, this::aligned));
        }
        click("Attach to layout", () -> center(floating.getScene().lookup(".dock-window-attach-button")),
            () -> workspace.getFloatingWindows().isEmpty() && console.getParent() != null);
    }

    private void openWindow() {
        floating = workspace.floatNode(console, stage.getX() + 115, stage.getY() + 122);
        floating.setPreferredSize(440, 290);
    }

    private Point2D titlePoint() {
        return point(floating.getScene().lookup(".dock-floating-title-bar"), 0.36, 0.5);
    }

    private Point2D snapTarget() {
        Window window = floating.getScene().getWindow();
        double remaining = stage.getX() + stage.getWidth() - window.getX() - window.getWidth();
        return titlePoint().add(remaining - 6, 62);
    }

    private boolean aligned() {
        Window window = floating.getScene().getWindow();
        return Math.abs(window.getX() + window.getWidth() - stage.getX() - stage.getWidth()) < 2;
    }

    private void sidebars() {
        workspace.setSideBarMode(DockSideBarMode.ALWAYS);
        actions.add(new Action("Move Console to sidebar", this::consoleHandle,
            () -> center(stage.getScene().lookup(".dock-sidebar-strip-right")),
            () -> workspace.getPinnedSide(console) == Side.RIGHT));
        click("Expand Console", () -> center(stage.getScene().lookup(".dock-sidebar-icon-button")),
            () -> stage.getScene().lookup(".dock-sidebar-panel-pin-button") != null);
        click("Pin open", () -> center(stage.getScene().lookup(".dock-sidebar-panel-pin-button")),
            () -> workspace.isSideBarPinnedOpen(Side.RIGHT));
        click("Restore Console", () -> center(stage.getScene().lookup(".dock-sidebar-panel-restore-button")),
            () -> !workspace.isPinnedToSideBar(console));
    }

    private void lock() {
        command("Lock layout", () -> workspace.setLocked(true), workspace::isLocked);
        actions.add(new Action("Locked layout stays fixed", this::consoleHandle, this::bottom,
            () -> workspace.isLocked() && ordered(Orientation.HORIZONTAL)));
        command("Unlock", () -> workspace.setLocked(false), () -> !workspace.isLocked());
        dragConsole();
    }

    private void themes(boolean external) {
        if (external) {
            command("Primer Dark", () -> setAgent(new PrimerDark().getUserAgentStylesheet(),
                DockUserAgentThemeMode.ATLANTAFX_COMPAT),
                () -> workspace.getUserAgentThemeMode() == DockUserAgentThemeMode.ATLANTAFX_COMPAT);
            command("Modena", () -> setAgent(Application.STYLESHEET_MODENA, DockUserAgentThemeMode.MODENA),
                () -> workspace.getUserAgentThemeMode() == DockUserAgentThemeMode.MODENA);
        } else {
            for (String name : List.of("Dark", "Light")) {
                String css = SnapFX.getAvailableThemeStylesheets().get(name);
                command(name, () -> workspace.setThemeStylesheet(css),
                    () -> css.equals(workspace.getThemeStylesheetResourcePath()));
            }
        }
    }

    private void setAgent(String sheet, DockUserAgentThemeMode mode) {
        Application.setUserAgentStylesheet(sheet);
        workspace.setUserAgentThemeMode(mode);
        workspace.refreshUserAgentThemeIntegration();
    }

    private void splitters() {
        Node log = console.getContent();
        console.setContent(new SplitPane(log, new Label("Details")));
        for (var mode : List.of(DockSplitterStyleMode.NATIVE, DockSplitterStyleMode.DOCK_ONLY, DockSplitterStyleMode.SCENE_WIDE)) {
            command(mode.name(), () -> workspace.setSplitterStyleMode(mode), () -> workspace.getSplitterStyleMode() == mode);
        }
    }

    private void closing() {
        workspace.setOnCloseRequest(request -> confirm());
        click("Request close", () -> center(view(editor).getHeader().lookupAll(".dock-node-close-button").stream()
            .filter(n -> !n.getStyleClass().contains("dock-node-float-button")).findFirst().orElseThrow()),
            () -> prompt != null && prompt.isShowing());
        click("Keep the editor", () -> center(prompt.getDialogPane().lookupButton(ButtonType.CANCEL)),
            () -> !prompt.isShowing() && ordered(Orientation.HORIZONTAL));
    }

    private DockCloseDecision confirm() {
        prompt = new Alert(Alert.AlertType.CONFIRMATION, "Discard unsaved edits to Main.java?", ButtonType.CANCEL, ButtonType.OK);
        prompt.initOwner(stage);
        prompt.initStyle(StageStyle.UNDECORATED);
        prompt.setHeaderText("Close editor");
        return prompt.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK
            ? DockCloseDecision.REMOVE : DockCloseDecision.CANCEL;
    }

    private void persistence() {
        workspace.setNodeFactory(factory);
        command("Save layout", () -> saved = workspace.saveLayout(), () -> saved != null && !saved.isEmpty());
        dragConsole();
        command("Restore layout", this::restore, () -> workspace.getDockGraph().getRoot() instanceof DockSplitPane split
            && split.getOrientation() == Orientation.HORIZONTAL && workspace.getDockNodeCount("console") == 1);
    }

    private void restore() {
        try {
            workspace.loadLayout(saved);
        } catch (DockLayoutLoadException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void command(String title, Runnable action, BooleanSupplier done) {
        Button button = new Button(title);
        button.setOnAction(event -> action.run());
        tools.getItems().add(button);
        click(title, () -> center(button), done);
    }

    private void click(String title, Supplier<Point2D> target, BooleanSupplier done) {
        actions.add(new Action(title, target, null, done));
    }

    private void dragConsole() {
        actions.add(new Action("Dock Console below Editor", this::consoleHandle, this::bottom,
            () -> ordered(Orientation.VERTICAL)));
    }

    private boolean ordered(Orientation direction) {
        return workspace.getDockGraph().getRoot() instanceof DockSplitPane split
            && split.getOrientation() == direction && split.getChildren().equals(List.of(editor, console));
    }

    private Point2D consoleHandle() {
        return point(view(console).getHeader(), 0.26, 0.5);
    }

    private Point2D bottom() {
        return point(editor.getContent(), 0.5, 0.83);
    }

    private DockNodeView view(DockNode node) {
        return stage.getScene().getRoot().lookupAll(".dock-node-view").stream()
            .filter(DockNodeView.class::isInstance).map(DockNodeView.class::cast)
            .filter(view -> view.getDockNode() == node).findFirst().orElseThrow();
    }

    private Point2D center(Node node) {
        return point(node, 0.5, 0.5);
    }

    private Point2D point(Node node, double x, double y) {
        Bounds bounds = node.localToScreen(node.getBoundsInLocal());
        return stage.getScene().getRoot().screenToLocal(
            bounds.getMinX() + bounds.getWidth() * x, bounds.getMinY() + bounds.getHeight() * y);
    }

    private void setExampleText() {
        TextArea source = (TextArea) editor.getContent();
        source.setText("""
            public class Main extends Application {
                @Override
                public void start(Stage stage) {
                    SnapFX workspace = new SnapFX();
                    DockNode editor = workspace.dock(new TextArea(), "Editor");
                    workspace.dock(new TextArea(), "Console",
                        editor, DockPosition.RIGHT);

                    stage.setScene(new Scene(workspace.buildLayout(), 960, 540));
                    workspace.initialize(stage);
                    stage.show();
                }
            }
            """);
        TextArea log = (TextArea) console.getContent();
        log.textProperty().unbind();
        log.setText("""
            > Task :compileJava UP-TO-DATE
            > Task :classes UP-TO-DATE
            > Task :run

            [INFO] Workspace ready
            [INFO] Open panels: Editor, Console
            """);
    }
}
