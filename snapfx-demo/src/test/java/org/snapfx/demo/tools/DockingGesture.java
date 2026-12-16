package org.snapfx.demo.tools;

import javafx.geometry.Point2D;

import java.util.Random;

/** A single grab, drag, deliberate hover and release, timed in output frames. */
record DockingGesture(NaturalMouse approach, NaturalMouse drag, NaturalMouse retreat, boolean first, boolean last) {
    static final int FPS = 60;
    private static final int LEAD = 54;
    private static final int LOOK = 24;
    private static final int GRIP = 10;
    private static final int PREVIEW = 42;
    private static final int SETTLE = 29;
    private static final int TAIL = 78;

    static DockingGesture plan(Point2D origin, Point2D handle, Point2D target, Point2D rest, long seed) {
        return plan(origin, handle, target, rest, seed, true, true);
    }

    static DockingGesture plan(Point2D origin, Point2D handle, Point2D target, Point2D rest,
                               long seed, boolean first, boolean last) {
        Random random = new Random(seed);
        NaturalMouse approach = NaturalMouse.stroke(origin, handle, 0.0011, random);
        NaturalMouse drag = handle.equals(target) ? null : NaturalMouse.stroke(handle, target, 0.0020, random);
        NaturalMouse retreat = NaturalMouse.stroke(target, rest, 0.0013, random);
        return new DockingGesture(approach, drag, retreat, first, last);
    }

    DockingGesture within(double width, double height) {
        return new DockingGesture(approach.within(width, height), drag == null ? null : drag.within(width, height),
            retreat.within(width, height), first, last);
    }

    int press() {
        return (first ? LEAD : 0) + approach.frames() + LOOK;
    }

    int release() {
        return press() + (drag == null ? 7 : GRIP + drag.frames() + PREVIEW);
    }

    int length() {
        return release() + SETTLE + (last ? retreat.frames() + TAIL : 14);
    }

    Point2D at(int frame) {
        if (frame < press()) return approach.at(frame - (first ? LEAD : 0));
        if (frame < release()) return drag == null ? approach.end() : drag.at(frame - press() - GRIP);
        if (!last) return retreat.start();
        return retreat.at(frame - release() - SETTLE);
    }
}
