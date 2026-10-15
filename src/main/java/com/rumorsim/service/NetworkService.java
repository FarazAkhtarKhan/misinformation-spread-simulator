package com.rumorsim.service;

import com.rumorsim.dao.FriendshipDao;
import com.rumorsim.dao.PersonDao;
import com.rumorsim.dsa.CustomHashMap;
import com.rumorsim.dsa.Graph;
import com.rumorsim.model.Friendship;
import com.rumorsim.model.Person;
import com.rumorsim.util.DBConnection;
import com.rumorsim.util.DataSeeder;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Holds the loaded social network: the people, the {@link Graph} and the
 * name-to-id {@link CustomHashMap} used by the search box.
 */
public class NetworkService {

    private final List<Person> people;
    private final Graph graph;
    private final CustomHashMap<String, Integer> idByName;
    private final int communityCount;

    /** Builds the graph and the name index from people and friendships. */
    public NetworkService(List<Person> people, List<Friendship> friendships) {
        this.people = List.copyOf(people);
        this.graph = new Graph();
        this.idByName = new CustomHashMap<>();
        int highestCommunity = -1;
        for (Person person : this.people) {
            int id = graph.addPerson();
            if (id != person.id()) {
                throw new IllegalStateException("Person ids must be 0, 1, 2, ... in order");
            }
            idByName.put(normalise(person.name()), id);
            highestCommunity = Math.max(highestCommunity, person.community());
        }
        for (Friendship friendship : friendships) {
            graph.addFriendship(friendship.personA(), friendship.personB());
        }
        this.communityCount = highestCommunity + 1;
    }

    /** Creates the tables, seeds the default network on first run, and loads it. */
    public static NetworkService loadFromDatabase() throws SQLException {
        DBConnection.initSchema();
        DataSeeder.seedIfEmpty();
        return new NetworkService(new PersonDao().findAll(), new FriendshipDao().findAll());
    }

    public Graph graph() {
        return graph;
    }

    public List<Person> people() {
        return people;
    }

    public Person person(int id) {
        return people.get(id);
    }

    public int communityCount() {
        return communityCount;
    }

    /** Exact (case-insensitive) name lookup through the hash map. Returns -1 if not found. O(1) average. */
    public int findIdByName(String name) {
        Integer id = idByName.get(normalise(name));
        return id == null ? -1 : id;
    }

    /** Up to {@code limit} people whose name starts with the typed text (for the suggestion list). */
    public List<Person> suggestions(String typed, int limit) {
        List<Person> matches = new ArrayList<>();
        String prefix = normalise(typed);
        if (prefix.isEmpty()) {
            return matches;
        }
        for (Person person : people) {
            if (normalise(person.name()).startsWith(prefix)) {
                matches.add(person);
                if (matches.size() == limit) {
                    break;
                }
            }
        }
        return matches;
    }

    private static String normalise(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}
