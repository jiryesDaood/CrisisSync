package il.ac.braude.crisissync.server.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Consumer;

/**
 * One database connection used by one request. The control layer marks the
 * transaction boundaries through this class; the DAOs run their SQL on it.
 */
public class TransactionContext {

    private final Connection connection;
    private final Consumer<String> sqlLog;
    private boolean active;

    TransactionContext(Connection connection, Consumer<String> sqlLog) {
        this.connection = connection;
        this.sqlLog = sqlLog;
    }

    Connection getConnection() {
        return connection;
    }

    /** Reports an SQL statement (with its values) to the server log. */
    void logSql(String sql) {
        sqlLog.accept(sql);
    }

    /** The SQL text with the bound values (MySQL Connector/J prints it as "ClassName: SQL"). */
    static String sqlOf(Statement statement) {
        String text = statement.toString();
        int colon = text.indexOf(": ");
        return colon >= 0 ? text.substring(colon + 2) : text;
    }

    /** Starts an explicit transaction (autocommit off). */
    public void begin() throws SQLException {
        logSql("START TRANSACTION");
        connection.setAutoCommit(false);
        active = true;
    }

    public void commit() throws SQLException {
        logSql("COMMIT");
        connection.commit();
        connection.setAutoCommit(true);
        active = false;
    }

    public void rollback() throws SQLException {
        logSql("ROLLBACK");
        connection.rollback();
        connection.setAutoCommit(true);
        active = false;
    }

    /** Closes the connection; an unfinished transaction is rolled back first (row locks released). */
    public void close() {
        try {
            if (active) {
                rollback();
            }
        } catch (SQLException ignored) {
            // the connection is closed below anyway
        } finally {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
    }
}
