package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnionFindTest {

    @Test
    void everyoneStartsAlone() {
        UnionFind groups = new UnionFind(5);
        assertEquals(5, groups.componentCount());
        assertEquals(1, groups.largestComponentSize());
        assertEquals(1, groups.componentSize(3));
        assertFalse(groups.connected(0, 1));
    }

    @Test
    void unionJoinsGroupsAndCountsSizes() {
        UnionFind groups = new UnionFind(6);
        assertTrue(groups.union(0, 1));
        assertTrue(groups.union(1, 2));
        assertTrue(groups.union(3, 4));
        assertFalse(groups.union(0, 2));     // already in the same group
        assertEquals(3, groups.componentCount()); // {0,1,2} {3,4} {5}
        assertEquals(3, groups.componentSize(2));
        assertEquals(2, groups.componentSize(4));
        assertEquals(1, groups.componentSize(5));
        assertEquals(3, groups.largestComponentSize());
        assertTrue(groups.connected(0, 2));
        assertFalse(groups.connected(2, 3));
    }

    @Test
    void findReturnsSameRootForWholeGroup() {
        UnionFind groups = new UnionFind(8);
        for (int p = 1; p < 8; p++) {
            groups.union(0, p);
        }
        int root = groups.find(0);
        for (int p = 0; p < 8; p++) {
            assertEquals(root, groups.find(p));
        }
        assertEquals(1, groups.componentCount());
        assertEquals(8, groups.largestComponentSize());
    }

    @Test
    void bfsReachEqualsUnionFindComponentSize() {
        // Random graph with some people blocked: for EVERY source, BFS reach must equal
        // the size of the source's Union-Find group.
        Random random = new Random(42);
        int n = 200;
        Graph graph = GraphTest.graphWith(n);
        for (int i = 0; i < 300; i++) {
            graph.addFriendship(random.nextInt(n), random.nextInt(n));
        }
        boolean[] blocked = new boolean[n];
        for (int i = 0; i < 15; i++) {
            blocked[random.nextInt(n)] = true;
        }

        UnionFind groups = new UnionFind(n);
        for (int person = 0; person < n; person++) {
            for (int i = 0; i < graph.degree(person); i++) {
                int friend = graph.friendAt(person, i);
                if (!blocked[person] && !blocked[friend]) {
                    groups.union(person, friend);
                }
            }
        }

        for (int source = 0; source < n; source++) {
            assertEquals(groups.componentSize(source),
                    BfsSpread.spread(graph, source, blocked).totalReached(),
                    "source " + source);
        }
        assertEquals(groups.largestComponentSize(), BfsSpread.worstCaseReach(graph, blocked));
    }
}
