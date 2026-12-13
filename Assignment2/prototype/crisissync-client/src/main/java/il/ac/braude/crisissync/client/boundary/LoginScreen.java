package il.ac.braude.crisissync.client.boundary;

import il.ac.braude.crisissync.client.control.ResourceClientControl;
import il.ac.braude.crisissync.client.control.SessionControl;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Connect screen: the server IP and port are typed in (never hard-coded),
 * so the client can reach the server from any machine in the lab.
 * The prototype has no user accounts, so there is no username/password step.
 */
public class LoginScreen {

    private final Stage stage;
    private final SessionControl sessionControl = new SessionControl();

    private final TextField hostField = new TextField();
    private final TextField portField = new TextField("5555");
    private final Button connectButton = new Button("Connect");
    private final Label messageLabel = new Label();

    public LoginScreen(Stage stage) {
        this.stage = stage;

        hostField.setPromptText("Server IP, e.g. 192.168.1.20");
        hostField.setPrefColumnCount(18);
        portField.setPrefColumnCount(6);
        connectButton.setDefaultButton(true);
        connectButton.setOnAction(e -> onConnectButton());
        messageLabel.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Server IP:"), hostField);
        form.addRow(1, new Label("Port:"), portField);
        form.add(connectButton, 1, 2);

        Label title = new Label("CrisisSync - Equipment Client");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        VBox root = new VBox(14, title, form, messageLabel);
        root.setPadding(new Insets(20));

        stage.setTitle("CrisisSync Client (G14)");
        stage.setScene(new Scene(root, 420, 240));
        stage.setOnCloseRequest(e -> {
            Platform.exit();
            System.exit(0);
        });
        stage.show();
        hostField.requestFocus();
    }

    private void onConnectButton() {
        String host = hostField.getText().trim();
        if (host.isEmpty()) {
            showError("Enter the server's IP address.");
            return;
        }
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            showError("Port must be a number between 1 and 65535.");
            return;
        }
        onConnectClicked(host, port);
    }

    public void onConnectClicked(String host, int port) {
        connectButton.setDisable(true);
        messageLabel.setStyle("");
        messageLabel.setText("Connecting to " + host + ":" + port + " ...");
        Thread connector = new Thread(() -> {
            try {
                sessionControl.connect(host, port);
                Platform.runLater(() -> openEquipmentScreen(host, port));
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    connectButton.setDisable(false);
                    showError("Cannot connect to " + host + ":" + port + " - " + ex.getMessage());
                });
            }
        }, "connector");
        connector.setDaemon(true);
        connector.start();
    }

    public void showError(String message) {
        messageLabel.setStyle("-fx-text-fill: #b3261e;");
        messageLabel.setText(message);
    }

    private void openEquipmentScreen(String host, int port) {
        ResourceClientControl resourceControl = new ResourceClientControl(sessionControl.getClient());
        // Server closed or network lost: go back to this screen with a message.
        sessionControl.getClient().setOnDisconnected(reason -> Platform.runLater(() ->
                new LoginScreen(stage).showError("Connection to the server was lost (" + reason + "). Reconnect.")));
        stage.setOnCloseRequest(e -> {
            sessionControl.getClient().setOnDisconnected(null);
            sessionControl.logout(); // the server marks this client DISCONNECTED
            Platform.exit();
            System.exit(0);
        });
        new EquipmentTableScreen(stage, resourceControl, host + ":" + port, this::onDisconnectClicked);
    }

    /** Disconnect button of the equipment screen: clean logout, back to the connect screen. */
    private void onDisconnectClicked() {
        sessionControl.getClient().setOnDisconnected(null); // a chosen disconnect is not "connection lost"
        sessionControl.logout(); // the server marks this client DISCONNECTED
        LoginScreen loginScreen = new LoginScreen(stage);
        loginScreen.hostField.setText(hostField.getText());
        loginScreen.portField.setText(portField.getText());
        loginScreen.messageLabel.setText("Disconnected from the server.");
    }
}
