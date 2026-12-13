package il.ac.braude.crisissync.client.boundary;

import il.ac.braude.crisissync.client.control.EquipmentUpdateListener;
import il.ac.braude.crisissync.client.control.ResourceClientControl;
import il.ac.braude.crisissync.common.entity.Equipment;
import il.ac.braude.crisissync.common.entity.EquipmentStatus;
import il.ac.braude.crisissync.common.entity.EquipmentType;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Equipment table with filter, edit form and live updates.
 * The form keeps the row (and version) the user selected. A live update of that
 * item changes only the table row, never the user's edits or the form's version,
 * so the next Update is checked by the server against what the user saw and is
 * rejected with a CONFLICT if another client changed the item in between.
 */
public class EquipmentTableScreen extends EquipmentUpdateListener {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String ALL = "All";

    private final ResourceClientControl resourceControl;

    private final ObservableList<Equipment> rows = FXCollections.observableArrayList();
    private final TableView<Equipment> table = new TableView<>(rows);
    private final ComboBox<String> filterBox = new ComboBox<>();
    private final Button reloadButton = new Button("Reload");
    private final Button disconnectButton = new Button("Disconnect");

    private final Label selectedLabel = new Label("Select an item in the table.");
    private final ComboBox<EquipmentStatus> statusBox = new ComboBox<>();
    private final TextField stationField = new TextField();
    private final Button updateButton = new Button("Update");
    private final Label messageLabel = new Label();

    private EquipmentStatus currentFilter;
    /** The row the edit form is based on; its version is sent as expectedVersion. */
    private Equipment formEquipment;
    private boolean updateInFlight;
    /** Set while the code (not the user) changes the table, so the selection listener ignores it. */
    private boolean changingRows;
    /** After a conflict that arrived before the winner's push: id whose form follows that push. */
    private Integer formFollowsPushId;

    /** @param onDisconnect runs SessionControl.logout() and shows the connect screen (owned by LoginScreen) */
    public EquipmentTableScreen(Stage stage, ResourceClientControl resourceControl, String serverAddress,
                                Runnable onDisconnect) {
        this.resourceControl = resourceControl;
        disconnectButton.setOnAction(e -> onDisconnect.run());

        buildTable();

        filterBox.getItems().add(ALL);
        for (EquipmentStatus status : EquipmentStatus.values()) {
            filterBox.getItems().add(label(status));
        }
        filterBox.setValue(ALL);
        filterBox.setOnAction(e -> onFilterChanged(filterFromBox()));
        reloadButton.setOnAction(e -> onFilterChanged(filterFromBox()));

        statusBox.getItems().setAll(EquipmentStatus.values());
        statusBox.setCellFactory(list -> statusCell());
        statusBox.setButtonCell(statusCell());
        stationField.setPromptText("Station id");
        stationField.setPrefColumnCount(6);
        updateButton.setDefaultButton(true);
        updateButton.setOnAction(e -> onUpdateButton());
        setFormEnabled(false);
        messageLabel.setWrapText(true);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox filterBar = new HBox(8, new Label("Status filter:"), filterBox, reloadButton, spacer, disconnectButton);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        HBox editBar = new HBox(8, new Label("New status:"), statusBox,
                new Label("New station:"), stationField, updateButton);
        editBar.setAlignment(Pos.CENTER_LEFT);
        selectedLabel.setStyle("-fx-font-weight: bold;");
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox root = new VBox(10, filterBar, table, selectedLabel, editBar, messageLabel);
        root.setPadding(new Insets(12));

        stage.setTitle("CrisisSync Client (G14) - connected to " + serverAddress);
        stage.setScene(new Scene(root, 860, 560));
        stage.show();

        resourceControl.addListener(this);
        onFilterChanged(null);
    }

    // ---- user actions ----

    /** READ: loads the rows matching the filter from the server (null = all). */
    public void onFilterChanged(EquipmentStatus statusFilter) {
        currentFilter = statusFilter;
        setLoading(true);
        runInBackground(() -> resourceControl.loadEquipment(statusFilter), loaded -> {
            setLoading(false);
            changingRows = true;
            List<Equipment> merged = new ArrayList<>();
            for (Equipment row : loaded) {
                Equipment known = findRow(row.getResourceId());
                // A push may have arrived while the READ was on its way: keep the newer copy.
                merged.add(known != null && known.getVersion() > row.getVersion() ? known : row);
            }
            merged.sort(Comparator.comparingInt(Equipment::getResourceId));
            rows.setAll(merged);
            changingRows = false;
            Equipment stillShown = formEquipment == null ? null : findRow(formEquipment.getResourceId());
            if (stillShown != null) {
                fillForm(stillShown);
                selectQuietly(stillShown);
            } else {
                clearForm();
            }
            showInfo("Loaded " + loaded.size() + " item(s)"
                    + (statusFilter == null ? "." : " with status " + label(statusFilter) + "."));
        }, error -> {
            setLoading(false);
            showError("Could not load equipment: " + error.getMessage());
        });
    }

    private void onUpdateButton() {
        if (formEquipment == null) {
            showError("Select an item in the table first.");
            return;
        }
        EquipmentStatus newStatus = statusBox.getValue();
        if (newStatus == null) {
            showError("Choose a new status.");
            return;
        }
        int newStationId;
        try {
            newStationId = Integer.parseInt(stationField.getText().trim());
        } catch (NumberFormatException ex) {
            showError("Station must be a whole number.");
            return;
        }
        if (newStationId <= 0) {
            showError("Station must be a positive number.");
            return;
        }
        if (newStatus == formEquipment.getStatus() && newStationId == formEquipment.getStation().getStationId()) {
            showError("Nothing changed: choose a different status or station.");
            return;
        }
        onUpdateClicked(formEquipment.getResourceId(), newStatus, newStationId);
    }

    /** WRITE: sends the change with the version the user saw. */
    public void onUpdateClicked(int equipmentId, EquipmentStatus newStatus, int newStationId) {
        int expectedVersion = formEquipment.getVersion();
        updateInFlight = true;
        updateButton.setDisable(true);
        showInfo("Saving item #" + equipmentId + " ...");
        runInBackground(() -> {
            resourceControl.updateEquipment(equipmentId, newStatus, newStationId, expectedVersion);
            return null;
        }, ignored -> {
            updateInFlight = false;
            // Our own broadcast arrives before this reply, so the table row is already current.
            reloadFormFromTable(equipmentId);
            showSuccess("Item #" + equipmentId + " saved: " + label(newStatus) + " at station " + newStationId + ".");
        }, error -> {
            updateInFlight = false;
            updateButton.setDisable(formEquipment == null);
            if (error instanceof IllegalStateException) {
                // Show the current row; if the winner's broadcast is still on its way, follow it.
                Equipment before = findRow(equipmentId);
                reloadFormFromTable(equipmentId);
                if (before == null || before.getVersion() <= expectedVersion) {
                    formFollowsPushId = equipmentId;
                }
                showConflictAlert(error.getMessage());
            } else if (error instanceof IllegalArgumentException) {
                showError("Rejected: " + error.getMessage());
            } else {
                showError("Update failed: " + error.getMessage());
            }
        });
    }

    // ---- live updates (EquipmentUpdateListener, called on the OCSF thread) ----

    @Override
    public void equipmentUpdated(Equipment equipment) {
        Platform.runLater(() -> refreshRow(equipment));
    }

    /**
     * Applies one pushed row to the table: replace, add, or drop it if it no longer
     * matches the filter. The edit form is not touched (the user's edits and the
     * version they saw stay), only a note is shown.
     */
    public void refreshRow(Equipment equipment) {
        int id = equipment.getResourceId();
        int index = indexOf(id);
        if (index >= 0 && rows.get(index).getVersion() >= equipment.getVersion()) {
            return; // we already have this or a newer copy
        }
        boolean matchesFilter = currentFilter == null || equipment.getStatus() == currentFilter;
        changingRows = true;
        if (matchesFilter) {
            if (index >= 0) {
                rows.set(index, equipment);
            } else {
                rows.add(equipment);
                rows.sort(Comparator.comparingInt(Equipment::getResourceId));
            }
        } else if (index >= 0) {
            rows.remove(index);
        }
        changingRows = false;

        if (formEquipment == null || formEquipment.getResourceId() != id) {
            restoreSelection();
            return;
        }
        if (formFollowsPushId != null && formFollowsPushId == id) {
            // The conflict reply came before the winner's broadcast: now show the current row.
            formFollowsPushId = null;
            reloadFormFromTable(id);
            return;
        }
        restoreSelection();
        if (!updateInFlight && equipment.getVersion() != formEquipment.getVersion()
                && !messageLabel.getText().startsWith("Conflict:")) {
            showInfo("Item #" + id + " was changed by another client (now " + label(equipment.getStatus())
                    + " at station " + equipment.getStation() + "). Your form still has version "
                    + formEquipment.getVersion() + "; select the item again to work on the current data.");
        }
    }

    public void showSuccess(String message) {
        messageLabel.setStyle("-fx-text-fill: #1b7f2a; -fx-font-weight: bold;");
        messageLabel.setText(message);
    }

    public void showConflictAlert(String message) {
        messageLabel.setStyle("-fx-text-fill: #b3261e; -fx-font-weight: bold;");
        messageLabel.setText("Conflict: " + message);
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Conflict");
        alert.setHeaderText("Update not saved");
        alert.setContentText(message);
        alert.show();
    }

    // ---- form helpers ----

    private void fillForm(Equipment equipment) {
        formEquipment = equipment;
        selectedLabel.setText("Selected: #" + equipment.getResourceId() + " " + label(equipment.getEquipmentType())
                + " - " + label(equipment.getStatus()) + " at station " + equipment.getStation()
                + " (version " + equipment.getVersion() + ")");
        statusBox.setValue(equipment.getStatus());
        stationField.setText(String.valueOf(equipment.getStation().getStationId()));
        setFormEnabled(true);
    }

    /** Form takes the current table row of this item (or is cleared if the filter hides it). */
    private void reloadFormFromTable(int equipmentId) {
        Equipment current = findRow(equipmentId);
        if (current == null) {
            clearForm();
        } else {
            fillForm(current);
            selectQuietly(current);
        }
    }

    private void selectQuietly(Equipment row) {
        changingRows = true;
        table.getSelectionModel().select(row);
        changingRows = false;
    }

    /** Keeps the table selection on the form's item after the rows changed. */
    private void restoreSelection() {
        Equipment row = formEquipment == null ? null : findRow(formEquipment.getResourceId());
        changingRows = true;
        if (row == null) {
            table.getSelectionModel().clearSelection();
        } else {
            table.getSelectionModel().select(row);
        }
        changingRows = false;
    }

    private void clearForm() {
        formEquipment = null;
        formFollowsPushId = null;
        changingRows = true;
        table.getSelectionModel().clearSelection();
        changingRows = false;
        selectedLabel.setText("Select an item in the table.");
        statusBox.setValue(null);
        stationField.clear();
        setFormEnabled(false);
    }

    /** While a READ runs, the filter and Reload are disabled so loads cannot overlap. */
    private void setLoading(boolean loading) {
        filterBox.setDisable(loading);
        reloadButton.setDisable(loading);
    }

    private void setFormEnabled(boolean enabled) {
        statusBox.setDisable(!enabled);
        stationField.setDisable(!enabled);
        updateButton.setDisable(!enabled || updateInFlight);
    }

    private void showInfo(String message) {
        messageLabel.setStyle("");
        messageLabel.setText(message);
    }

    private void showError(String message) {
        messageLabel.setStyle("-fx-text-fill: #b3261e;");
        messageLabel.setText(message);
    }

    private EquipmentStatus filterFromBox() {
        String value = filterBox.getValue();
        for (EquipmentStatus status : EquipmentStatus.values()) {
            if (label(status).equals(value)) {
                return status;
            }
        }
        return null;
    }

    private int indexOf(int equipmentId) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getResourceId() == equipmentId) {
                return i;
            }
        }
        return -1;
    }

    private Equipment findRow(int equipmentId) {
        int index = indexOf(equipmentId);
        return index < 0 ? null : rows.get(index);
    }

    // ---- table ----

    private void buildTable() {
        table.getColumns().add(column("ID", e -> e.getResourceId()));
        table.getColumns().add(column("Type", e -> label(e.getEquipmentType())));
        TableColumn<Equipment, String> statusColumn = column("Status", e -> label(e.getStatus()));
        statusColumn.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty ? null : status);
                if (empty || status == null) {
                    setStyle("");
                } else if (status.equals(label(EquipmentStatus.AVAILABLE))) {
                    setStyle("-fx-text-fill: #1b7f2a; -fx-font-weight: bold;");
                } else if (status.equals(label(EquipmentStatus.RESERVED))) {
                    setStyle("-fx-text-fill: #0b57d0; -fx-font-weight: bold;");
                } else {
                    setStyle("-fx-text-fill: #b3261e; -fx-font-weight: bold;");
                }
            }
        });
        table.getColumns().add(statusColumn);
        table.getColumns().add(column("Station", e -> e.getStation().getStationId()));
        table.getColumns().add(column("Engine Hours", Equipment::getEngineHours));
        table.getColumns().add(column("Last Status Update", e -> format(e.getLastStatusUpdate())));
        table.getColumns().add(column("Version", Equipment::getVersion));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No equipment to show."));

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
            // The user picked an item (also the same one again): the form takes its current values and version.
            if (!changingRows && newRow != null) {
                formFollowsPushId = null;
                fillForm(newRow);
                showInfo("");
            }
        });
        // Clicking the row that is already selected does not change the selection: refresh the form here.
        table.setOnMouseClicked(e -> {
            Equipment row = table.getSelectionModel().getSelectedItem();
            if (row != null && formEquipment != null && row.getResourceId() == formEquipment.getResourceId()
                    && row.getVersion() != formEquipment.getVersion()) {
                formFollowsPushId = null;
                fillForm(row);
                showInfo("");
            }
        });
    }

    private static <T> TableColumn<Equipment, T> column(String title, Function<Equipment, T> getter) {
        TableColumn<Equipment, T> col = new TableColumn<>(title);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(getter.apply(cell.getValue())));
        return col;
    }

    private static ListCell<EquipmentStatus> statusCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(EquipmentStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty || status == null ? null : label(status));
            }
        };
    }

    // ---- display names (same words as the Equipment table in MySQL) ----

    private static String label(EquipmentStatus status) {
        return switch (status) {
            case AVAILABLE -> "Available";
            case RESERVED -> "Reserved";
            case OUT_OF_SERVICE -> "OutOfService";
        };
    }

    private static String label(EquipmentType type) {
        return switch (type) {
            case AMBULANCE -> "Ambulance";
            case FIRE_TRUCK -> "FireTruck";
            case BULLDOZER -> "Bulldozer";
            case DECONTAMINATION_TENT -> "DecontaminationTent";
            case GENERATOR -> "Generator";
        };
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : time.format(TIME);
    }

    // ---- threading ----

    /** Runs server calls off the JavaFX thread and hands the result back on it. */
    private static <T> void runInBackground(Callable<T> work, Consumer<T> onSuccess, Consumer<Exception> onFailure) {
        Thread worker = new Thread(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> onSuccess.accept(result));
            } catch (Exception ex) {
                Platform.runLater(() -> onFailure.accept(ex));
            }
        }, "server-call");
        worker.setDaemon(true);
        worker.start();
    }
}
