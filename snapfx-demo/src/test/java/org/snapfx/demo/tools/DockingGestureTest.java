package org.snapfx.demo.tools;

import javafx.geometry.Point2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DockingGestureTest {
    private static final Point2D START = new Point2D(210, 170);
    private static final Point2D HEADER = new Point2D(660, 15);
    private static final Point2D TARGET = new Point2D(265, 460);

    @Test
    void holdsTheHandleAndThePreviewBeforeReleasing() {
        var path = DockingGesture.plan(START, HEADER, TARGET, START, 42);
        assertEquals(START, path.at(0));
        assertEquals(HEADER, path.at(path.press() - 15));
        assertEquals(HEADER, path.at(path.press() + 5));
        assertEquals(TARGET, path.at(path.release() - 36));
        assertEquals(TARGET, path.at(path.release() + 20));
        assertEquals(START, path.at(path.length() - 1));
        assertEquals(path, DockingGesture.plan(START, HEADER, TARGET, START, 42));
    }

    @Test
    void pointerStaysInsideTheWindowWhenReturningAlongTheSidebar() {
        var gesture = DockingGesture.plan(new Point2D(942, 270), new Point2D(942, 19),
            new Point2D(942, 19), START, 43, false, false).within(960, 540);
        for (int i = 0; i < gesture.length(); i++) {
            assertTrue(gesture.at(i).getX() < 960, "Outside sidebar at frame " + i);
        }
    }

    @Test
    void consecutiveClicksKeepThePointerOnTargetUntilTheNextApproach() {
        var first = DockingGesture.plan(START, HEADER, HEADER, START, 42, true, false);
        var second = DockingGesture.plan(HEADER, TARGET, TARGET, START, 43, false, true);
        assertEquals(HEADER, first.at(first.press()));
        assertEquals(HEADER, first.at(first.release()));
        assertEquals(first.at(first.length() - 1), second.at(0));
        assertEquals(TARGET, second.at(second.release()));
        assertEquals(START, second.at(second.length() - 1));
        assertTrue(second.release() - second.press() < 12);
    }

    @Test
    void followsAnArcAndSlowsDownAtBothEnds() {
        NaturalMouse stroke = new NaturalMouse(Point2D.ZERO, new Point2D(600, 0), 45, 80);
        double peak = stroke.at(40).distance(stroke.at(39));
        assertTrue(stroke.at(1).distance(stroke.start()) < peak / 10);
        assertTrue(stroke.at(79).distance(stroke.end()) < peak / 10);
        assertTrue(stroke.at(40).getY() > 35);
        for (int i = 1; i <= 80; i++) {
            assertTrue(stroke.at(i).getX() >= stroke.at(i - 1).getX());
        }
    }
}
