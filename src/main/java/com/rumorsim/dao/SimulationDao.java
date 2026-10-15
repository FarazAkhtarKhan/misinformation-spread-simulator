package com.rumorsim.dao;

import com.rumorsim.model.SimulationResult;
import com.rumorsim.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the {@code simulations} table (history of spread runs). */
public class SimulationDao {

    /** Saves one run. The id inside {@code result} is ignored; SQLite assigns a new one. */
    public void insert(SimulationResult result) throws SQLException {
        String sql = "INSERT INTO simulations (network, source_id, k_blocked, strategy, people_reached, hops, "
                + "largest_group, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, result.network());
            statement.setInt(2, result.sourceId());
            statement.setInt(3, result.kBlocked());
            statement.setString(4, result.strategy());
            statement.setInt(5, result.peopleReached());
            statement.setInt(6, result.hops());
            statement.setInt(7, result.largestGroup());
            statement.setString(8, result.createdAt());
            statement.executeUpdate();
        }
    }

    /** Loads every saved run, newest first. */
    public List<SimulationResult> findAll() throws SQLException {
        List<SimulationResult> results = new ArrayList<>();
        String sql = "SELECT id, network, source_id, k_blocked, strategy, people_reached, hops, largest_group, "
                + "created_at FROM simulations ORDER BY id DESC";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                results.add(new SimulationResult(
                        rows.getInt("id"),
                        rows.getString("network"),
                        rows.getInt("source_id"),
                        rows.getInt("k_blocked"),
                        rows.getString("strategy"),
                        rows.getInt("people_reached"),
                        rows.getInt("hops"),
                        rows.getInt("largest_group"),
                        rows.getString("created_at")));
            }
        }
        return results;
    }
}
