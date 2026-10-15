package com.rumorsim.dao;

import com.rumorsim.model.Friendship;
import com.rumorsim.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the {@code friendships} table. */
public class FriendshipDao {

    /** Saves all friendships in one transaction (fast batch insert). */
    public void insertAll(List<Friendship> friendships) throws SQLException {
        String sql = "INSERT INTO friendships (person_a, person_b) VALUES (?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            connection.setAutoCommit(false);
            for (Friendship friendship : friendships) {
                statement.setInt(1, friendship.personA());
                statement.setInt(2, friendship.personB());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        }
    }

    /** Loads every friendship in the order they were saved. */
    public List<Friendship> findAll() throws SQLException {
        List<Friendship> friendships = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT person_a, person_b FROM friendships ORDER BY rowid");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                friendships.add(new Friendship(rows.getInt("person_a"), rows.getInt("person_b")));
            }
        }
        return friendships;
    }
}
