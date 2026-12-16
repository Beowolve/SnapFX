package org.snapfx.persistence.internal;

import org.snapfx.model.DockElement;
import org.snapfx.model.DockGraph;
import org.snapfx.persistence.DockLayoutLoadException;
import org.snapfx.persistence.DockLayoutSerializer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Handles snapshot JSON composition, parsing, and validation for layouts that include floating windows.
 *
 * <p>This service encapsulates snapshot-specific JSON handling so {@code SnapFX} can delegate
 * snapshot concerns instead of owning all parsing/validation helpers directly.</p>
 */
public final class DockLayoutSnapshotService {
    private static final String SNAPSHOT_MAIN_LAYOUT_KEY = "mainLayout";
    private static final String SNAPSHOT_FLOATING_WINDOWS_KEY = "floatingWindows";
    private static final String SNAPSHOT_FLOATING_LAYOUT_KEY = "layout";
    private static final String SNAPSHOT_FLOATING_X_KEY = "x";
    private static final String SNAPSHOT_FLOATING_Y_KEY = "y";
    private static final String SNAPSHOT_FLOATING_WIDTH_KEY = "width";
    private static final String SNAPSHOT_FLOATING_HEIGHT_KEY = "height";
    private static final String SNAPSHOT_FLOATING_ALWAYS_ON_TOP_KEY = "alwaysOnTop";

    private final Gson snapshotGson = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Creates a snapshot service with default JSON configuration.
     */
    public DockLayoutSnapshotService() {
    }

    /**
     * Builds snapshot JSON from main-layout JSON and floating-window entries.
     *
     * @param mainLayoutJson main-layout JSON payload
     * @param floatingWindows serialized floating-window entries
     * @return full snapshot JSON string
     */
    public String createSnapshotJson(String mainLayoutJson, JsonArray floatingWindows) {
        JsonObject snapshot = new JsonObject();
        snapshot.add(SNAPSHOT_MAIN_LAYOUT_KEY, parseJsonObjectOrEmpty(mainLayoutJson));
        snapshot.add(SNAPSHOT_FLOATING_WINDOWS_KEY, floatingWindows == null ? new JsonArray() : floatingWindows);
        return snapshotGson.toJson(snapshot);
    }

    /**
     * Builds one floating-window snapshot entry.
     *
     * @param layoutJson serialized floating-layout JSON
     * @param x preferred x position, or {@code null}
     * @param y preferred y position, or {@code null}
     * @param width preferred width
     * @param height preferred height
     * @param alwaysOnTop always-on-top state
     * @return snapshot entry JSON object
     */
    public JsonObject createFloatingWindowEntry(
        String layoutJson,
        Double x,
        Double y,
        double width,
        double height,
        boolean alwaysOnTop
    ) {
        JsonObject floatingData = new JsonObject();
        floatingData.add(SNAPSHOT_FLOATING_LAYOUT_KEY, parseJsonObjectOrEmpty(layoutJson));
        addOptionalNumber(floatingData, SNAPSHOT_FLOATING_X_KEY, x);
        addOptionalNumber(floatingData, SNAPSHOT_FLOATING_Y_KEY, y);
        floatingData.addProperty(SNAPSHOT_FLOATING_WIDTH_KEY, width);
        floatingData.addProperty(SNAPSHOT_FLOATING_HEIGHT_KEY, height);
        floatingData.addProperty(SNAPSHOT_FLOATING_ALWAYS_ON_TOP_KEY, alwaysOnTop);
        return floatingData;
    }

    /**
     * Attempts to parse snapshot JSON that includes {@code mainLayout} and optional floating windows.
     *
     * @param json snapshot JSON string
     * @return parsed snapshot, or {@code null} when the payload is not snapshot-shaped
     * @throws DockLayoutLoadException if a snapshot entry is malformed
     */
    public DockLayoutSnapshot tryParseSnapshot(String json) throws DockLayoutLoadException {
        if (json == null || json.isBlank()) {
            return null;
        }

        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                return null;
            }
            JsonObject snapshotJson = parsed.getAsJsonObject();
            JsonElement mainLayoutElement = snapshotJson.get(SNAPSHOT_MAIN_LAYOUT_KEY);
            if (mainLayoutElement == null && !snapshotJson.has(SNAPSHOT_FLOATING_WINDOWS_KEY)) {
                return null;
            }
            if (mainLayoutElement == null || !mainLayoutElement.isJsonObject()) {
                throw new DockLayoutLoadException("Expected a main layout object.", "$.mainLayout");
            }

            JsonObject mainLayout = mainLayoutElement.getAsJsonObject();
            List<DockFloatingWindowSnapshot> snapshots = new ArrayList<>();
            JsonElement floatingWindowsElement = snapshotJson.get(SNAPSHOT_FLOATING_WINDOWS_KEY);
            if (floatingWindowsElement != null) {
                if (!floatingWindowsElement.isJsonArray()) {
                    throw new DockLayoutLoadException("Expected a floating window array.", "$.floatingWindows");
                }
                for (JsonElement entry : floatingWindowsElement.getAsJsonArray()) {
                    snapshots.add(parseFloatingWindow(entry, snapshots.size()));
                }
            }
            return new DockLayoutSnapshot(mainLayout, snapshots);
        } catch (JsonSyntaxException ignored) {
            return null;
        }
    }

    private DockFloatingWindowSnapshot parseFloatingWindow(JsonElement entry, int index) throws DockLayoutLoadException {
        String path = "$.floatingWindows[" + index + "]";
        if (!entry.isJsonObject()) {
            throw new DockLayoutLoadException("Expected a floating window object.", path);
        }
        JsonObject window = entry.getAsJsonObject();
        JsonElement layout = window.get(SNAPSHOT_FLOATING_LAYOUT_KEY);
        if (layout == null || !layout.isJsonObject()) {
            throw new DockLayoutLoadException("Expected a floating layout object.", path + ".layout");
        }
        return new DockFloatingWindowSnapshot(
            layout.getAsJsonObject(),
            readOptionalFiniteDouble(window, SNAPSHOT_FLOATING_X_KEY),
            readOptionalFiniteDouble(window, SNAPSHOT_FLOATING_Y_KEY),
            readOptionalFiniteDouble(window, SNAPSHOT_FLOATING_WIDTH_KEY),
            readOptionalFiniteDouble(window, SNAPSHOT_FLOATING_HEIGHT_KEY),
            readOptionalBoolean(window, SNAPSHOT_FLOATING_ALWAYS_ON_TOP_KEY)
        );
    }

    /**
     * A decoded floating layout ready to display after the main graph loads.
     *
     * @param snapshot saved window settings
     * @param root restored non-empty window root
     */
    public record DockPreparedWindow(DockFloatingWindowSnapshot snapshot, DockElement root) {}

    /**
     * Decodes each floating tree once in isolation before applying the main layout.
     * The main serializer builds the complete tree and sidebar entries before updating its graph.
     *
     * @param snapshot parsed snapshot
     * @param main serializer for the live main graph
     * @param serializers creates configured serializers for isolated floating graphs
     * @return non-empty floating trees in snapshot order
     * @throws DockLayoutLoadException if any tree cannot be decoded
     */
    public List<DockPreparedWindow> loadSnapshot(DockLayoutSnapshot snapshot, DockLayoutSerializer main,
            Function<DockGraph, DockLayoutSerializer> serializers) throws DockLayoutLoadException {
        List<DockPreparedWindow> windows = new ArrayList<>();
        for (int i = 0; i < snapshot.floatingWindows().size(); i++) {
            DockFloatingWindowSnapshot window = snapshot.floatingWindows().get(i);
            DockGraph graph = new DockGraph();
            deserialize(serializers.apply(graph), window.layout(), "$.floatingWindows[" + i + "].layout");
            if (graph.getRoot() != null) {
                windows.add(new DockPreparedWindow(window, graph.getRoot()));
            }
        }
        deserialize(main, snapshot.mainLayout(), "$.mainLayout");
        return windows;
    }

    private void deserialize(DockLayoutSerializer serializer, JsonObject layout, String path)
            throws DockLayoutLoadException {
        try {
            serializer.deserialize(snapshotGson.toJson(layout));
        } catch (DockLayoutLoadException e) {
            throw rebaseLoadException(e, path);
        }
    }

    private DockLayoutLoadException rebaseLoadException(DockLayoutLoadException exception, String basePath) {
        if (exception == null) {
            return new DockLayoutLoadException("Layout could not be loaded.", basePath);
        }
        String location = combineJsonPath(basePath, exception.getLocation());
        return new DockLayoutLoadException(exception.getMessage(), location, exception.getCause());
    }

    private String combineJsonPath(String basePath, String nestedPath) {
        String base = (basePath == null || basePath.isBlank()) ? "$" : basePath;
        if (nestedPath == null || nestedPath.isBlank() || "$".equals(nestedPath)) {
            return base;
        }
        if (!nestedPath.startsWith("$")) {
            return base + "." + nestedPath;
        }
        String nestedSuffix = nestedPath.substring(1);
        if (nestedSuffix.isBlank()) {
            return base;
        }
        if (nestedSuffix.startsWith(".")) {
            return base + nestedSuffix;
        }
        return base + "." + nestedSuffix;
    }

    private JsonObject parseJsonObjectOrEmpty(String json) {
        if (json == null || json.isBlank()) {
            return new JsonObject();
        }
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (parsed.isJsonObject()) {
                return parsed.getAsJsonObject();
            }
        } catch (JsonSyntaxException ignored) {
            // Ignore invalid data and return empty object fallback.
        }
        return new JsonObject();
    }

    private void addOptionalNumber(JsonObject object, String key, Double value) {
        if (object == null || key == null || !isFiniteNumber(value)) {
            return;
        }
        object.addProperty(key, value);
    }

    private Double readOptionalFiniteDouble(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key)) {
            return null;
        }
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            return null;
        }
        double parsed = value.getAsDouble();
        if (!Double.isFinite(parsed)) {
            return null;
        }
        return parsed;
    }

    private Boolean readOptionalBoolean(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key)) {
            return null;
        }
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            return null;
        }
        return value.getAsBoolean();
    }

    private boolean isFiniteNumber(Double value) {
        return value != null && Double.isFinite(value);
    }

    /**
     * Parsed snapshot payload containing main layout and optional floating windows.
     *
     * @param mainLayout parsed main-layout JSON object
     * @param floatingWindows parsed floating-window snapshots
     */
    public record DockLayoutSnapshot(JsonObject mainLayout, List<DockFloatingWindowSnapshot> floatingWindows) {
    }

    /**
     * Parsed floating-window snapshot payload.
     *
     * @param layout floating-layout JSON object
     * @param x preferred x position, or {@code null}
     * @param y preferred y position, or {@code null}
     * @param width preferred width, or {@code null}
     * @param height preferred height, or {@code null}
     * @param alwaysOnTop preferred always-on-top state, or {@code null}
     */
    public record DockFloatingWindowSnapshot(
        JsonObject layout,
        Double x,
        Double y,
        Double width,
        Double height,
        Boolean alwaysOnTop
    ) {
    }
}
