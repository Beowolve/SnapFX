package org.snapfx.demo.tools;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.robot.Robot;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.Window;

import javafx.util.Duration;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Plays a verified interaction sequence and records its application-owned windows. */
public final class DockingPreview extends Application {
    private static Throwable failure;
    private Stage stage;
    private List<MediaScene.Action> actions;
    private int step;
    private Robot robot;
    private Point2D originalPointer;
    private Point2D lastPosition;
    private DockingGesture gesture;
    private PreviewFrames frames;
    private boolean pressed;
    private int index;
    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            tick();
        }
    };

    /** Launches the opt-in recording and reports capture errors to Gradle.
     * @param args output directory, scenario and capture mode
     */
    public static void main(String[] args) {
        launch(args);
        if (failure != null) throw new IllegalStateException("Recording failed", failure);
    }

    /** Opens the isolated demo scene before measuring any interaction targets.
     * @param window the capture window
     */
    @Override
    public void start(Stage window) {
        stage = window;
        actions = new MediaScene(stage).open(getParameters().getUnnamed().get(1));
        stage.getScene().addEventFilter(KeyEvent.KEY_PRESSED, this::cancel);
        PauseTransition warmup = new PauseTransition(Duration.seconds(1));
        warmup.setOnFinished(event -> begin());
        warmup.play();
    }

    private void cancel(KeyEvent event) {
        if (event.getCode() == KeyCode.ESCAPE) abort(new IllegalStateException("Capture cancelled"));
    }

    private void begin() {
        try {
            Rectangle2D screen = Screen.getPrimary().getVisualBounds();
            if (!stage.isFocused() || !screen.contains(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight())) {
                throw new IllegalStateException("The whole demo must be visible and focused");
            }
            var args = getParameters().getUnnamed();
            Path directory = Path.of(args.getFirst());
            if (!args.get(1).equals("Docking")) directory = directory.resolve(args.get(1));
            frames = new PreviewFrames(directory, stage.getScene(), args.get(2).equals("video"));
            gesture = plan(new Point2D(358, 215));
            robot = new Robot();
            originalPointer = robot.getMousePosition();
            move(gesture.at(0));
            timer.start();
        } catch (Exception ex) {
            abort(ex);
        }
    }

    private DockingGesture plan(Point2D origin) {
        return actions.get(step).plan(origin, step, actions.size()).within(stage.getWidth(), stage.getHeight());
    }

    private void move(Point2D point) {
        lastPosition = stage.getScene().getRoot().localToScreen(point);
        if (point.getX() < 0 || point.getY() < 0 || point.getX() >= stage.getWidth() || point.getY() >= stage.getHeight()) {
            throw new IllegalStateException("Recording target outside the demo: " + point);
        }
        robot.mouseMove(lastPosition);
    }

    private void tick() {
        try {
            if (!stage.isShowing() || !hasFocus() ||
                robot.getMousePosition().distance(lastPosition) > 3) {
                throw new IllegalStateException("Focus or cursor changed during capture at frame " + index);
            }
            // Capture the input from the preceding pulse, after JavaFX dispatched its events.
            frames.capture(stage, step + 1, index, gesture);
            index++;
            if (index == gesture.length()) {
                advance();
                return;
            }
            move(gesture.at(index));
            if (index == gesture.press()) {
                pressed = true;
                robot.mousePress(MouseButton.PRIMARY);
            } else if (index == gesture.release()) {
                release();
            }
        } catch (Exception ex) {
            abort(ex);
        }
    }

    private boolean hasFocus() {
        return stage.isFocused() || Window.getWindows().stream().anyMatch(window ->
            window instanceof Stage child && child.getOwner() == stage && child.isFocused());
    }

    private void advance() {
        actions.get(step).verify();
        if (++step == actions.size()) {
            timer.stop();
            robot.mouseMove(originalPointer);
            Platform.exit();
            return;
        }
        Point2D previous = gesture.at(index - 1);
        gesture = plan(previous);
        index = 0;
    }

    private void abort(Exception ex) {
        failure = ex;
        timer.stop();
        release();
        Platform.exit();
    }

    private void release() {
        if (pressed) {
            robot.mouseRelease(MouseButton.PRIMARY);
            pressed = false;
        }
    }

    /** Releases the pointer and closes the recording on shutdown.
     * @throws IOException if the output cannot be closed
     */
    @Override
    public void stop() throws IOException {
        timer.stop();
        release();
        if (frames != null) frames.close();
    }
}
