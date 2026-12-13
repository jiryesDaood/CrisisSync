package il.ac.braude.crisissync.server.boundary;

import javafx.application.Application;
import javafx.stage.Stage;

/** Entry point of G14_Prototype_Server.jar. */
public class CrisisSyncServerApp extends Application {

    @Override
    public void start(Stage stage) {
        new ServerMonitorScreen(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
