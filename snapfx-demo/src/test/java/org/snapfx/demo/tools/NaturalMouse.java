package org.snapfx.demo.tools;

import javafx.geometry.Point2D;

import java.util.Random;

/** A reproducible curved stroke with a slow start and a longer final approach. */
record NaturalMouse(Point2D start, Point2D end, double bend, int frames) {
    static NaturalMouse stroke(Point2D start, Point2D end, double secondsPerPixel, Random random) {
        double distance = start.distance(end);
        double bend = Math.min(64, distance * 0.14) * random.nextDouble(0.65, 1.0);
        int frames = (int) Math.round((0.23 + distance * secondsPerPixel) * DockingGesture.FPS);
        return new NaturalMouse(start, end, bend, frames);
    }

    NaturalMouse within(double width, double height) {
        // A quadratic curve stays inside the convex hull of its endpoints and control point.
        Point2D middle = start.midpoint(end);
        Point2D offset = normal().multiply(2 * bend);
        if (inside(middle.add(offset), width, height)) return this;
        double reversed = inside(middle.subtract(offset), width, height) ? -bend : 0;
        return new NaturalMouse(start, end, reversed, frames);
    }

    private boolean inside(Point2D point, double width, double height) {
        return point.getX() >= 1 && point.getY() >= 1 && point.getX() < width - 1 && point.getY() < height - 1;
    }

    private Point2D normal() {
        Point2D direction = end.subtract(start);
        return new Point2D(-direction.getY(), direction.getX()).normalize();
    }

    Point2D at(int frame) {
        if (frame <= 0) return start;
        if (frame >= frames) return end;
        double time = (double) frame / frames;
        double t = time + 0.18 * time * (1 - time);
        double progress = t * t * t * (10 + t * (-15 + 6 * t));
        Point2D direction = end.subtract(start);
        double offset = 4 * bend * progress * (1 - progress);
        return start.add(direction.multiply(progress)).add(normal().multiply(offset));
    }
}
