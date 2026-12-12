package il.ac.braude.crisissync.server.control;

import il.ac.braude.crisissync.common.entity.Equipment;
import il.ac.braude.crisissync.common.entity.EquipmentStatus;
import il.ac.braude.crisissync.common.protocol.EquipmentUpdateRequest;
import il.ac.braude.crisissync.server.dao.DatabaseConnectionManager;
import il.ac.braude.crisissync.server.dao.ResourceDAO;
import il.ac.braude.crisissync.server.dao.TransactionContext;

import java.sql.SQLException;
import java.util.List;

/**
 * Equipment use cases. updateEquipment is the race-condition guard:
 * pessimistic row lock (SELECT ... FOR UPDATE) + version check, in one transaction.
 */
public class ResourceControl {

    private final DatabaseConnectionManager connectionManager;
    private final ResourceDAO resourceDAO;

    public ResourceControl(DatabaseConnectionManager connectionManager, ResourceDAO resourceDAO) {
        this.connectionManager = connectionManager;
        this.resourceDAO = resourceDAO;
    }

    /** @param statusFilter null = all equipment */
    public List<Equipment> getEquipment(EquipmentStatus statusFilter) throws SQLException {
        TransactionContext tx = connectionManager.openContext();
        try {
            return resourceDAO.findEquipment(tx, statusFilter);
        } finally {
            tx.close();
        }
    }

    /**
     * Changes one item if nobody changed it since the client loaded it.
     *
     * @return the row as committed (new version, new last_status_update)
     * @throws IllegalArgumentException rejected by a rule (unknown item, bad station, Reserved only from Available)
     * @throws IllegalStateException    conflict: the item changed or is locked; nothing was written
     */
    public Equipment updateEquipment(EquipmentUpdateRequest request, String clientId) throws SQLException {
        if (request.getNewStatus() == null) {
            throw new IllegalArgumentException("A new status is required.");
        }
        if (request.getNewStationId() <= 0) {
            throw new IllegalArgumentException("Station must be a positive number.");
        }
        int id = request.getEquipmentId();

        TransactionContext tx = connectionManager.openContext();
        try {
            tx.begin();
            // Blocks here while another client holds the row lock (max 5 s).
            Equipment current = resourceDAO.lockEquipment(tx, id);
            if (current == null) {
                throw new IllegalArgumentException("Item #" + id + " does not exist.");
            }
            if (current.getVersion() != request.getExpectedVersion()) {
                throw new IllegalStateException("Item #" + id + " was changed by another client a moment ago"
                        + " (now " + current.getStatus() + " at station " + current.getStation()
                        + "). Your update was not saved.");
            }
            // Business rules (checked after the version check, so a lost race is always a conflict).
            if (request.getNewStatus() == EquipmentStatus.RESERVED && current.getStatus() == EquipmentStatus.RESERVED) {
                throw new IllegalArgumentException("A reserved item cannot be transferred.");
            }
            if (request.getNewStatus() == EquipmentStatus.RESERVED && !current.isAvailable()) {
                throw new IllegalArgumentException("Item #" + id + " cannot be reserved: it is "
                        + current.getStatus() + ", not AVAILABLE.");
            }
            resourceDAO.updateEquipment(tx, id, request.getNewStatus(), request.getNewStationId());
            Equipment updated = resourceDAO.lockEquipment(tx, id);
            tx.commit();
            return updated;
        } finally {
            tx.close(); // rolls back if not committed, releasing the lock
        }
    }
}
