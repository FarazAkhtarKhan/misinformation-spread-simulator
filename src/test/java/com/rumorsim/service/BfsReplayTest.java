package com.rumorsim.service;

import com.rumorsim.dsa.Graph;
import com.rumorsim.dsa.SpreadResult;
import com.rumorsim.util.NetworkGenerator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BfsReplayTest {

    private final Graph demoGraph = demo().graph();

    private static NetworkService demo() {
        NetworkGenerator.Network network = NetworkGenerator.generateDemo();
        return new NetworkService(network.people(), network.friendships());
    }

    @Test
    void firstStepDequeuesTheSourceAndQueuesItsFriends() {
        SpreadResult result = new SpreadService(demoGraph, null, "demo").spread(0, null);
        List<BfsReplay.Event> events = BfsReplay.replay(demoGraph, result);
        BfsReplay.Event first = events.getFirst();
        assertEquals(0, first.dequeued());                           // Arun
        assertArrayEquals(new int[]{1, 2}, first.enqueued());        // Priya, Kavya
        assertArrayEquals(new int[]{1, 2}, first.queueAfter());
    }

    @Test
    void replayDequeuesEveryReachedPersonOnceInLevelOrder() {
        boolean[] blocked = new boolean[demoGraph.personCount()];
        blocked[5] = true;   // Vikram
        SpreadResult result = new SpreadService(demoGraph, null, "demo").spread(0, blocked);
        List<BfsReplay.Event> events = BfsReplay.replay(demoGraph, result);

        assertEquals(result.totalReached(), events.size());   // one dequeue per reached person
        assertTrue(events.getLast().queueAfter().length == 0);  // the queue ends empty
        int previousLevel = 0;
        for (BfsReplay.Event event : events) {
            int level = result.levelOf(event.dequeued());
            assertTrue(level >= previousLevel, "queue is first-in-first-out, so levels never go down");
            previousLevel = level;
            for (int friend : event.enqueued()) {
                assertEquals(level + 1, result.levelOf(friend));
            }
        }
    }
}
