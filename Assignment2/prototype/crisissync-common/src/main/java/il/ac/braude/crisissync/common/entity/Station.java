package il.ac.braude.crisissync.common.entity;

import java.io.Serializable;

/** A station where equipment is placed. The prototype table stores only its id. */
public class Station implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int stationId;

    public Station(int stationId) {
        this.stationId = stationId;
    }

    public int getStationId() {
        return stationId;
    }

    @Override
    public String toString() {
        return String.valueOf(stationId);
    }
}
