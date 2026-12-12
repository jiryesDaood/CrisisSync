package il.ac.braude.crisissync.common.entity;

import java.io.Serializable;

/** Base class of every reservable resource. version is used for concurrency control. */
public abstract class Resource implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int resourceId;
    private final int version;

    protected Resource(int resourceId, int version) {
        this.resourceId = resourceId;
        this.version = version;
    }

    public int getResourceId() {
        return resourceId;
    }

    public int getVersion() {
        return version;
    }

    public abstract boolean isAvailable();
}
