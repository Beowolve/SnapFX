package org.snapfx.demo.tools;

import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javafx.stage.Window;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Composites only demo-owned scenes, never pixels from the surrounding desktop. */
final class PreviewFrames implements AutoCloseable {
    private final Path directory;
    private final OutputStream stream;
    private final ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
    private final ImageWriteParam options = writer.getDefaultWriteParam();
    private final BufferedImage frame;
    private WritableImage scenePixels;

    PreviewFrames(Path directory, Scene scene, boolean video) throws IOException {
        this.directory = Files.createDirectories(directory);
        stream = video ? new BufferedOutputStream(Files.newOutputStream(directory.resolve("docking.mjpeg"))) : null;
        options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        options.setCompressionQuality(0.99f);
        frame = new BufferedImage((int) scene.getWidth(), (int) scene.getHeight(), BufferedImage.TYPE_INT_RGB);
    }

    void capture(Stage stage, int step, int index, DockingGesture gesture) throws IOException {
        boolean before = index == 0 && gesture.first();
        boolean preview = index == gesture.release() - 10 && gesture.drag() != null;
        boolean result = index == gesture.length() - 1;
        if (stream == null && !before && !preview && !result) return;
        Scene scene = stage.getScene();
        scenePixels = scene.snapshot(scenePixels);
        copyPixels(scenePixels, frame);
        Graphics2D graphics = frame.createGraphics();
        try {
            for (Window window : Window.getWindows()) {
                if (window instanceof Stage child && child.isShowing() && child.getOwner() == stage) {
                    drawOverlay(graphics, child, stage);
                }
            }
            if (before) save("before");
            if (result) save("step-" + step);
            Point2D cursor = gesture.at(index);
            graphics.translate(Math.round(cursor.getX()), Math.round(cursor.getY()));
            drawCursor(graphics, index, gesture);
        } finally {
            graphics.dispose();
        }
        if (preview) save("preview");
        if (result && gesture.last()) save("after");
        if (stream == null) return;

        try (var output = new MemoryCacheImageOutputStream(stream)) {
            writer.setOutput(output);
            writer.write(null, new IIOImage(frame, null, null), options);
        }
    }

    private void save(String name) throws IOException {
        ImageIO.write(frame, "png", directory.resolve(name + ".png").toFile());
    }

    private static void drawOverlay(Graphics2D graphics, Stage child, Stage stage) {
        WritableImage pixels = child.getScene().snapshot(null);
        var overlay = new BufferedImage((int) pixels.getWidth(), (int) pixels.getHeight(), BufferedImage.TYPE_INT_ARGB);
        copyPixels(pixels, overlay);
        graphics.drawImage(overlay, (int) Math.round(child.getX() - stage.getX()),
            (int) Math.round(child.getY() - stage.getY()), null);
    }

    private static void copyPixels(WritableImage source, BufferedImage target) {
        int[] pixels = ((DataBufferInt) target.getRaster().getDataBuffer()).getData();
        source.getPixelReader().getPixels(0, 0, target.getWidth(), target.getHeight(),
            PixelFormat.getIntArgbInstance(), pixels, 0, target.getWidth());
    }

    private static void drawCursor(Graphics2D g, int index, DockingGesture gesture) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int elapsed = index - (index < gesture.release() ? gesture.press() : gesture.release());
        if (elapsed >= 0 && elapsed < 21) {
            int radius = 7 + elapsed;
            g.setColor(new Color(28, 102, 213, 200 - elapsed * 9));
            g.setStroke(new BasicStroke(2));
            g.drawOval(-radius, -radius, 2 * radius, 2 * radius);
        }
        Polygon arrow = new Polygon(new int[]{0, 0, 5, 9, 13, 9, 16},
            new int[]{0, 19, 14, 23, 21, 13, 13}, 7);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Color.WHITE);
        g.draw(arrow);
        g.setColor(new Color(24, 35, 54));
        g.fill(arrow);
    }

    @Override
    public void close() throws IOException {
        writer.dispose();
        if (stream != null) stream.close();
    }
}
