package com.rumorsim.dao;

import com.rumorsim.model.Person;
import com.rumorsim.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Reads and writes the {@code people} table. */
public class PersonDao {

    /** Number of people stored. */
    public int count() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM people");
             ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getInt(1) : 0;
        }
    }

    /** Saves all people in one transaction (fast batch insert). */
    public void insertAll(List<Person> people) throws SQLException {
        String sql = "INSERT INTO people (id, name, community) VALUES (?, ?, ?)";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            connection.setAutoCommit(false);
            for (Person person : people) {
                statement.setInt(1, person.id());
                statement.setString(2, person.name());
                statement.setInt(3, person.community());
                statement.addBatch();
            }
            statement.executeBatch();
            connection.commit();
        }
    }

    /** Loads every person, ordered by id. */
    public List<Person> findAll() throws SQLException {
        List<Person> people = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id, name, community FROM people ORDER BY id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                people.add(new Person(rows.getInt("id"), rows.getString("name"), rows.getInt("community")));
            }
        }
        return people;
    }
}
