package org.snapfx.debug;

import org.snapfx.dnd.DockDragData;
import org.snapfx.dnd.DockDragService;
import org.snapfx.model.DockGraph;
import org.snapfx.model.DockNode;
import org.snapfx.model.DockPosition;
import org.snapfx.theme.DockThemeStyleClasses;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.value.WritableValue;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DockDebugOverlayTest {

    @BeforeAll
    static void initJavaFx() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException ignored) {
            // JavaFX toolkit already started by another test class.
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void testInspectorDetachesAndResumesWithoutDuplicateListeners() {
        runOnFxThreadAndWaitResult(() -> {
            DockGraph graph = new DockGraph();
            AtomicInteger rebuilds = new AtomicInteger();
            DockGraphDebugView inspector = new DockGraphDebugView(graph, new DockDragService(graph)) {
                @Override
                public void rebuildTree() {
                    super.rebuildTree();
                    rebuilds.incrementAndGet();
                }
            };
            StackPane host = new StackPane(inspector);
            Scene scene = new Scene(host);
            for (int i = 0; i < 5; i++) {
                host.getChildren().clear();
                rebuilds.set(0);
                graph.setLocked(true);
                graph.setRoot(new DockNode(new Label("Tool"), "Tool"));
                assertEquals(0, rebuilds.get());
                host.getChildren().add(inspector);
                assertEquals(1, rebuilds.get());
                graph.setLocked(false);
                assertEquals(2, rebuilds.get());
            }
            return scene;
        });
    }

    @Test
    void testOverlayStopsObservingDetachedDragState() {
        runOnFxThreadAndWaitResult(() -> {
            DockGraph graph = new DockGraph();
            DockDragService service = new DockDragService(graph);
            DockDebugOverlay overlay = new DockDebugOverlay(graph, service);
            StackPane host = new StackPane(overlay);
            Scene scene = new Scene(host);
            host.getChildren().clear();
            service.startDrag(new DockNode(new Label("Panel"), "Panel"), createPrimaryPressEvent(scene));
            service.updateDrag(pointerEvent(scene, true));
            assertFalse(overlay.isVisible());
            host.getChildren().add(overlay);
            assertTrue(overlay.isVisible());
            service.cancelDrag();
            assertFalse(overlay.isVisible());
            return scene;
        });
    }

    @Test
    void testOverlayPollsOnlyDuringVisibleDrag() throws InterruptedException {
        AtomicInteger refreshes = new AtomicInteger();
        DockGraph graph = new DockGraph();
        DockDragService service = new DockDragService(graph);
        Stage stage = runOnFxThreadAndWaitResult(() -> {
            DockDebugOverlay overlay = new DockDebugOverlay(graph, service) {
                @Override
                void refreshFromDragService() {
                    refreshes.incrementAndGet();
                    super.refreshFromDragService();
                }
            };
            Stage owner = new Stage();
            owner.setScene(new Scene(new StackPane(overlay), 300, 200));
            owner.show();
            return owner;
        });
        try {
            assertEquals(0, countRefreshes(refreshes, () -> {}));
            assertTrue(countRefreshes(refreshes, () -> {
                service.startDrag(new DockNode(new Label("Panel"), "Panel"), createPrimaryPressEvent(stage.getScene()));
                service.updateDrag(pointerEvent(stage.getScene(), true));
            }) > 0);
            assertEquals(0, countRefreshes(refreshes, stage::hide));
            assertTrue(countRefreshes(refreshes, stage::show) > 0);
            assertEquals(0, countRefreshes(refreshes, service::cancelDrag));
        } finally {
            runOnFxThreadAndWaitResult(() -> {
                service.cancelDrag();
                stage.close();
                return null;
            });
        }
    }

    private int countRefreshes(AtomicInteger refreshes, Runnable action) throws InterruptedException {
        CountDownLatch frames = new CountDownLatch(1);
        runOnFxThreadAndWaitResult(() -> {
            action.run();
            refreshes.set(0);
            new AnimationTimer() {
                int count;

                @Override
                public void handle(long now) {
                    if (++count == 4) {
                        stop();
                        frames.countDown();
                    }
                }
            }.start();
            return null;
        });
        assertTrue(frames.await(5, TimeUnit.SECONDS));
        return refreshes.get();
    }

    @Test
    void testHudUsesManagedPrefSizedPanel() {
        DockDebugOverlay overlay = runOnFxThreadAndWaitResult(() -> {
            DockGraph dockGraph = new DockGraph();
            DockDragService dragService = new DockDragService(dockGraph);
            return new DockDebugOverlay(dockGraph, dragService);
        });

        assertTrue(overlay.isManaged(), "HUD should be managed so StackPane alignment/margins layout it");
        assertTrue(overlay.getStyleClass().contains(DockThemeStyleClasses.DOCK_DEBUG_PANEL));
        assertEqualsUsePrefSize(overlay.getMaxWidth());
        assertEqualsUsePrefSize(overlay.getMaxHeight());
        assertNotNull(overlay.getBackground(), "HUD should render a visible panel background");
        assertFalse(overlay.isVisible(), "HUD should stay hidden while no drag is active");
    }

    @Test
    void dragObserversCannotPublishAnUnstartedGesture() {
        var service = new DockDragService(new DockGraph());
        assertFalse(WritableValue.class.isInstance(service.currentDragProperty()));
    }

    @Test
    void testHudRefreshesTargetAndZoneForMutatedDragData() {
        DockDebugOverlay overlay = runOnFxThreadAndWaitResult(() -> {
            DockGraph dockGraph = new DockGraph();
            DockDragService dragService = new DockDragService(dockGraph);
            DockDebugOverlay created = new DockDebugOverlay(dockGraph, dragService);

            Scene scene = new Scene(new StackPane(), 300, 200);
            DockNode dragged = new DockNode(new Label("Dragged"), "Dragged");
            DockNode target = new DockNode(new Label("Target"), "Target");

            dragService.startDrag(dragged, createPrimaryPressEvent(scene));
            DockDragData data = dragService.getCurrentDrag();
            dragService.updateDrag(pointerEvent(scene, true));
            created.refreshFromDragService();

            assertTrue(created.getHudTextForTest().contains("Target: none"));
            assertTrue(created.getHudTextForTest().contains("Zone: none"));

            data.setDropTarget(target);
            data.setDropPosition(DockPosition.RIGHT);
            created.refreshFromDragService();

            assertTrue(created.getHudTextForTest().contains("Target: Target"));
            assertTrue(created.getHudTextForTest().contains("Zone: RIGHT"));
            return created;
        });

        assertNotNull(overlay);
    }

    private static void assertEqualsUsePrefSize(double value) {
        assertTrue(Double.compare(value, Region.USE_PREF_SIZE) == 0, "Expected USE_PREF_SIZE but was " + value);
    }

    private <T> T runOnFxThreadAndWaitResult(FxSupplier<T> supplier) {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        try {
            assertTrue(latch.await(10, TimeUnit.SECONDS), "Timed out waiting for FX thread");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("Interrupted while waiting for FX thread", e);
        }
        if (error.get() != null) {
            throw new AssertionError("FX thread action failed", error.get());
        }
        return result.get();
    }

    private MouseEvent createPrimaryPressEvent(Scene scene) {
        return pointerEvent(scene, false);
    }

    private MouseEvent pointerEvent(Scene scene, boolean dragged) {
        var source = scene.getRoot();
        return new MouseEvent(
            source,
            source,
            dragged ? MouseEvent.MOUSE_DRAGGED : MouseEvent.MOUSE_PRESSED,
            0,
            0,
            dragged ? 140 : 120,
            90,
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
            new PickResult(source, 0, 0)
        );
    }

    @FunctionalInterface
    private interface FxSupplier<T> {
        T get();
    }
}
