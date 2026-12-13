package il.ac.braude.crisissync.client.boundary;

import javafx.application.Application;
import javafx.stage.Stage;

/** Entry point of G14_Prototype_Client.jar. */
public class CrisisSyncClientApp extends Application {

    @Override
    public void start(Stage stage) {
        new LoginScreen(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
