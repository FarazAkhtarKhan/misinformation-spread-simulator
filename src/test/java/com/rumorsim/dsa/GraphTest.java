package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphTest {

    @Test
    void addPersonReturnsIdsInOrder() {
        Graph graph = new Graph();
        assertEquals(0, graph.addPerson());
        assertEquals(1, graph.addPerson());
        assertEquals(2, graph.personCount());
    }

    @Test
    void friendshipIsStoredInBothDirections() {
        Graph graph = graphWith(3);
        assertTrue(graph.addFriendship(0, 1));
        assertTrue(graph.areFriends(0, 1));
        assertTrue(graph.areFriends(1, 0));
        assertFalse(graph.areFriends(0, 2));
        assertEquals(1, graph.friendshipCount());
    }

    @Test
    void duplicatesAndSelfFriendshipsAreIgnored() {
        Graph graph = graphWith(2);
        assertTrue(graph.addFriendship(0, 1));
        assertFalse(graph.addFriendship(1, 0));
        assertFalse(graph.addFriendship(0, 0));
        assertEquals(1, graph.degree(0));
        assertEquals(1, graph.friendshipCount());
    }

    @Test
    void getFriendsAndDegree() {
        Graph graph = graphWith(4);
        graph.addFriendship(0, 1);
        graph.addFriendship(0, 2);
        graph.addFriendship(2, 3);
        assertArrayEquals(new int[]{1, 2}, graph.getFriends(0));
        assertArrayEquals(new int[]{0, 3}, graph.getFriends(2));
        assertEquals(2, graph.degree(0));
        assertEquals(1, graph.degree(3));
        assertEquals(3, graph.friendAt(2, 1));
    }

    @Test
    void arraysGrowPastInitialCapacity() {
        Graph graph = graphWith(100);
        for (int friend = 1; friend < 100; friend++) {
            graph.addFriendship(0, friend);
        }
        assertEquals(100, graph.personCount());
        assertEquals(99, graph.degree(0));
        assertEquals(99, graph.friendAt(0, 98));
    }

    @Test
    void unknownPersonIsRejected() {
        Graph graph = graphWith(2);
        assertThrows(IllegalArgumentException.class, () -> graph.addFriendship(0, 5));
        assertThrows(IllegalArgumentException.class, () -> graph.degree(-1));
    }

    static Graph graphWith(int people) {
        Graph graph = new Graph();
        for (int i = 0; i < people; i++) {
            graph.addPerson();
        }
        return graph;
    }
}
