module example {
    requires org.snapfx;
    requires javafx.fxml;
    exports example to javafx.graphics;
    opens example to javafx.fxml;
}
