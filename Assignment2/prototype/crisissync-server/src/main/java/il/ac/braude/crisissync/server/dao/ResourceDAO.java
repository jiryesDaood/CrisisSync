package il.ac.braude.crisissync.server.dao;

import il.ac.braude.crisissync.common.entity.Equipment;
import il.ac.braude.crisissync.common.entity.EquipmentStatus;
import il.ac.braude.crisissync.common.entity.EquipmentType;
import il.ac.braude.crisissync.common.entity.Station;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** All SQL on the Equipment table. */
public class ResourceDAO {

    /** MySQL error code: "Lock wait timeout exceeded". */
    private static final int ER_LOCK_WAIT_TIMEOUT = 1205;

    private static final String COLUMNS =
            "equipment_id, equipment_type, status, current_station_id, engine_hours, last_status_update, version";

    /** Plain read (no lock). statusFilter null = all rows. */
    public List<Equipment> findEquipment(TransactionContext tx, EquipmentStatus statusFilter) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Equipment"
                + (statusFilter == null ? "" : " WHERE status = ?")
                + " ORDER BY equipment_id";
        try (PreparedStatement ps = tx.getConnection().prepareStatement(sql)) {
            if (statusFilter != null) {
                ps.setString(1, toDb(statusFilter));
            }
            tx.logSql(TransactionContext.sqlOf(ps));
            List<Equipment> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
            return result;
        }
    }

    /**
     * Pessimistic lock: SELECT ... FOR UPDATE inside the caller's transaction.
     * A second client on the same row waits here until the first commits or
     * rolls back (at most innodb_lock_wait_timeout seconds).
     *
     * @return the current row, or null if the id does not exist
     * @throws IllegalStateException if the lock wait timed out
     */
    public Equipment lockEquipment(TransactionContext tx, int equipmentId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM Equipment WHERE equipment_id = ? FOR UPDATE";
        try (PreparedStatement ps = tx.getConnection().prepareStatement(sql)) {
            ps.setInt(1, equipmentId);
            tx.logSql(TransactionContext.sqlOf(ps)); // logged before it waits for the lock
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException ex) {
            if (ex.getErrorCode() == ER_LOCK_WAIT_TIMEOUT) {
                throw new IllegalStateException("Item #" + equipmentId
                        + " is locked by another client's update. Please try again.");
            }
            throw ex;
        }
    }

    /** Writes the new status and station, stamps NOW() and increments the version. */
    public void updateEquipment(TransactionContext tx, int equipmentId, EquipmentStatus status, int stationId)
            throws SQLException {
        String sql = "UPDATE Equipment SET status = ?, current_station_id = ?, "
                + "last_status_update = NOW(), version = version + 1 WHERE equipment_id = ?";
        try (PreparedStatement ps = tx.getConnection().prepareStatement(sql)) {
            ps.setString(1, toDb(status));
            ps.setInt(2, stationId);
            ps.setInt(3, equipmentId);
            tx.logSql(TransactionContext.sqlOf(ps));
            ps.executeUpdate();
        }
    }

    private static Equipment map(ResultSet rs) throws SQLException {
        return new Equipment(
                rs.getInt("equipment_id"),
                typeFromDb(rs.getString("equipment_type")),
                statusFromDb(rs.getString("status")),
                new Station(rs.getInt("current_station_id")),
                rs.getInt("engine_hours"),
                rs.getTimestamp("last_status_update").toLocalDateTime(),
                rs.getInt("version"));
    }

    // Values stored in the table (brief p.4) <-> enum constants.

    private static String toDb(EquipmentStatus status) {
        return switch (status) {
            case AVAILABLE -> "Available";
            case RESERVED -> "Reserved";
            case OUT_OF_SERVICE -> "OutOfService";
        };
    }

    private static EquipmentStatus statusFromDb(String value) throws SQLException {
        return switch (value) {
            case "Available" -> EquipmentStatus.AVAILABLE;
            case "Reserved" -> EquipmentStatus.RESERVED;
            case "OutOfService" -> EquipmentStatus.OUT_OF_SERVICE;
            default -> throw new SQLException("Unknown status in Equipment table: " + value);
        };
    }

    private static EquipmentType typeFromDb(String value) throws SQLException {
        return switch (value) {
            case "Ambulance" -> EquipmentType.AMBULANCE;
            case "FireTruck" -> EquipmentType.FIRE_TRUCK;
            case "Bulldozer" -> EquipmentType.BULLDOZER;
            case "DecontaminationTent" -> EquipmentType.DECONTAMINATION_TENT;
            case "Generator" -> EquipmentType.GENERATOR;
            default -> throw new SQLException("Unknown equipment type in Equipment table: " + value);
        };
    }
}
