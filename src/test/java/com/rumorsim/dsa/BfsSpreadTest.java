package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Small known graph used in these tests:
 * <pre>
 *     1
 *    / \
 *   0   3 - 4 - 5        6 (no friends)
 *    \ /
 *     2
 * </pre>
 */
class BfsSpreadTest {

    private Graph knownGraph() {
        Graph graph = GraphTest.graphWith(7);
        graph.addFriendship(0, 1);
        graph.addFriendship(0, 2);
        graph.addFriendship(1, 3);
        graph.addFriendship(2, 3);
        graph.addFriendship(3, 4);
        graph.addFriendship(4, 5);
        return graph;
    }

    @Test
    void levelsAreHopDistances() {
        SpreadResult result = BfsSpread.spread(knownGraph(), 0, null);
        assertEquals(0, result.levelOf(0));
        assertEquals(1, result.levelOf(1));
        assertEquals(1, result.levelOf(2));
        assertEquals(2, result.levelOf(3));
        assertEquals(3, result.levelOf(4));
        assertEquals(4, result.levelOf(5));
        assertEquals(-1, result.levelOf(6));
        assertEquals(6, result.totalReached());
        assertEquals(4, result.hops());
    }

    @Test
    void peopleAtEachHopAreGrouped() {
        SpreadResult result = BfsSpread.spread(knownGraph(), 0, null);
        assertArrayEquals(new int[]{0}, result.peopleAtHop(0));
        assertArrayEquals(new int[]{1, 2}, result.peopleAtHop(1));
        assertArrayEquals(new int[]{3}, result.peopleAtHop(2));
        assertArrayEquals(new int[]{5}, result.peopleAtHop(4));
    }

    @Test
    void parentIsTheFriendWhoForwardedIt() {
        SpreadResult result = BfsSpread.spread(knownGraph(), 0, null);
        assertEquals(-1, result.parentOf(0));
        assertEquals(0, result.parentOf(1));
        assertEquals(1, result.parentOf(3));   // 1 is dequeued before 2, so it forwards first
        assertEquals(4, result.parentOf(5));
    }

    @Test
    void blockedPersonStopsTheSpread() {
        boolean[] blocked = new boolean[7];
        blocked[3] = true;
        SpreadResult result = BfsSpread.spread(knownGraph(), 0, blocked);
        assertEquals(3, result.totalReached());   // 0, 1, 2
        assertEquals(1, result.hops());
        assertEquals(-1, result.levelOf(3));
        assertEquals(-1, result.levelOf(4));
    }

    @Test
    void blockedSourceReachesOnlyItself() {
        boolean[] blocked = new boolean[7];
        blocked[0] = true;
        SpreadResult result = BfsSpread.spread(knownGraph(), 0, blocked);
        assertEquals(1, result.totalReached());
        assertEquals(0, result.hops());
    }

    @Test
    void countReachMatchesSpread() {
        Graph graph = knownGraph();
        boolean[] blocked = new boolean[7];
        blocked[4] = true;
        assertEquals(BfsSpread.spread(graph, 1, blocked).totalReached(), BfsSpread.countReach(graph, 1, blocked));
    }

    @Test
    void worstCaseReachIsTheBiggestSpread() {
        Graph graph = knownGraph();
        assertEquals(6, BfsSpread.worstCaseReach(graph, null));
        boolean[] blocked = new boolean[7];
        blocked[3] = true;
        assertEquals(3, BfsSpread.worstCaseReach(graph, blocked)); // {0,1,2}
    }
}
