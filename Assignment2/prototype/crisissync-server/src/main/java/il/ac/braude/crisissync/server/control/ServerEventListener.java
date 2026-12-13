package il.ac.braude.crisissync.server.control;

import il.ac.braude.crisissync.common.entity.ClientConnectionInfo;

/**
 * Observer: the server monitor screen extends this class and registers with
 * CrisisSyncServer, so server.control never depends on server.boundary.
 * Methods are called from OCSF threads, not from the JavaFX thread.
 */
public abstract class ServerEventListener {

    public abstract void clientStatusChanged(ClientConnectionInfo info);

    public abstract void eventLogged(String line);
}
