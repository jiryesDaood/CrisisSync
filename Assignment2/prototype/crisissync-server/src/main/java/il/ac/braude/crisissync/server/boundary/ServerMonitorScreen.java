package il.ac.braude.crisissync.server.boundary;

import il.ac.braude.crisissync.common.entity.ClientConnectionInfo;
import il.ac.braude.crisissync.common.entity.ConnectionStatus;
import il.ac.braude.crisissync.server.control.CrisisSyncServer;
import il.ac.braude.crisissync.server.control.ServerEventListener;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Server window: start form, live list of clients (CONNECTED / DISCONNECTED)
 * and the concurrency and audit log.
 */
public class ServerMonitorScreen extends ServerEventListener {

    private final TextField portField = new TextField("5555");
    private final TextField dbUrlField = new TextField("jdbc:mysql://localhost:3306/crisissync_proto?allowPublicKeyRetrieval=true");
    private final TextField dbUserField = new TextField("root");
    private final PasswordField dbPasswordField = new PasswordField();
    private final Button startButton = new Button("Start Server");
    private final Label statusLabel = new Label("Server is stopped.");

    private final ObservableList<ClientConnectionInfo> clientRows = FXCollections.observableArrayList();
    private final ObservableList<String> logLines = FXCollections.observableArrayList();
    private final ListView<String> logView = new ListView<>(logLines);

    private CrisisSyncServer server;

    public ServerMonitorScreen(Stage stage) {
        startButton.setOnAction(e -> onStartClicked());

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(6);
        form.addRow(0, new Label("Port:"), portField);
        form.addRow(1, new Label("DB URL:"), dbUrlField);
        form.addRow(2, new Label("DB user:"), dbUserField);
        form.addRow(3, new Label("DB password:"), dbPasswordField);
        form.add(startButton, 1, 4);
        dbUrlField.setPrefColumnCount(32);

        TableView<ClientConnectionInfo> clientTable = new TableView<>(clientRows);
        clientTable.getColumns().add(column("Client", ClientConnectionInfo::getClientId));
        clientTable.getColumns().add(column("IP Address", ClientConnectionInfo::getIpAddress));
        clientTable.getColumns().add(column("Host Name", ClientConnectionInfo::getHostName));
        clientTable.getColumns().add(statusColumn());
        clientTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        clientTable.setPrefHeight(160);
        clientTable.setPlaceholder(new Label("No clients yet."));

        logView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                setText(empty ? null : line);
                if (empty || line == null) {
                    setStyle("");
                } else if (line.contains("  WON ")) {
                    setStyle("-fx-text-fill: #1b7f2a; -fx-font-weight: bold;");
                } else if (line.contains("  BLOCKED ") || line.contains("  DISCONNECTED")) {
                    setStyle("-fx-text-fill: #b3261e; -fx-font-weight: bold;");
                } else if (line.contains("  REJECTED ") || line.contains(" FAILED ") || line.contains("  DB ERROR ")) {
                    setStyle("-fx-text-fill: #a15c00;");
                } else {
                    setStyle("");
                }
            }
        });
        VBox.setVgrow(logView, Priority.ALWAYS);

        VBox root = new VBox(10,
                form, statusLabel,
                new Label("Connected clients"), clientTable,
                new Label("Concurrency & audit log"), logView);
        root.setPadding(new Insets(12));

        stage.setTitle("CrisisSync Server Monitor (G14)");
        stage.setScene(new Scene(root, 820, 680));
        stage.setOnCloseRequest(e -> {
            Platform.exit();
            System.exit(0);
        });
        stage.show();
    }

    private void onStartClicked() {
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            statusLabel.setText("Port must be a number between 1 and 65535.");
            return;
        }
        onStartServerClicked(port, dbUrlField.getText().trim(), dbUserField.getText().trim(), dbPasswordField.getText());
    }

    public void onStartServerClicked(int port, String dbUrl, String dbUser, String dbPassword) {
        startButton.setDisable(true);
        statusLabel.setText("Connecting to MySQL...");
        // DB check and socket bind can take seconds: keep them off the JavaFX thread.
        Thread starter = new Thread(() -> {
            CrisisSyncServer newServer;
            try {
                newServer = new CrisisSyncServer(port, dbUrl, dbUser, dbPassword);
            } catch (IOException ex) {
                failStart(ex.getMessage());
                return;
            }
            try {
                newServer.addListener(this);
                newServer.listen();
                server = newServer;
                String ips = String.join(", ", localAddresses());
                Platform.runLater(() -> {
                    setFormDisabled(true);
                    statusLabel.setText("Listening on port " + port + ".  Clients connect to: " + ips);
                });
                server.logEvent("SERVER  started on port " + port + ", database " + dbUrl);
            } catch (IOException ex) {
                failStart("Cannot listen on port " + port + ": " + ex.getMessage());
            }
        }, "server-starter");
        starter.setDaemon(true);
        starter.start();
    }

    private void failStart(String message) {
        Platform.runLater(() -> {
            statusLabel.setText(message);
            startButton.setDisable(false);
        });
    }

    private void setFormDisabled(boolean disabled) {
        portField.setDisable(disabled);
        dbUrlField.setDisable(disabled);
        dbUserField.setDisable(disabled);
        dbPasswordField.setDisable(disabled);
        startButton.setDisable(disabled);
    }

    // ---- ServerEventListener (called on OCSF threads) ----

    @Override
    public void clientStatusChanged(ClientConnectionInfo info) {
        Platform.runLater(() -> updateClientRow(info));
    }

    @Override
    public void eventLogged(String line) {
        Platform.runLater(() -> appendLog(line));
    }

    // ---- JavaFX thread only ----

    /**
     * Updates the client's row. A client that reconnects gets a new client id
     * from OCSF; it takes over the DISCONNECTED row of the same IP address so
     * the table shows that machine as CONNECTED again.
     */
    public void updateClientRow(ClientConnectionInfo info) {
        for (int i = 0; i < clientRows.size(); i++) {
            if (clientRows.get(i).getClientId().equals(info.getClientId())) {
                clientRows.set(i, info);
                return;
            }
        }
        for (int i = 0; i < clientRows.size(); i++) {
            ClientConnectionInfo row = clientRows.get(i);
            if (row.getStatus() == ConnectionStatus.DISCONNECTED && row.getIpAddress().equals(info.getIpAddress())) {
                clientRows.set(i, info);
                return;
            }
        }
        clientRows.add(info);
    }

    public void appendLog(String line) {
        logLines.add(line);
        logView.scrollTo(logLines.size() - 1);
    }

    // ---- helpers ----

    private static TableColumn<ClientConnectionInfo, String> column(
            String title, java.util.function.Function<ClientConnectionInfo, String> getter) {
        TableColumn<ClientConnectionInfo, String> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new SimpleStringProperty(getter.apply(cell.getValue())));
        return col;
    }

    private static TableColumn<ClientConnectionInfo, String> statusColumn() {
        TableColumn<ClientConnectionInfo, String> col = column("Status", info -> info.getStatus().name());
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty ? null : status);
                if (empty || status == null) {
                    setStyle("");
                } else if (status.equals(ConnectionStatus.CONNECTED.name())) {
                    setStyle("-fx-text-fill: white; -fx-background-color: #1b7f2a; -fx-font-weight: bold;");
                } else {
                    setStyle("-fx-text-fill: white; -fx-background-color: #b3261e; -fx-font-weight: bold;");
                }
            }
        });
        return col;
    }

    /** The machine's IPv4 addresses, shown so the clients know what to type. */
    private static List<String> localAddresses() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                for (InetAddress address : Collections.list(nic.getInetAddresses())) {
                    if (address instanceof Inet4Address) {
                        result.add(address.getHostAddress());
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        if (result.isEmpty()) {
            result.add("(no network address found)");
        }
        return result;
    }
}
