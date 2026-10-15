package com.rumorsim.service;

import com.rumorsim.dsa.Graph;
import com.rumorsim.dsa.MaxHeap;
import com.rumorsim.dsa.UnionFind;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Chooses who to fact-check (top influencers or random people) and measures the
 * worst-case reach that remains, using Union-Find.
 */
public class FactCheckService {

    /** One row of the influencer-vs-random comparison. */
    public record ComparisonRow(int k, int influencerWorstCase, double randomWorstCase) {
    }

    private final Graph graph;

    public FactCheckService(Graph graph) {
        this.graph = graph;
    }

    /**
     * The k people with the most friends, best first.
     * buildHeap is O(n), then k extractMax calls are O(k log n): total O(n + k log n).
     */
    public int[] topInfluencers(int k) {
        int n = graph.personCount();
        int[] ids = new int[n];
        int[] degrees = new int[n];
        for (int person = 0; person < n; person++) {
            ids[person] = person;
            degrees[person] = graph.degree(person);
        }
        MaxHeap heap = new MaxHeap();
        heap.buildHeap(ids, degrees);
        int count = Math.min(k, n);
        int[] top = new int[count];
        for (int i = 0; i < count; i++) {
            top[i] = heap.extractMax().personId();
        }
        return top;
    }

    /** k different people chosen at random (partial Fisher-Yates shuffle). */
    public int[] randomPeople(int k, Random random) {
        int n = graph.personCount();
        int[] ids = new int[n];
        for (int person = 0; person < n; person++) {
            ids[person] = person;
        }
        int count = Math.min(k, n);
        for (int i = 0; i < count; i++) {
            int j = i + random.nextInt(n - i);
            int temp = ids[i];
            ids[i] = ids[j];
            ids[j] = temp;
        }
        int[] chosen = new int[count];
        System.arraycopy(ids, 0, chosen, 0, count);
        return chosen;
    }

    /** Turns a list of fact-checked people into a blocked[] array for BFS / Union-Find. */
    public boolean[] toBlockedArray(int[] people) {
        boolean[] blocked = new boolean[graph.personCount()];
        for (int person : people) {
            blocked[person] = true;
        }
        return blocked;
    }

    /** Groups people the rumour can travel between. See {@link #buildGroups(Graph, boolean[])}. */
    public UnionFind buildGroups(boolean[] blocked) {
        return buildGroups(graph, blocked);
    }

    /**
     * Unions every friendship where neither person is blocked. Each friendship is stored
     * twice in the adjacency list, so only the copy with person &lt; friend is used.
     * Time: O(V + E · α(V)) | Space: O(V)
     */
    public static UnionFind buildGroups(Graph graph, boolean[] blocked) {
        UnionFind groups = new UnionFind(graph.personCount());
        for (int person = 0; person < graph.personCount(); person++) {
            if (blocked != null && blocked[person]) {
                continue;
            }
            for (int i = 0; i < graph.degree(person); i++) {
                int friend = graph.friendAt(person, i);
                if (person < friend && (blocked == null || !blocked[friend])) {
                    groups.union(person, friend);
                }
            }
        }
        return groups;
    }

    /**
     * For K = 0..maxK: worst-case reach after fact-checking the top-K influencers, and the
     * average worst-case reach after fact-checking K random people ({@code randomTries} tries).
     */
    public List<ComparisonRow> compareStrategies(int maxK, int randomTries, long seed) {
        Random random = new Random(seed);
        int[] allTop = topInfluencers(maxK);
        List<ComparisonRow> rows = new ArrayList<>();
        for (int k = 0; k <= maxK; k++) {
            int[] topK = new int[k];
            System.arraycopy(allTop, 0, topK, 0, k);
            int influencerWorst = buildGroups(toBlockedArray(topK)).largestComponentSize();

            long randomTotal = 0;
            for (int attempt = 0; attempt < randomTries; attempt++) {
                int[] chosen = randomPeople(k, random);
                randomTotal += buildGroups(toBlockedArray(chosen)).largestComponentSize();
            }
            rows.add(new ComparisonRow(k, influencerWorst, (double) randomTotal / randomTries));
        }
        return rows;
    }
}
