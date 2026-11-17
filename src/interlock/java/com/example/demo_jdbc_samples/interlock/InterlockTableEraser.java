package com.example.demo_jdbc_samples.interlock;

import com.example.demo_jdbc_samples.repository.TableEraser;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Profile "interlock": empties a registered table natively. Interlock refuses a DELETE without a WHERE on its
 * transaction path (IL-CORE-2006), so this takes a connection of its own (not the caller's transaction), declares
 * passthrough on it (outside any transaction, as Interlock requires) and deletes both the table and Interlock's
 * meta table (&lt;table&gt;_tx_metadata) - rows left in the meta table would make a later INSERT of the same key abort
 * (IL-CORE-4004). Run it while nothing else uses the tables (the init of the samples and the load tests).
 */
@Component
@Profile("interlock")
public class InterlockTableEraser implements TableEraser {
    private final DataSource dataSource;

    public InterlockTableEraser(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void erase(String table) {
        // the backend = the schema qualifier (one backend per schema); passthrough goes to the catalog set before it
        String backend = table.substring(0, table.indexOf('.'));
        try (Connection c = dataSource.getConnection()) {
            c.setCatalog(backend);
            c.setClientInfo("interlock.passthrough", "true");
            c.setAutoCommit(true);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM " + table + "_tx_metadata");
                s.executeUpdate("DELETE FROM " + table);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to empty " + table + " (Interlock passthrough): " + e.getMessage(), e);
        }
    }
}
