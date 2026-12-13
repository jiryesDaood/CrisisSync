package il.ac.braude.crisissync.server.control;

import il.ac.braude.crisissync.common.entity.ClientConnectionInfo;
import il.ac.braude.crisissync.common.entity.ConnectionStatus;
import il.ac.braude.crisissync.common.entity.Equipment;
import il.ac.braude.crisissync.common.entity.EquipmentStatus;
import il.ac.braude.crisissync.common.protocol.Action;
import il.ac.braude.crisissync.common.protocol.EquipmentUpdateRequest;
import il.ac.braude.crisissync.server.dao.DatabaseConnectionManager;
import il.ac.braude.crisissync.server.dao.ResourceDAO;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.server.EnhancedServer;
import ocsf.server.ConnectionToClient;

import java.io.IOException;
import java.io.Serializable;
import java.net.InetAddress;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OCSF server. Every client runs on its own OCSF thread, so requests from
 * different clients are handled in parallel; ResourceControl serializes
 * writes on the same row through the database lock.
 */
public class CrisisSyncServer extends EnhancedServer {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final Map<String, ClientConnectionInfo> connectedClients = new ConcurrentHashMap<>();
    private final List<ServerEventListener> listeners = new CopyOnWriteArrayList<>();
    private final ResourceControl resourceControl;
    /** Client whose request the current OCSF thread is handling; tags the SQL lines in the log. */
    private final ThreadLocal<String> currentClientId = new ThreadLocal<>();

    /**
     * @throws IOException if the database cannot be reached with these details
     *                     (wraps the SQLException, so server.boundary never sees java.sql)
     */
    public CrisisSyncServer(int port, String dbUrl, String dbUser, String dbPassword) throws IOException {
        super(port);
        DatabaseConnectionManager connectionManager = new DatabaseConnectionManager(dbUrl, dbUser, dbPassword,
                sql -> logEvent(currentClientId.get() + "  SQL    " + sql));
        try {
            connectionManager.openContext().close(); // fail fast on wrong DB URL / user / password
        } catch (SQLException ex) {
            throw new IOException("Cannot connect to MySQL: " + ex.getMessage(), ex);
        }
        this.resourceControl = new ResourceControl(connectionManager, new ResourceDAO());

        registerHandler(Action.GET_EQUIPMENT, this::handleGetEquipment);
        registerHandler(Action.UPDATE_EQUIPMENT, this::handleUpdateEquipment);
    }

    public void addListener(ServerEventListener listener) {
        listeners.add(listener);
    }

    /** Sends a push message to every connected client (OCSF sendToAllClients). */
    public void broadcastUpdate(Action action, Serializable payload) {
        sendToAllClients(MessageEnvelope.push(action, payload));
    }

    public void logEvent(String line) {
        String stamped = LocalTime.now().format(TIME) + "  " + line;
        System.out.println(stamped);
        for (ServerEventListener listener : listeners) {
            listener.eventLogged(stamped);
        }
    }

    @Override
    protected void onClientConnected(String clientId, ConnectionToClient client) {
        InetAddress address = client.getInetAddress();
        String ip = address == null ? "?" : address.getHostAddress();
        String host = address == null ? "?" : address.getHostName();
        ClientConnectionInfo info = new ClientConnectionInfo(clientId, ip, host, ConnectionStatus.CONNECTED);
        connectedClients.put(clientId, info);
        logEvent(clientId + "  CONNECTED from " + host + " (" + ip + ")");
        notifyStatusChanged(info);
    }

    /** Called by EnhancedServer for a clean close and for a lost connection alike. */
    @Override
    protected void onClientDisconnected(String clientId, ConnectionToClient client, String reason) {
        ClientConnectionInfo old = connectedClients.get(clientId);
        if (old == null) {
            return;
        }
        ClientConnectionInfo info = new ClientConnectionInfo(
                clientId, old.getIpAddress(), old.getHostName(), ConnectionStatus.DISCONNECTED);
        connectedClients.put(clientId, info);
        logEvent(clientId + "  DISCONNECTED (" + reason + ")");
        notifyStatusChanged(info);
    }

    private void notifyStatusChanged(ClientConnectionInfo info) {
        for (ServerEventListener listener : listeners) {
            listener.clientStatusChanged(info);
        }
    }

    // ---- request handlers (run on the requesting client's OCSF thread) ----

    private MessageEnvelope handleGetEquipment(MessageEnvelope request, ConnectionToClient client) {
        String clientId = getSessionManager().getClientId(client);
        EquipmentStatus filter = request.payloadAs(EquipmentStatus.class);
        logEvent(clientId + "  READ   request (filter: " + (filter == null ? "all" : filter) + ")");
        currentClientId.set(clientId);
        try {
            List<Equipment> rows = resourceControl.getEquipment(filter);
            logEvent(clientId + "  READ   -> " + rows.size() + " rows sent");
            return MessageEnvelope.ok(request, new ArrayList<>(rows));
        } catch (SQLException ex) {
            logEvent(clientId + "  READ FAILED  " + ex.getMessage());
            return MessageEnvelope.error(request, "Database error: " + ex.getMessage());
        } finally {
            currentClientId.remove();
        }
    }

    private MessageEnvelope handleUpdateEquipment(MessageEnvelope request, ConnectionToClient client) {
        String clientId = getSessionManager().getClientId(client);
        EquipmentUpdateRequest update = request.payloadAs(EquipmentUpdateRequest.class);
        logEvent(clientId + "  WRITE  request " + update);
        currentClientId.set(clientId);
        try {
            Equipment saved = resourceControl.updateEquipment(update, clientId);
            logEvent(clientId + "  WON    lock on #" + saved.getResourceId() + ", UPDATE committed -> "
                    + saved.getStatus() + " at station " + saved.getStation() + ", v" + saved.getVersion()
                    + "; broadcast to " + getNumberOfClients() + " clients");
            broadcastUpdate(Action.EQUIPMENT_UPDATED, saved);
            return MessageEnvelope.ok(request, saved);
        } catch (IllegalStateException conflict) {
            logEvent(clientId + "  BLOCKED  " + conflict.getMessage());
            return MessageEnvelope.conflict(request, conflict.getMessage());
        } catch (IllegalArgumentException invalid) {
            logEvent(clientId + "  REJECTED (rule)  " + invalid.getMessage());
            return MessageEnvelope.badRequest(request, invalid.getMessage());
        } catch (SQLException ex) {
            logEvent(clientId + "  DB ERROR  " + ex.getMessage());
            return MessageEnvelope.error(request, "Database error: " + ex.getMessage());
        } finally {
            currentClientId.remove();
        }
    }
}
