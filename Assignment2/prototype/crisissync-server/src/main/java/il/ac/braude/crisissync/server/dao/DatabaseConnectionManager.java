package il.ac.braude.crisissync.server.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Consumer;

/**
 * Opens one new MySQL connection per request. OCSF runs every client on its own
 * thread, so each client gets its own connection and its own transaction;
 * a shared connection would serialize the clients and hide the race.
 */
public class DatabaseConnectionManager {

    /** Seconds a transaction waits for a row lock held by another client (A1 D-03). */
    private static final int LOCK_WAIT_SECONDS = 5;

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final Consumer<String> sqlLog;

    /** @param sqlLog receives every executed SQL statement (for the server log); null = no logging */
    public DatabaseConnectionManager(String dbUrl, String dbUser, String dbPassword, Consumer<String> sqlLog) {
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.sqlLog = sqlLog != null ? sqlLog : sql -> { };
        DriverManager.setLoginTimeout(5);
    }

    public TransactionContext openContext() throws SQLException {
        Connection connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET SESSION innodb_lock_wait_timeout = " + LOCK_WAIT_SECONDS);
        } catch (SQLException ex) {
            connection.close();
            throw ex;
        }
        return new TransactionContext(connection, sqlLog);
    }
}
