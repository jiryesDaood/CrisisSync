package il.ac.braude.crisissync.common.protocol;

/**
 * OCSF message actions. The prototype uses the equipment slice of the full
 * Action enumeration in the class diagram.
 */
public enum Action {
    /** Request: load equipment rows, payload = EquipmentStatus filter (null = all). */
    GET_EQUIPMENT,
    /** Request: change one item, payload = EquipmentUpdateRequest. */
    UPDATE_EQUIPMENT,
    /** Push: one item changed, payload = Equipment (current row in the DB). */
    EQUIPMENT_UPDATED
}
