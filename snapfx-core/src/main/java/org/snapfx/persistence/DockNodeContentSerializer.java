package org.snapfx.persistence;

/**
 * Optional interface for DockNode content that needs to be serialized.
 *
 * <p>Nodes that implement this interface can save and restore their content state
 * across application sessions. This is useful for editors, property panels, etc.
 * that contain user data that should be persisted.</p>
 *
 * <p>Applications choose their own JSON library. SnapFX embeds the object directly
 * under {@code contentData} to preserve existing layouts. Whitespace and property
 * order are not part of the contract.</p>
 */
public interface DockNodeContentSerializer {

    /**
     * Serializes the content state to a JSON object.
     *
     * @return a JSON object encoded as text, or {@code null} to omit content state
     */
    String serializeContent();

    /**
     * Deserializes the content state from a JSON object.
     *
     * @param data non-null JSON object encoded as text
     */
    void deserializeContent(String data);
}

