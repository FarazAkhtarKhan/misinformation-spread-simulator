package com.rumorsim.util;

import com.rumorsim.model.Friendship;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NetworkGeneratorTest {

    @Test
    void sameSeedGivesSameNetwork() {
        NetworkGenerator.Network first = NetworkGenerator.generateDefault();
        NetworkGenerator.Network second = NetworkGenerator.generateDefault();
        assertEquals(first.people(), second.people());
        assertEquals(first.friendships(), second.friendships());
    }

    @Test
    void defaultNetworkHasExpectedShape() {
        NetworkGenerator.Network network = NetworkGenerator.generateDefault();
        assertEquals(300, network.people().size());
        assertEquals(6, network.communityCount());
        for (int id = 0; id < network.people().size(); id++) {
            assertEquals(id, network.people().get(id).id());
        }
    }

    @Test
    void demoNetworkHasThreeCirclesOfFourAndVikramIsTheBridge() {
        NetworkGenerator.Network demo = NetworkGenerator.generateDemo();
        assertEquals(12, demo.people().size());
        assertEquals(3, demo.communityCount());
        assertEquals("Arun", demo.people().get(0).name());
        assertEquals("Vikram", demo.people().get(5).name());
        for (int id = 0; id < 12; id++) {
            assertEquals(id / 4, demo.people().get(id).community());
        }

        NetworkService network = new NetworkService(demo.people(), demo.friendships());
        FactCheckService factCheck = new FactCheckService(network.graph());
        assertArrayEquals(new int[]{5, 1, 9}, factCheck.topInfluencers(3));   // Vikram, Priya, Karthik
        assertEquals(12, factCheck.buildGroups(null).largestComponentSize());
        boolean[] onlyVikram = new boolean[12];
        onlyVikram[5] = true;
        assertTrue(factCheck.buildGroups(onlyVikram).largestComponentSize() < 11, "Vikram is a bridge");
        // Fact-checking the top 3 halves the worst case: 12 -> 6.
        assertEquals(6, factCheck.buildGroups(factCheck.toBlockedArray(factCheck.topInfluencers(3)))
                .largestComponentSize());
    }

    @Test
    void noSelfLinksOrDuplicates() {
        NetworkGenerator.Network network = NetworkGenerator.generateDefault();
        Set<String> seen = new HashSet<>();
        for (Friendship friendship : network.friendships()) {
            assertNotEquals(friendship.personA(), friendship.personB());
            assertTrue(seen.add(friendship.personA() + "-" + friendship.personB()));
        }
    }
}
