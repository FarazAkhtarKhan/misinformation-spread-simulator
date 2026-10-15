package com.rumorsim.service;

import com.rumorsim.dsa.Graph;
import com.rumorsim.util.NetworkGenerator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactCheckServiceTest {

    private final NetworkService network = defaultNetwork();
    private final FactCheckService factCheck = new FactCheckService(network.graph());

    private static NetworkService defaultNetwork() {
        NetworkGenerator.Network generated = NetworkGenerator.generateDefault();
        return new NetworkService(generated.people(), generated.friendships());
    }

    @Test
    void topInfluencersAreSortedByFriendCount() {
        Graph graph = network.graph();
        int[] top = factCheck.topInfluencers(20);
        assertEquals(20, top.length);
        for (int i = 1; i < top.length; i++) {
            assertTrue(graph.degree(top[i - 1]) >= graph.degree(top[i]));
        }
        // Nobody outside the top 20 has more friends than the 20th person.
        int lowestTopDegree = graph.degree(top[19]);
        boolean[] inTop = factCheck.toBlockedArray(top);
        for (int person = 0; person < graph.personCount(); person++) {
            if (!inTop[person]) {
                assertTrue(graph.degree(person) <= lowestTopDegree);
            }
        }
    }

    @Test
    void randomPeopleAreDistinct() {
        int[] chosen = factCheck.randomPeople(50, new Random(3));
        boolean[] seen = new boolean[network.graph().personCount()];
        for (int person : chosen) {
            assertTrue(!seen[person], "picked twice: " + person);
            seen[person] = true;
        }
    }

    @Test
    void noFactCheckingMeansOneGroupOfEveryone() {
        assertEquals(300, factCheck.buildGroups(null).largestComponentSize());
    }

    @Test
    void influencersBeatRandomPeople() {
        List<FactCheckService.ComparisonRow> rows = factCheck.compareStrategies(20, 10, 1L);
        assertEquals(21, rows.size());
        assertEquals(300, rows.get(0).influencerWorstCase());
        FactCheckService.ComparisonRow k10 = rows.get(10);
        assertTrue(k10.influencerWorstCase() < k10.randomWorstCase());
        assertTrue(k10.influencerWorstCase() <= 150, "top-10 should at least halve the worst case");
    }

    @Test
    void nameLookupIsCaseInsensitive() {
        String name = network.person(23).name();
        assertEquals(23, network.findIdByName(name.toUpperCase()));
        assertEquals(-1, network.findIdByName("Nobody_999"));
        assertTrue(network.suggestions(name.substring(0, 3), 5).size() > 0);
    }
}
