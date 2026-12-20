package org.snapfx.persistence;

import org.snapfx.model.*;
import org.snapfx.view.DockTitleBarMode;
import javafx.application.Platform;
import javafx.geometry.Side;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for serialization and deserialization.
 */
class DockLayoutSerializerTest {
    private DockGraph dockGraph;
    private DockLayoutSerializer serializer;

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
        serializer = new DockLayoutSerializer(dockGraph);
    }

    @Test
    void testContentContractPreservesExistingJsonObjects() throws DockLayoutLoadException {
        class Panel extends Label implements DockNodeContentSerializer {
            private String state;

            @Override
            public String serializeContent() {
                return state;
            }

            @Override
            public void deserializeContent(String json) {
                state = json;
            }
        }
        Panel panel = new Panel();
        serializer.setNodeFactory(id -> new DockNode(id, panel, "Editor"));
        serializer.deserialize("""
            {"root":{"id":"layout-node-1","dockNodeId":"editor","type":"DockNode",
            "title":"Editor","contentData":{"text":"Hello","nested":[1,true]}}}
            """);
        assertEquals("{\"text\":\"Hello\",\"nested\":[1,true]}", panel.state);
        String saved = serializer.serialize();
        panel.state = null;
        serializer.deserialize(saved);
        assertEquals("{\"text\":\"Hello\",\"nested\":[1,true]}", panel.state);
        panel.state = "[]";
        assertThrows(IllegalArgumentException.class, serializer::serialize);
        panel.state = null;
        assertFalse(serializer.serialize().contains("contentData"));
    }

    @Test
    void testSerializeEmptyGraph() {
        String json = serializer.serialize();
        assertNotNull(json);
        assertEquals("{}", json);
    }

    @Test
    void testSerializeSingleNode() {
        DockNode node = new DockNode(new Label("Test"), "Test Node");
        dockGraph.setRoot(node);

        String json = serializer.serialize();
        assertNotNull(json);
        assertTrue(json.contains("Test Node"));
        assertTrue(json.contains("DockNode"));
    }

    @Test
    void testSerializeTabPane() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.CENTER);

        String json = serializer.serialize();
        assertNotNull(json);
        assertTrue(json.contains("DockTabPane"));
        assertTrue(json.contains("Node 1"));
        assertTrue(json.contains("Node 2"));
    }

    @Test
    void testSerializeSplitPane() {
        DockNode node1 = new DockNode(new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode(new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.LEFT);

        String json = serializer.serialize();
        assertNotNull(json);
        assertTrue(json.contains("DockSplitPane"));
        assertTrue(json.contains("HORIZONTAL"));
    }

    @Test
    void testDeserializeEmptyGraph() throws DockLayoutLoadException {
        serializer.deserialize("{}");
        assertNull(dockGraph.getRoot());
    }

    @Test
    void testRoundTripSingleNode() throws DockLayoutLoadException {
        DockNode node = new DockNode("testNode1", new Label("Test"), "Test Node");
        dockGraph.setRoot(node);

        String json = serializer.serialize();

        // New graph with factory
        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);

        // Setup factory to recreate node
        newSerializer.setNodeFactory(nodeId -> {
            if ("testNode1".equals(nodeId)) {
                return new DockNode(nodeId, new Label("Test"), "Test Node");
            }
            return null;
        });

        newSerializer.deserialize(json);

        assertNotNull(newGraph.getRoot());
        assertInstanceOf(DockNode.class, newGraph.getRoot());
        DockNode deserializedNode = (DockNode) newGraph.getRoot();
        assertEquals("Test Node", deserializedNode.getTitle());
        assertEquals("testNode1", deserializedNode.getDockNodeId());
    }

    @Test
    void testRoundTripFloatableState() throws DockLayoutLoadException {
        DockNode node = new DockNode("testNode1", new Label("Test"), "Test Node");
        node.setFloatable(false);
        dockGraph.setRoot(node);

        String json = serializer.serialize();
        assertTrue(json.contains("\"floatable\": false"));

        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);
        newSerializer.setNodeFactory(nodeId ->
            "testNode1".equals(nodeId) ? new DockNode(nodeId, new Label("Test"), "Test Node") : null
        );

        newSerializer.deserialize(json);

        DockNode deserializedNode = assertInstanceOf(DockNode.class, newGraph.getRoot());
        assertFalse(deserializedNode.isFloatable());
    }

    @Test
    void testDeserializeMissingFloatableDefaultsToTrue() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.deserialize(json);

        DockNode node = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertTrue(node.isFloatable());
    }

    @Test
    void testDeserializeMissingFloatablePreservesFactoryValue() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.setNodeFactory(nodeId -> {
            DockNode node = new DockNode(nodeId, new Label("Test"), "One");
            node.setFloatable(false);
            return node;
        });
        serializer.deserialize(json);

        DockNode node = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertFalse(node.isFloatable());
    }

    @Test
    void testRoundTripAlwaysTabbedState() throws DockLayoutLoadException {
        DockNode node = new DockNode("testNode1", new Label("Test"), "Test Node");
        node.setAlwaysTabbed(true);
        node.setTitleBarMode(DockTitleBarMode.NEVER);
        dockGraph.setRoot(node);

        String json = serializer.serialize();
        assertTrue(json.contains("\"alwaysTabbed\": true"));

        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);
        newSerializer.setNodeFactory(nodeId ->
            "testNode1".equals(nodeId) ? new DockNode(nodeId, new Label("Test"), "Test Node") : null
        );

        newSerializer.deserialize(json);

        DockTabPane tabPane = assertInstanceOf(DockTabPane.class, newGraph.getRoot());
        DockNode deserializedNode = assertInstanceOf(DockNode.class, tabPane.getChildren().getFirst());
        assertTrue(deserializedNode.isAlwaysTabbed());
        assertEquals(DockTitleBarMode.NEVER, deserializedNode.getTitleBarMode());
    }

    @Test
    void testDeserializeMissingAlwaysTabbedDefaultsToFalse() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.deserialize(json);

        DockNode node = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertFalse(node.isAlwaysTabbed());
    }

    @Test
    void testDeserializeMissingAlwaysTabbedPreservesFactoryValue() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.setNodeFactory(nodeId -> {
            DockNode node = new DockNode(nodeId, new Label("Test"), "One");
            node.setAlwaysTabbed(true);
            return node;
        });
        serializer.deserialize(json);

        DockTabPane tabPane = assertInstanceOf(DockTabPane.class, dockGraph.getRoot());
        DockNode node = assertInstanceOf(DockNode.class, tabPane.getChildren().getFirst());
        assertTrue(node.isAlwaysTabbed());
    }

    @Test
    void testRestoreAlwaysTabbedFactoryDefaultInNestedSplit() throws DockLayoutLoadException {
        String json = """
            {
              "root": {
                "type": "DockSplitPane", "orientation": "HORIZONTAL",
                "children": [
                  {"type": "DockNode", "id": "left", "title": "Left"},
                  {
                    "type": "DockSplitPane", "orientation": "VERTICAL", "dividerPositions": [0.35],
                    "children": [
                      {"type": "DockNode", "id": "top", "title": "Top"},
                      {"type": "DockNode", "id": "bottom", "title": "Bottom", "alwaysTabbed": false}
                    ]
                  }
                ]
              }
            }
            """;
        serializer.setNodeFactory(id -> {
            DockNode node = new DockNode(id, new Label(), id);
            node.setAlwaysTabbed(true);
            return node;
        });

        serializer.deserialize(json);

        DockSplitPane root = assertInstanceOf(DockSplitPane.class, dockGraph.getRoot());
        DockSplitPane split = assertInstanceOf(DockSplitPane.class, root.getChildren().getLast());
        DockTabPane tabs = assertInstanceOf(DockTabPane.class, split.getChildren().getFirst());
        assertSame(split, tabs.getParent());
        DockNode top = assertInstanceOf(DockNode.class, tabs.getChildren().getFirst());
        assertSame(tabs, top.getParent());
        assertTrue(top.isAlwaysTabbed());
        assertInstanceOf(DockTabPane.class, root.getChildren().getFirst());
        DockNode bottom = assertInstanceOf(DockNode.class, split.getChildren().getLast());
        assertFalse(bottom.isAlwaysTabbed());
        assertEquals(0.35, split.getDividerPositions().getFirst().get());
    }

    @Test
    void testRoundTripTitleBarModeOverride() throws DockLayoutLoadException {
        DockNode node = new DockNode("testNode1", new Label("Test"), "Test Node");
        node.setTitleBarMode(DockTitleBarMode.NEVER);
        dockGraph.setRoot(node);

        String json = serializer.serialize();
        assertTrue(json.contains("\"titleBarMode\": \"NEVER\""));

        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);
        newSerializer.setNodeFactory(nodeId ->
            "testNode1".equals(nodeId) ? new DockNode(nodeId, new Label("Test"), "Test Node") : null
        );

        newSerializer.deserialize(json);

        DockNode deserializedNode = assertInstanceOf(DockNode.class, newGraph.getRoot());
        assertEquals(DockTitleBarMode.NEVER, deserializedNode.getTitleBarMode());
    }

    @Test
    void testDeserializeMissingTitleBarModeDefaultsToInherit() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.deserialize(json);

        DockNode node = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertNull(node.getTitleBarMode());
    }

    @Test
    void testDeserializeMissingTitleBarModePreservesFactoryValue() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 1,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "node1",
                "type": "DockNode",
                "title": "One",
                "closeable": true
              }
            }
            """;

        serializer.setNodeFactory(nodeId -> {
            DockNode node = new DockNode(nodeId, new Label("Test"), "One");
            node.setTitleBarMode(DockTitleBarMode.ALWAYS);
            return node;
        });
        serializer.deserialize(json);

        DockNode node = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertEquals(DockTitleBarMode.ALWAYS, node.getTitleBarMode());
    }

    @Test
    void testRoundTripInheritTitleBarModeOverridesFactoryDefault() throws DockLayoutLoadException {
        DockNode node = new DockNode("testNode1", new Label("Test"), "Test Node");
        node.setTitleBarMode(null);
        dockGraph.setRoot(node);

        String json = serializer.serialize();
        assertTrue(json.contains("\"titleBarMode\": \"INHERIT\""));

        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);
        newSerializer.setNodeFactory(nodeId -> {
            DockNode restored = new DockNode(nodeId, new Label("Test"), "Test Node");
            restored.setTitleBarMode(DockTitleBarMode.NEVER);
            return restored;
        });

        newSerializer.deserialize(json);

        DockNode restored = assertInstanceOf(DockNode.class, newGraph.getRoot());
        assertNull(restored.getTitleBarMode());
    }

    @Test
    void testRoundTripComplexStructure() throws DockLayoutLoadException {
        DockNode node1 = new DockNode("node1", new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Test2"), "Node 2");
        DockNode node3 = new DockNode("node3", new Label("Test3"), "Node 3");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.RIGHT);
        dockGraph.dock(node3, node2, DockPosition.CENTER);

        String json = serializer.serialize();

        // New graph with factory
        DockGraph newGraph = new DockGraph();
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);

        newSerializer.setNodeFactory(nodeId -> switch (nodeId) {
            case "node1" -> new DockNode(nodeId, new Label("Test1"), "Node 1");
            case "node2" -> new DockNode(nodeId, new Label("Test2"), "Node 2");
            case "node3" -> new DockNode(nodeId, new Label("Test3"), "Node 3");
            default -> null;
        });

        newSerializer.deserialize(json);

        assertNotNull(newGraph.getRoot());
        assertInstanceOf(DockSplitPane.class, newGraph.getRoot());

        DockSplitPane splitPane = (DockSplitPane) newGraph.getRoot();
        assertEquals(2, splitPane.getChildren().size());

        assertInstanceOf(DockTabPane.class, splitPane.getChildren().get(1));
    }

    @Test
    void testSerializeLockedState() throws DockLayoutLoadException {
        DockNode node = new DockNode(new Label("Test"), "Test Node");
        dockGraph.setRoot(node);
        dockGraph.setLocked(true);

        String json = serializer.serialize();
        assertTrue(json.contains("\"locked\": true"));

        dockGraph.setLocked(false);
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(dockGraph);
        newSerializer.registerNode(node);
        newSerializer.deserialize(json);

        assertTrue(dockGraph.isLocked());
    }

    /**
     * Test for locked state round-trip.
     * Regression test: Ensures locked state is correctly serialized and deserialized.
     * Bug: UI locked property was not synchronized after loading layout (2026-02-10).
     * Fix: Application must sync UI property with DockGraph.isLocked() after load.
     */
    @Test
    void testLockedStateRoundTrip() throws DockLayoutLoadException {
        // Setup: Create layout with locked=true
        DockNode node1 = new DockNode("node1", new Label("Test1"), "Node 1");
        DockNode node2 = new DockNode("node2", new Label("Test2"), "Node 2");

        dockGraph.dock(node1, null, DockPosition.CENTER);
        dockGraph.dock(node2, node1, DockPosition.RIGHT);
        dockGraph.setLocked(true);

        // Serialize
        String json = serializer.serialize();
        assertTrue(json.contains("\"locked\": true"), "Locked state should be serialized");

        // New graph with locked=false
        DockGraph newGraph = new DockGraph();
        assertFalse(newGraph.isLocked(), "New graph should start unlocked");

        // Deserialize with factory
        DockLayoutSerializer newSerializer = new DockLayoutSerializer(newGraph);
        newSerializer.setNodeFactory(nodeId -> switch (nodeId) {
            case "node1" -> new DockNode(nodeId, new Label("Test1"), "Node 1");
            case "node2" -> new DockNode(nodeId, new Label("Test2"), "Node 2");
            default -> null;
        });
        newSerializer.deserialize(json);

        // Verify: Locked state should be restored
        assertTrue(newGraph.isLocked(), "Locked state should be restored from JSON");

        // Round-trip back
        String json2 = newSerializer.serialize();
        assertTrue(json2.contains("\"locked\": true"), "Locked state should persist in second serialization");

        // Test unlocked state as well
        newGraph.setLocked(false);
        String json3 = newSerializer.serialize();
        assertTrue(json3.contains("\"locked\": false"), "Unlocked state should be serialized");

        // Deserialize unlocked state
        DockGraph newGraph2 = new DockGraph();
        newGraph2.setLocked(true); // Start with opposite state
        DockLayoutSerializer newSerializer2 = new DockLayoutSerializer(newGraph2);
        newSerializer2.setNodeFactory(nodeId -> switch (nodeId) {
            case "node1" -> new DockNode(nodeId, new Label("Test1"), "Node 1");
            case "node2" -> new DockNode(nodeId, new Label("Test2"), "Node 2");
            default -> null;
        });
        newSerializer2.deserialize(json3);

        assertFalse(newGraph2.isLocked(), "Unlocked state should be restored from JSON");
    }

    @Test
    void testDeserializeRejectsBlankContent() {
        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> serializer.deserialize("   ")
        );
        assertTrue(exception.getMessage().contains("empty"));
        assertEquals("$", exception.getLocation());
    }

    @Test
    void testDeserializeRejectsInvalidJsonSyntax() {
        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> serializer.deserialize("{ invalid")
        );
        assertTrue(exception.getMessage().contains("Invalid JSON syntax"));
        assertEquals("$", exception.getLocation());
    }

    @Test
    void testDeserializeRejectsMissingElementType() {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 4,
              "root": {
                "id": "layout-root-1",
                "title": "Root"
              }
            }
            """;
        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> serializer.deserialize(json)
        );
        assertEquals("$.root.type", exception.getLocation());
        assertTrue(exception.getMessage().contains("Missing required field"));
    }

    @Test
    void testDeserializeRejectsOutOfRangeTabSelection() {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 7,
              "root": {
                "id": "layout-tab-root",
                "type": "DockTabPane",
                "selectedIndex": 3,
                "children": [
                  {
                    "id": "layout-node-1",
                    "dockNodeId": "node1",
                    "type": "DockNode",
                    "title": "One",
                    "closeable": true
                  }
                ]
              }
            }
            """;
        DockLayoutLoadException exception = assertThrows(
            DockLayoutLoadException.class,
            () -> serializer.deserialize(json)
        );
        assertEquals("$.root.selectedIndex", exception.getLocation());
        assertTrue(exception.getMessage().contains("out of range"));
    }

    @Test
    void testDeserializeUnknownFactoryNodeUsesPlaceholderWithNodeIdHint() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 4,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "unknownEditorType",
                "type": "DockNode",
                "title": "Recovered Editor",
                "closeable": true
              }
            }
            """;

        DockGraph graph = new DockGraph();
        DockLayoutSerializer serializerWithFactory = new DockLayoutSerializer(graph);
        serializerWithFactory.setNodeFactory(nodeId -> null);

        serializerWithFactory.deserialize(json);

        DockNode placeholderNode = assertInstanceOf(DockNode.class, graph.getRoot());
        assertEquals("Recovered Editor", placeholderNode.getTitle());
        Label placeholderContent = assertInstanceOf(Label.class, placeholderNode.getContent());
        assertTrue(placeholderContent.getText().contains("unknownEditorType"));
    }

    @Test
    void testDeserializeUnknownDockNodeElementTypeFallsBackToPlaceholder() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 4,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "consolePanel!",
                "type": "DockNode!!!",
                "title": "Console",
                "closeable": true
              }
            }
            """;

        serializer.setNodeFactory(nodeId -> null);

        serializer.deserialize(json);

        DockNode placeholderNode = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertEquals("Console", placeholderNode.getTitle());
        Label placeholderContent = assertInstanceOf(Label.class, placeholderNode.getContent());
        assertTrue(placeholderContent.getText().contains("DockNode!!!"));
    }

    @Test
    void testDeserializeUnknownDockNodeElementTypeCanUseFactoryCustomFallback() throws DockLayoutLoadException {
        String json = """
            {
              "locked": false,
              "layoutIdCounter": 4,
              "root": {
                "id": "layout-node-1",
                "dockNodeId": "consolePanel!",
                "type": "DockNode!!!",
                "title": "Console",
                "closeable": true
              }
            }
            """;
        serializer.setNodeFactory(new DockNodeFactory() {
            @Override
            public DockNode createNode(String nodeId) {
                return null;
            }

            @Override
            public DockNode createUnknownNode(UnknownElementContext context) {
                Label content = new Label("Custom unknown node fallback");
                return new DockNode("customUnknown", content, "Custom");
            }
        });

        serializer.deserialize(json);

        DockNode restoredNode = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertEquals("Console", restoredNode.getTitle());
        Label content = assertInstanceOf(Label.class, restoredNode.getContent());
        assertEquals("Custom unknown node fallback", content.getText());
        assertEquals("customUnknown", restoredNode.getDockNodeId());
    }

    @Test
    void restoredToolWithNewMinimizeRestrictionRemainsAccessible() throws DockLayoutLoadException {
        DockNode tool = new DockNode("tool", new Label(), "Tool");
        dockGraph.setRoot(tool);
        dockGraph.pinToSideBar(tool, Side.RIGHT);
        String snapshot = serializer.serialize();
        serializer.setNodeFactory(id -> {
            DockNode panel = new DockNode(id, new Label(), "Tool");
            panel.setMinimizable(false);
            return panel;
        });
        serializer.deserialize(snapshot);
        DockNode restored = assertInstanceOf(DockNode.class, dockGraph.getRoot());
        assertFalse(restored.isMinimizable());
        assertTrue(dockGraph.getSideBarNodes(Side.RIGHT).isEmpty());
    }

    @Test
    void testSerializeAndDeserializePinnedSideBarNodesWithVisibility() throws DockLayoutLoadException {
        DockNode editor = new DockNode("editor", new Label("Editor"), "Editor");
        DockNode console = new DockNode("console", new Label("Console"), "Console");

        dockGraph.dock(editor, null, DockPosition.CENTER);
        dockGraph.dock(console, editor, DockPosition.BOTTOM);
        dockGraph.pinToSideBar(console, Side.LEFT);
        dockGraph.collapsePinnedSideBar(Side.LEFT);

        String json = serializer.serialize();
        assertTrue(json.contains("\"sideBars\""));
        assertTrue(json.contains("\"side\": \"LEFT\""));
        assertTrue(json.contains("\"pinnedOpen\": false"));

        DockGraph restoredGraph = new DockGraph();
        DockLayoutSerializer restoredSerializer = new DockLayoutSerializer(restoredGraph);
        restoredSerializer.setNodeFactory(nodeId -> switch (nodeId) {
            case "editor" -> new DockNode(nodeId, new Label("Editor"), "Editor");
            case "console" -> new DockNode(nodeId, new Label("Console"), "Console");
            default -> null;
        });

        restoredSerializer.deserialize(json);

        assertNotNull(restoredGraph.getRoot());
        assertTrue(restoredGraph.getSideBarNodes(Side.LEFT).stream().anyMatch(node -> "console".equals(node.getDockNodeId())));
        assertFalse(restoredGraph.isSideBarPinnedOpen(Side.LEFT), "Pinned-open sidebar state must round-trip");
        assertEquals(1, restoredGraph.getDockNodeCount("editor"));
        assertEquals(1, restoredGraph.getDockNodeCount("console"));
    }

    @Test
    void testSerializeAndDeserializeSideBarPanelWidthsRoundTrip() throws DockLayoutLoadException {
        DockNode tool = new DockNode("tool", new Label("Tool"), "Tool");
        dockGraph.pinToSideBar(tool, Side.LEFT);
        dockGraph.setSideBarPanelWidth(Side.LEFT, 372.5);
        dockGraph.setSideBarPanelWidth(Side.RIGHT, 255.0);

        String json = serializer.serialize();

        assertTrue(json.contains("\"panelWidth\": 372.5"));
        assertTrue(json.contains("\"panelWidth\": 255.0"));

        DockGraph restoredGraph = new DockGraph();
        DockLayoutSerializer restoredSerializer = new DockLayoutSerializer(restoredGraph);
        restoredSerializer.setNodeFactory(nodeId -> "tool".equals(nodeId)
            ? new DockNode(nodeId, new Label("Tool"), "Tool")
            : null);
        restoredSerializer.deserialize(json);

        assertEquals(372.5, restoredGraph.getSideBarPanelWidth(Side.LEFT), 0.0001);
        assertEquals(255.0, restoredGraph.getSideBarPanelWidth(Side.RIGHT), 0.0001);
    }

    @Test
    void testDeserializeMissingSideBarPanelWidthFallsBackToDefault() throws DockLayoutLoadException {
        dockGraph.setSideBarPanelWidth(Side.LEFT, 420.0);

        String legacyJson = """
            {
              "locked": false,
              "layoutIdCounter": 2,
              "sideBars": [
                {
                  "side": "LEFT",
                  "pinnedOpen": false,
                  "entries": []
                }
              ]
            }
            """;

        serializer.deserialize(legacyJson);

        assertEquals(DockGraph.DEFAULT_SIDE_BAR_PANEL_WIDTH, dockGraph.getSideBarPanelWidth(Side.LEFT), 0.0001);
    }

    @Test
    void testSerializeAndDeserializeSidebarRestoreAnchorsRoundTrip() throws DockLayoutLoadException {
        DockNode left = new DockNode("left", new Label("Left"), "Left");
        DockNode right = new DockNode("right", new Label("Right"), "Right");

        dockGraph.dock(left, null, DockPosition.CENTER);
        dockGraph.dock(right, left, DockPosition.RIGHT);
        dockGraph.pinToSideBar(left, Side.LEFT);

        String json = serializer.serialize();

        DockGraph restoredGraph = new DockGraph();
        DockLayoutSerializer restoredSerializer = new DockLayoutSerializer(restoredGraph);
        restoredSerializer.setNodeFactory(nodeId -> switch (nodeId) {
            case "left" -> new DockNode(nodeId, new Label("Left"), "Left");
            case "right" -> new DockNode(nodeId, new Label("Right"), "Right");
            default -> null;
        });
        restoredSerializer.deserialize(json);

        DockNode restoredLeft = restoredGraph.getSideBarNodes(Side.LEFT).stream()
            .filter(node -> "left".equals(node.getDockNodeId()))
            .findFirst()
            .orElseThrow();
        DockNode restoredRight = assertInstanceOf(DockNode.class, restoredGraph.getRoot());

        assertSame(restoredRight, restoredLeft.getLastKnownTarget(), "Restore anchor target should round-trip");
        assertEquals(DockPosition.LEFT, restoredLeft.getLastKnownPosition());
        assertNull(restoredLeft.getLastKnownTabIndex());

        restoredGraph.restoreFromSideBar(restoredLeft);

        DockSplitPane split = assertInstanceOf(DockSplitPane.class, restoredGraph.getRoot());
        assertSame(restoredLeft, split.getChildren().get(0));
        assertSame(restoredRight, split.getChildren().get(1));
    }

    @Test
    void testSerializePinnedSideBarOnlyLayoutDoesNotCollapseToEmptyObject() throws DockLayoutLoadException {
        DockNode detached = new DockNode("detached", new Label("Detached"), "Detached");
        dockGraph.pinToSideBar(detached, Side.RIGHT);

        String json = serializer.serialize();
        assertNotEquals("{}", json);
        assertTrue(json.contains("\"sideBars\""));

        DockGraph restoredGraph = new DockGraph();
        DockLayoutSerializer restoredSerializer = new DockLayoutSerializer(restoredGraph);
        restoredSerializer.setNodeFactory(nodeId -> "detached".equals(nodeId)
            ? new DockNode(nodeId, new Label("Detached"), "Detached")
            : null);
        restoredSerializer.deserialize(json);

        assertNull(restoredGraph.getRoot());
        assertEquals(1, restoredGraph.getSideBarNodes(Side.RIGHT).size());
        assertEquals("detached", restoredGraph.getSideBarNodes(Side.RIGHT).getFirst().getDockNodeId());
    }
}
