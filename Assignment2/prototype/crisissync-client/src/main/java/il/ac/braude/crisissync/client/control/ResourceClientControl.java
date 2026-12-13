package il.ac.braude.crisissync.client.control;

import il.ac.braude.crisissync.common.entity.Equipment;
import il.ac.braude.crisissync.common.entity.EquipmentStatus;
import il.ac.braude.crisissync.common.protocol.Action;
import il.ac.braude.crisissync.common.protocol.EquipmentUpdateRequest;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Client side of the equipment use cases. Methods that talk to the server block. */
public class ResourceClientControl {

    private final CrisisSyncClient client;
    private final List<EquipmentUpdateListener> listeners = new CopyOnWriteArrayList<>();

    public ResourceClientControl(CrisisSyncClient client) {
        this.client = client;
        // Live sync: every successful update on the server is pushed to all clients.
        client.onPush(Action.EQUIPMENT_UPDATED, push -> onEquipmentUpdated(push.payloadAs(Equipment.class)));
    }

    /** READ: asks the server for the rows; statusFilter null = all. */
    @SuppressWarnings("unchecked")
    public List<Equipment> loadEquipment(EquipmentStatus statusFilter) throws IOException {
        MessageEnvelope reply = client.sendAndWait(Action.GET_EQUIPMENT, statusFilter);
        if (!reply.isOk()) {
            throw new IOException(reply.getErrorMessage());
        }
        return new ArrayList<>((List<Equipment>) reply.getPayload());
    }

    /**
     * WRITE: returns normally when the server saved the change.
     *
     * @throws IllegalStateException    conflict: another client changed or locked the item first
     * @throws IllegalArgumentException rejected by a server rule
     * @throws IOException              connection or database error
     */
    public void updateEquipment(int equipmentId, EquipmentStatus newStatus, int newStationId, int expectedVersion)
            throws IOException {
        EquipmentUpdateRequest request = new EquipmentUpdateRequest(equipmentId, newStatus, newStationId, expectedVersion);
        MessageEnvelope reply = client.sendAndWait(Action.UPDATE_EQUIPMENT, request);
        switch (reply.getStatus()) {
            case OK -> { }
            case CONFLICT -> throw new IllegalStateException(reply.getErrorMessage());
            case BAD_REQUEST, NOT_FOUND -> throw new IllegalArgumentException(reply.getErrorMessage());
            default -> throw new IOException(reply.getErrorMessage());
        }
    }

    public void addListener(EquipmentUpdateListener listener) {
        listeners.add(listener);
    }

    public void onEquipmentUpdated(Equipment equipment) {
        for (EquipmentUpdateListener listener : listeners) {
            listener.equipmentUpdated(equipment);
        }
    }
}
