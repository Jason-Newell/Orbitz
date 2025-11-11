module com.jasondreamsofcode {
    requires javafx.controls;
    requires javafx.fxml;
    requires org.json;
    requires javafx.graphics;

    opens com.jasondreamsofcode to javafx.fxml;
    opens com.jasondreamsofcode.viewmodel to javafx.fxml;
    exports com.jasondreamsofcode;
    exports com.jasondreamsofcode.viewmodel to javafx.fxml;

}
