package org.snapfx;

import com.google.gson.Gson;
import javafx.beans.property.StringProperty;
import javafx.scene.Node;
import javafx.scene.control.Label;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.StringJoiner;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SnapFXModuleTest {
    @Test
    void consumerCanUsePublicJavaFxTypesThroughSnapFX(@TempDir Path temp) throws Exception {
        Path descriptor = Files.writeString(temp.resolve("module-info.java"),
            "module consumer { requires org.snapfx; }");
        Path client = Files.writeString(temp.resolve("Panel.java"), """
            package consumer;

            import javafx.beans.property.StringProperty;
            import javafx.scene.Node;
            import javafx.scene.control.Label;
            import org.snapfx.SnapFX;

            class Panel {
                StringProperty create(SnapFX framework) {
                    Node content = new Label("Content");
                    return framework.dock(content, "Panel").titleProperty();
                }
            }
            """);
        StringJoiner modules = new StringJoiner(File.pathSeparator);
        for (Class<?> type : new Class<?>[]{SnapFX.class, StringProperty.class, Node.class, Label.class, Gson.class}) {
            modules.add(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
        }
        var errors = new ByteArrayOutputStream();
        int result = ToolProvider.getSystemJavaCompiler().run(null, null, errors,
            "--module-path", modules.toString(), "-d", temp.resolve("classes").toString(),
            descriptor.toString(), client.toString());
        assertEquals(0, result, errors::toString);
    }
}
