/** The social network application with a JavaFX interface. */
module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;   // driverul JDBC, incarcat la rulare

    opens gui to javafx.fxml;       // FXMLLoader seteaza campurile @FXML prin reflectie
    exports gui to javafx.graphics; // JavaFX porneste StartApplication
}