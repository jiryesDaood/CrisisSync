package il.ac.braude.crisissync.common.entity;

import java.io.Serializable;

/** One row of the server monitor: who is connected and from where. */
public class ClientConnectionInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String clientId;
    private final String ipAddress;
    private final String hostName;
    private final ConnectionStatus status;

    public ClientConnectionInfo(String clientId, String ipAddress, String hostName, ConnectionStatus status) {
        this.clientId = clientId;
        this.ipAddress = ipAddress;
        this.hostName = hostName;
        this.status = status;
    }

    public String getClientId() {
        return clientId;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getHostName() {
        return hostName;
    }

    public ConnectionStatus getStatus() {
        return status;
    }
}
