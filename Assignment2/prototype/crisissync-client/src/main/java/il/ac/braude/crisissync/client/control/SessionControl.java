package il.ac.braude.crisissync.client.control;

import java.io.IOException;

/**
 * Opens and closes the connection to the server. The prototype has no user
 * accounts, so login(username, password) of the full design is not implemented.
 */
public class SessionControl {

    private CrisisSyncClient client;

    public void connect(String host, int port) throws IOException {
        CrisisSyncClient newClient = new CrisisSyncClient(host, port);
        newClient.connect();
        client = newClient;
    }

    public void logout() {
        if (client != null) {
            client.disconnect();
            client = null;
        }
    }

    public CrisisSyncClient getClient() {
        return client;
    }
}
