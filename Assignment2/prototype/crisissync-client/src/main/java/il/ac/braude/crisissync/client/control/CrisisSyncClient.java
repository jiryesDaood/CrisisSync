package il.ac.braude.crisissync.client.control;

import il.ac.braude.crisissync.common.protocol.Action;
import il.ac.braude.ocsfplus.client.EnhancedClient;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;

import java.io.IOException;
import java.io.Serializable;
import java.util.concurrent.TimeoutException;

/** The client's OCSF connection to CrisisSyncServer. */
public class CrisisSyncClient extends EnhancedClient {

    /** Longer than the server's 5 s lock wait, so a blocked update still gets its answer. */
    private static final long REPLY_TIMEOUT_SECONDS = 15;

    public CrisisSyncClient(String host, int port) {
        super(host, port);
    }

    /** Sends a request and blocks until the server answers. Never call on the JavaFX thread. */
    public MessageEnvelope sendAndWait(Action action, Serializable payload) throws IOException {
        try {
            return sendRequestSync(action, payload, REPLY_TIMEOUT_SECONDS);
        } catch (TimeoutException ex) {
            throw new IOException("The server did not answer within " + REPLY_TIMEOUT_SECONDS + " seconds.");
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            throw new IOException("Connection to the server failed: " + cause.getMessage(), cause);
        }
    }
}
