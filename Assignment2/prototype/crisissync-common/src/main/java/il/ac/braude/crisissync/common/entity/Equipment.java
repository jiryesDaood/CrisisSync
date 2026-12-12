package il.ac.braude.crisissync.common.entity;

import java.time.LocalDateTime;

/** One row of the Equipment table. Immutable: every change creates a new object. */
public class Equipment extends Resource {
    private static final long serialVersionUID = 1L;

    private final EquipmentType equipmentType;
    private final EquipmentStatus status;
    private final Station station;
    private final int engineHours;
    private final LocalDateTime lastStatusUpdate;

    public Equipment(int equipmentId, EquipmentType equipmentType, EquipmentStatus status,
                     Station station, int engineHours, LocalDateTime lastStatusUpdate, int version) {
        super(equipmentId, version);
        this.equipmentType = equipmentType;
        this.status = status;
        this.station = station;
        this.engineHours = engineHours;
        this.lastStatusUpdate = lastStatusUpdate;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    public EquipmentStatus getStatus() {
        return status;
    }

    public Station getStation() {
        return station;
    }

    public int getEngineHours() {
        return engineHours;
    }

    public LocalDateTime getLastStatusUpdate() {
        return lastStatusUpdate;
    }

    @Override
    public boolean isAvailable() {
        return status == EquipmentStatus.AVAILABLE;
    }

    @Override
    public String toString() {
        return "#" + getResourceId() + " " + equipmentType + " " + status
                + " @station " + station + " v" + getVersion();
    }
}
