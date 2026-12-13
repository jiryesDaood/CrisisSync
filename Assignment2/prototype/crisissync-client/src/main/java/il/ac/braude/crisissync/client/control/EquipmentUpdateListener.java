package il.ac.braude.crisissync.client.control;

import il.ac.braude.crisissync.common.entity.Equipment;

/**
 * Observer: the equipment screen extends this class and registers with
 * ResourceClientControl, so client.control never depends on client.boundary.
 * Called on the OCSF thread, not on the JavaFX thread.
 */
public abstract class EquipmentUpdateListener {

    public abstract void equipmentUpdated(Equipment equipment);
}
