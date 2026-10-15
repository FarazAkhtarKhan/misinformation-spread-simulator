package com.rumorsim.service;

import com.rumorsim.dsa.Graph;
import com.rumorsim.dsa.SpreadResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Rebuilds, step by step, what the queue inside {@link com.rumorsim.dsa.BfsSpread} did,
 * so the Guided demo can show the queue filling and emptying.
 *
 * <p>It does not run a second, different BFS: it reads the real result. When BFS takes
 * {@code current} out of the queue, it adds exactly those friends whose {@code parent} is
 * {@code current}, in the order they appear in the adjacency list. Replaying that rule
 * gives the same queue contents, in the same order, as the real run.
 */
public final class BfsReplay {

    /**
     * One dequeue of the BFS loop.
     *
     * @param dequeued   person taken from the front of the queue (they forward the rumour now)
     * @param enqueued   friends who received it from them, added to the back of the queue
     * @param queueAfter queue contents after this step, front first
     */
    public record Event(int dequeued, int[] enqueued, int[] queueAfter) {
    }

    private BfsReplay() {
    }

    /** All dequeue steps of the BFS run, in order. Time O(V + E). */
    public static List<Event> replay(Graph graph, SpreadResult result) {
        List<Event> events = new ArrayList<>();
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(result.source());
        while (!queue.isEmpty()) {
            int current = queue.poll();
            List<Integer> received = new ArrayList<>();
            for (int i = 0; i < graph.degree(current); i++) {
                int friend = graph.friendAt(current, i);
                if (result.parentOf(friend) == current) {
                    received.add(friend);
                    queue.add(friend);
                }
            }
            events.add(new Event(current, toArray(received), toArray(queue)));
        }
        return events;
    }

    private static int[] toArray(Iterable<Integer> values) {
        List<Integer> list = new ArrayList<>();
        values.forEach(list::add);
        int[] array = new int[list.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = list.get(i);
        }
        return array;
    }
}
