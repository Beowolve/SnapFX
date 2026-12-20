package example;

import javafx.beans.property.IntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Binds one FXML view to the application-owned count. */
final class CounterController {
    private final IntegerProperty count;
    @FXML private Label value;

    CounterController(IntegerProperty count) {
        this.count = count;
    }

    @FXML
    private void initialize() {
        value.textProperty().bind(count.asString("Count: %d"));
    }

    @FXML
    private void increment() {
        count.set(count.get() + 1);
    }

    void dispose() {
        value.textProperty().unbind();
    }
}
