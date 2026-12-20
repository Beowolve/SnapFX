package org.snapfx.demo.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Renders the documentation reel from tracked walkthroughs without controlling the desktop. */
final class ShowcaseFilm {
    record Chapter(String slug, int seconds, String first, String second, String line, String detail) { }

    static final List<Chapter> CHAPTERS = List.of(
        new Chapter("dock", 6, "Drag.", "Dock.", "Preview the drop zone.", "Split the workspace."),
        new Chapter("tabs", 4, "Group.", "Reorder.", "Drag a tab to the front.", "Keep related tools together."),
        new Chapter("maximize", 6, "Expand.", "Restore.", "Give a group more room.", "Return to the same split."),
        new Chapter("snap", 6, "Float.", "Snap.", "Move a panel out.", "Snap it to the edge."),
        new Chapter("pin", 6, "Hide.", "Pin.", "Tuck tools away.", "Pin them when needed."),
        new Chapter("actions", 8, "Lock.", "Clear.", "Freeze the layout.", "Keep your commands live."),
        new Chapter("themes", 4, "Light.", "Dark.", "Switch themes", "across the workspace."),
        new Chapter("debug", 4, "Move.", "Inspect.", "Watch the layout tree", "update as you dock."),
        new Chapter("persistence", 8, "Save.", "Restore.", "Bring back a layout", "in one step.")
    );
    private static final int INTRO = 2;
    private static final int OUTRO = 4;
    private static final int FPS = 30;
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final Color CYAN = new Color(0x42e0fa);
    private static final Color SOFT = new Color(0xadcae9);
    private static final Color WHITE = new Color(0xf6fbff);
    private final BufferedImage background = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_3BYTE_BGR);
    private final BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_3BYTE_BGR);
    private final BufferedImage logo;
    private final Graphics2D g = frame.createGraphics();
    private final Path output;
    private final String encoder;
    private final String version;

    private ShowcaseFilm(String encoder, String version, Path output) throws IOException {
        this.encoder = encoder;
        this.version = version;
        this.output = Files.createDirectories(output);
        logo = ImageIO.read(Path.of("snapfx-demo/src/main/resources/images/snapfx.png").toFile());
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Graphics2D backdrop = background.createGraphics();
        backdrop.setPaint(new RadialGradientPaint(1610, 205, 1430, new float[]{0, 0.6f, 1},
            new Color[]{new Color(0x093d88), new Color(0x081d3e), new Color(0x040b1a)}));
        backdrop.fillRect(0, 0, WIDTH, HEIGHT);
        backdrop.setColor(new Color(112, 188, 255, 40));
        for (int x = 0; x < WIDTH; x += 72) {
            for (int y = 0; y < HEIGHT; y += 72) backdrop.fillOval(x, y, 3, 3);
        }
        backdrop.dispose();
    }

    /** Renders local review files, leaving tracked assets untouched.
     * @param args FFmpeg executable, release version, output directory and music track ID
     * @throws Exception if a source is missing or encoding fails
     */
    public static void main(String[] args) throws Exception {
        if (args.length != 4 || !args[1].matches("[0-9]+\\.[0-9]+\\.[0-9]+")) {
            throw new IllegalArgumentException("Use scripts/update-showcase.ps1 to supply the release version.");
        }
        var film = new ShowcaseFilm(args[0], args[1], Path.of(args[2]));
        try {
            film.render(args[3]);
        } finally {
            film.g.dispose();
        }
    }

    static int duration() {
        return INTRO + CHAPTERS.stream().mapToInt(Chapter::seconds).sum() + OUTRO;
    }

    private Process ffmpeg(String... arguments) throws IOException {
        var command = new ArrayList<>(List.of(encoder, "-loglevel", "error", "-y"));
        command.addAll(List.of(arguments));
        return new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    }

    private static void verify(Process process) throws InterruptedException, IOException {
        if (process.waitFor() != 0) throw new IOException("FFmpeg failed. Check the preceding diagnostic.");
    }

    // Keep the original tempo for the current cut. Retiming preserves pitch for future edits.
    static String musicFilter(int seconds) {
        if (seconds == 58) return "anull";
        return "atempo=" + (58.0 / seconds) + ",apad,atrim=duration=" + seconds;
    }

    private void render(String music) throws IOException, InterruptedException {
        if (!music.matches("[a-z]+(-[a-z]+)*")) throw new IllegalArgumentException("Invalid music track ID");
        Path score = Path.of("docs", "music", music + ".flac");
        if (!Files.isRegularFile(score)) throw new IOException("Missing soundtrack: " + score);
        String title = "title=SnapFX " + version;
        String full = output.resolve("full.mp4").toString();
        Process encoding = ffmpeg("-f", "rawvideo", "-pix_fmt", "bgr24", "-s", WIDTH + "x" + HEIGHT,
            "-r", Integer.toString(FPS), "-i", "-", "-i", score.toString(), "-af", musicFilter(duration()),
            "-metadata", "comment=Soundtrack: " + music, "-c:v", "libx264", "-preset", "veryfast", "-crf", "15",
            "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "224k", "-movflags", "+faststart", "-metadata", title, full);
        try (var stream = encoding.getOutputStream()) {
            byte[] pixels = bytes(frame);
            for (int i = 0; i < INTRO * FPS; i++) {
                card(i, true);
                if (i >= INTRO * FPS - 6) wipe(i - INTRO * FPS);
                if (i == FPS) ImageIO.write(frame, "png", output.resolve("poster.png").toFile());
                stream.write(pixels);
            }
            for (int i = 0; i < CHAPTERS.size(); i++) renderChapter(i, stream);
            for (int i = 0; i < OUTRO * FPS; i++) {
                card(i, false);
                if (i < 6) wipe(i);
                stream.write(pixels);
            }
        } finally {
            verify(encoding);
        }
        verify(ffmpeg("-i", full, "-an", "-map_metadata", "-1", "-vf", "scale=1280:720:flags=lanczos", "-c:v", "libx264",
            "-crf", "20", "-movflags", "+faststart", "-metadata", title, output.resolve("web.mp4").toString()));
        Files.writeString(output.resolve("showcase.json"),
            "{\"version\": \"" + version + "\", \"seconds\": " + duration() + "}\n");
    }

    private static byte[] bytes(BufferedImage image) {
        return ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
    }

    // Count packets instead of assuming that pointer gestures take the same time on every recording.
    private int frameCount(String source) throws IOException, InterruptedException {
        Process probe = ffmpeg("-i", source, "-map", "0:v:0", "-c", "copy", "-f", "framecrc", "-");
        int count;
        try (var reader = probe.inputReader()) {
            count = Math.toIntExact(reader.lines().filter(line -> line.startsWith("0,")).count());
        }
        verify(probe);
        if (count < 2) throw new IOException("Empty recording: " + source);
        return count;
    }

    static int sourceFrame(int index, int total, int sourceFrames) {
        return (int) Math.round(index * (sourceFrames - 1.0) / (total - 1));
    }

    private void renderChapter(int number, OutputStream stream) throws IOException, InterruptedException {
        Chapter chapter = CHAPTERS.get(number);
        String source = "website/static/img/" + chapter.slug() + ".webm";
        System.out.println("Rendering " + source);
        int count = frameCount(source);
        int total = chapter.seconds() * FPS;
        var clip = new BufferedImage(960, 540, BufferedImage.TYPE_3BYTE_BGR);
        byte[] raw = bytes(clip);
        Process decoder = ffmpeg("-i", source, "-vf", "scale=960:540", "-fps_mode", "passthrough",
            "-pix_fmt", "bgr24", "-f", "rawvideo", "-");
        try (var input = decoder.getInputStream()) {
            int current = -1;
            for (int i = 0; i < total; i++) {
                int target = sourceFrame(i, total, count);
                while (current < target) {
                    if (input.readNBytes(raw, 0, raw.length) != raw.length) throw new EOFException(source);
                    current++;
                }
                scene(number, i, clip);
                if (number % 3 == 0 && i < 6) wipe(i);
                if (number % 3 == 2 && i >= total - 6) wipe(i - total);
                stream.write(bytes(frame));
            }
        } finally {
            verify(decoder);
        }
    }

    private int text(String value, int x, int baseline, int size, Color color, boolean centered) {
        g.setFont(new Font("Segoe UI", Font.BOLD, size));
        int width = g.getFontMetrics().stringWidth(value);
        g.setColor(color);
        g.drawString(value, centered ? x - width / 2 : x, baseline);
        return x + width;
    }

    private void brand(int x, int y, int size) {
        g.drawImage(logo, x, y, size, size, null);
        int baseline = y + size * 4 / 5;
        int fontSize = (int) (size * 0.86);
        int edge = text("Snap", x + size + size / 6, baseline, fontSize, WHITE, false);
        text("FX", edge, baseline, fontSize, CYAN, false);
    }

    private static int offset(int index) {
        return (int) (70 * Math.pow(1 - Math.clamp(index / 15.0, 0, 1), 4));
    }

    private void card(int index, boolean opening) {
        g.drawImage(background, 0, 0, null);
        for (int i = 0; i < 4; i++) {
            int m = 40 + i * 30 + offset(index) + index / 6;
            g.setColor(new Color(60, 170, 255, 50 + 36 * i));
            g.drawRoundRect(m, m, WIDTH - 2 * m, HEIGHT - 2 * m, 56, 56);
        }
        brand(565, 310 + offset(index), 200);
        text(opening ? "Docking for JavaFX" : "snapfx.org", 960, 638, 78, opening ? WHITE : CYAN, true);
        String subtitle = opening ? "S N A P F X     /     " : "MIT LICENSE     /     MAVEN CENTRAL     /     ";
        text(subtitle + version, 960, 762, 32, opening ? CYAN : SOFT, true);
        if (!opening && index >= OUTRO * FPS - 18) {
            g.setColor(new Color(0, 0, 0, 255 * (index - OUTRO * FPS + 18) / 17));
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }
    }

    // Bridge each three-chapter section with a short diagonal sweep across the cut.
    private void wipe(int index) {
        int center = WIDTH / 2 + index * 455;
        for (Color color : List.of(CYAN, new Color(0x1c63f5), new Color(0x06172e))) {
            g.setColor(color);
            g.fillPolygon(new int[]{center - 1030, center + 1420, center + 1120, center - 1330},
                new int[]{0, 0, HEIGHT, HEIGHT}, 4);
            center -= 95;
        }
    }

    private void scene(int number, int index, BufferedImage clip) {
        Chapter chapter = CHAPTERS.get(number);
        g.drawImage(background, 0, 0, null);
        brand(90, 71, 62);
        text("JAVAFX    /    " + version, 1630, 110, 24, SOFT, false);
        text(String.format(Locale.ROOT, "%02d   /   %02d", number + 1, CHAPTERS.size()), 90, 315, 30, CYAN, false);
        text(chapter.first(), 86, 466 + offset(index), 105, WHITE, false);
        text(chapter.second(), 86, 589 + offset(index - 2), 105, CYAN, false);
        text(chapter.line(), 90, 725, 32, SOFT, false);
        text(chapter.detail(), 90, 774, 32, SOFT, false);
        int x = 600 + offset(index);
        g.setColor(new Color(0x112642));
        g.fillRoundRect(x - 10, 158, 1252, 752, 36, 36);
        g.setColor(new Color(0x4d789f));
        g.drawRoundRect(x - 10, 158, 1252, 752, 36, 36);
        for (int i = 0; i < 3; i++) {
            g.setColor(i == 0 ? CYAN : SOFT);
            g.fillOval(x + 14 + i * 22, 178, 10, 10);
        }
        text("SnapFX", x + 616, 190, 19, SOFT, true);
        g.drawImage(clip, x, 207, 1232, 693, null);
        int step = 1750 / CHAPTERS.size();
        for (int i = 0; i < CHAPTERS.size(); i++) {
            int start = 90 + i * step;
            g.setColor(new Color(0x203753));
            g.fillRoundRect(start, 978, step - 12, 6, 6, 6);
            if (i > number) continue;
            g.setColor(CYAN);
            int length = i == number ? (step - 12) * (index + 1) / (chapter.seconds() * FPS) : step - 12;
            g.fillRoundRect(start, 978, length, 6, 6, 6);
        }
    }
}
