package com.rumorsim.util;

import com.rumorsim.dao.FriendshipDao;
import com.rumorsim.dao.PersonDao;

import java.sql.SQLException;

/** Fills the database with the default generated network on the very first run. */
public final class DataSeeder {

    private DataSeeder() {
    }

    /**
     * Generates and saves the default network if the people table is empty.
     *
     * @return true if data was inserted, false if the database already had people
     */
    public static boolean seedIfEmpty() throws SQLException {
        PersonDao personDao = new PersonDao();
        if (personDao.count() > 0) {
            return false;
        }
        NetworkGenerator.Network network = NetworkGenerator.generateDefault();
        personDao.insertAll(network.people());
        new FriendshipDao().insertAll(network.friendships());
        return true;
    }
}
