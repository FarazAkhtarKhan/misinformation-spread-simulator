package com.rumorsim.service;

import com.rumorsim.dao.SimulationDao;
import com.rumorsim.dsa.BfsSpread;
import com.rumorsim.dsa.Graph;
import com.rumorsim.dsa.SpreadResult;
import com.rumorsim.model.SimulationResult;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Runs the rumour spread (BFS) and saves each run to the history table. */
public class SpreadService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Graph graph;
    private final SimulationDao simulationDao;
    private final String networkName;

    /**
     * @param networkName "demo" or "full", saved with every run so History can show the right names
     */
    public SpreadService(Graph graph, SimulationDao simulationDao, String networkName) {
        this.graph = graph;
        this.simulationDao = simulationDao;
        this.networkName = networkName;
    }

    /** Spreads the rumour from the source, skipping blocked people. O(V + E). */
    public SpreadResult spread(int source, boolean[] blocked) {
        return BfsSpread.spread(graph, source, blocked);
    }

    /** Saves one finished run to SQLite. */
    public void saveRun(SpreadResult result, int kBlocked, String strategy, int largestGroup) throws SQLException {
        String now = LocalDateTime.now().format(TIME_FORMAT);
        simulationDao.insert(new SimulationResult(0, networkName, result.source(), kBlocked, strategy,
                result.totalReached(), result.hops(), largestGroup, now));
    }

    /** All saved runs (of both networks), newest first. */
    public List<SimulationResult> history() throws SQLException {
        return simulationDao.findAll();
    }
}
