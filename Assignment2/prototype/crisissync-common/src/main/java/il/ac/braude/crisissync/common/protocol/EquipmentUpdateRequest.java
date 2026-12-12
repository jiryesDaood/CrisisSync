package il.ac.braude.crisissync.common.protocol;

import il.ac.braude.crisissync.common.entity.EquipmentStatus;

import java.io.Serializable;

/** Client request to change an item; expectedVersion is the version the client saw. */
public class EquipmentUpdateRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int equipmentId;
    private final EquipmentStatus newStatus;
    private final int newStationId;
    private final int expectedVersion;

    public EquipmentUpdateRequest(int equipmentId, EquipmentStatus newStatus, int newStationId, int expectedVersion) {
        this.equipmentId = equipmentId;
        this.newStatus = newStatus;
        this.newStationId = newStationId;
        this.expectedVersion = expectedVersion;
    }

    public int getEquipmentId() {
        return equipmentId;
    }

    public EquipmentStatus getNewStatus() {
        return newStatus;
    }

    public int getNewStationId() {
        return newStationId;
    }

    public int getExpectedVersion() {
        return expectedVersion;
    }

    @Override
    public String toString() {
        return "#" + equipmentId + " -> " + newStatus + " @station " + newStationId + " (expects v" + expectedVersion + ")";
    }
}
