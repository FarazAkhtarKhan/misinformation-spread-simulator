package com.rumorsim.dao;

import com.rumorsim.model.SimulationResult;
import com.rumorsim.util.DBConnection;
import com.rumorsim.util.DataSeeder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Uses a throw-away database file so the real rumorsim.db is never touched. */
class DaoTest {

    @TempDir
    Path tempDir;

    private Path previousDatabase;

    @BeforeEach
    void useTemporaryDatabase() throws Exception {
        previousDatabase = DBConnection.databasePath();
        DBConnection.useDatabase(tempDir.resolve("test.db"));
        DBConnection.initSchema();
    }

    @AfterEach
    void restoreDatabase() {
        DBConnection.useDatabase(previousDatabase);
    }

    @Test
    void seederFillsEmptyDatabaseOnlyOnce() throws Exception {
        assertTrue(DataSeeder.seedIfEmpty());
        assertFalse(DataSeeder.seedIfEmpty());
        assertEquals(300, new PersonDao().count());
        assertEquals(300, new PersonDao().findAll().size());
        assertTrue(new FriendshipDao().findAll().size() > 300);
    }

    @Test
    void simulationsAreSavedAndReadBackNewestFirst() throws Exception {
        SimulationDao dao = new SimulationDao();
        dao.insert(new SimulationResult(0, "full", 5, 0, "none", 300, 7, 300, "2026-10-15 10:00:00"));
        dao.insert(new SimulationResult(0, "demo", 0, 3, "top-k", 6, 5, 6, "2026-10-15 10:01:00"));
        List<SimulationResult> rows = dao.findAll();
        assertEquals(2, rows.size());
        assertEquals("top-k", rows.get(0).strategy());
        assertEquals("demo", rows.get(0).network());
        assertEquals(6, rows.get(0).peopleReached());
        assertEquals(6, rows.get(0).largestGroup());
        assertEquals("full", rows.get(1).network());
        assertEquals("none", rows.get(1).strategy());
    }

    @Test
    void oldDatabaseWithoutNetworkColumnIsUpgraded() throws Exception {
        DBConnection.useDatabase(tempDir.resolve("old.db"));
        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE simulations (id INTEGER PRIMARY KEY, source_id INTEGER NOT NULL, "
                    + "k_blocked INTEGER NOT NULL, strategy TEXT NOT NULL, people_reached INTEGER NOT NULL, "
                    + "hops INTEGER NOT NULL, largest_group INTEGER NOT NULL, created_at TEXT NOT NULL)");
            statement.execute("INSERT INTO simulations (source_id, k_blocked, strategy, people_reached, hops, "
                    + "largest_group, created_at) VALUES (0, 0, 'none', 300, 7, 300, '2026-10-15 09:00:00')");
        }
        DBConnection.initSchema();   // adds the missing column
        List<SimulationResult> rows = new SimulationDao().findAll();
        assertEquals(1, rows.size());
        assertEquals("full", rows.get(0).network());
    }
}
