package com.rumorsim.service;

import com.rumorsim.dsa.BfsSpread;
import com.rumorsim.util.NetworkGenerator;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Measures real running times to check the theory:
 * <ul>
 *   <li>worst-case reach: BFS from every person O(V·(V+E)) vs Union-Find O(E·α(V))</li>
 *   <li>top-20 influencers: full sort O(n log n) vs buildHeap + 20 extractMax O(n + K log n)</li>
 * </ul>
 */
public class BenchmarkService {

    public static final int[] SIZES = {500, 1_000, 2_000, 5_000, 10_000};
    public static final int TOP_K = 20;

    private static final int PEOPLE_PER_COMMUNITY = 50;
    private static final int PEOPLE_PER_INFLUENCER = 30;
    private static final long SEED = 7L;

    /** Times (milliseconds) for one network size. {@code sameAnswer} confirms both methods agree. */
    public record BenchmarkRow(int people, int friendships, double bfsAllMs, double unionFindMs,
                               double sortMs, double heapMs, boolean sameAnswer) {
    }

    /** Generates a network of {@code people} people and times all four methods on it. */
    public BenchmarkRow measure(int people) {
        NetworkGenerator.Network network = NetworkGenerator.generate(people,
                Math.max(6, people / PEOPLE_PER_COMMUNITY), people / PEOPLE_PER_INFLUENCER, SEED);
        NetworkService networkService = new NetworkService(network.people(), network.friendships());
        FactCheckService factCheck = new FactCheckService(networkService.graph());

        // Fact-check the top 5 influencers so the network is split into several groups.
        boolean[] blocked = factCheck.toBlockedArray(factCheck.topInfluencers(5));

        int[] bfsAnswer = new int[1];
        int[] unionFindAnswer = new int[1];
        double bfsAllMs = averageMillis(1, () ->
                bfsAnswer[0] = BfsSpread.worstCaseReach(networkService.graph(), blocked));
        double unionFindMs = averageMillis(20, () ->
                unionFindAnswer[0] = FactCheckService.buildGroups(networkService.graph(), blocked).largestComponentSize());

        int[][] sortAnswer = new int[1][];
        int[][] heapAnswer = new int[1][];
        double sortMs = averageMillis(50, () -> sortAnswer[0] = topBySorting(networkService, TOP_K));
        double heapMs = averageMillis(50, () -> heapAnswer[0] = factCheck.topInfluencers(TOP_K));

        boolean same = bfsAnswer[0] == unionFindAnswer[0] && Arrays.equals(sortAnswer[0], heapAnswer[0]);
        return new BenchmarkRow(people, networkService.graph().friendshipCount(),
                bfsAllMs, unionFindMs, sortMs, heapMs, same);
    }

    /** The "obvious" way: sort everyone by friend count (most first), then take the first k. */
    private static int[] topBySorting(NetworkService networkService, int k) {
        int n = networkService.graph().personCount();
        Integer[] ids = new Integer[n];
        for (int person = 0; person < n; person++) {
            ids[person] = person;
        }
        Comparator<Integer> mostFriendsFirst = Comparator
                .comparingInt((Integer person) -> networkService.graph().degree(person)).reversed()
                .thenComparingInt(person -> person);
        Arrays.sort(ids, mostFriendsFirst);
        int[] top = new int[Math.min(k, n)];
        for (int i = 0; i < top.length; i++) {
            top[i] = ids[i];
        }
        return top;
    }

    /** Runs the task once to warm up the JIT, then returns the average of {@code repeats} timed runs. */
    private static double averageMillis(int repeats, Runnable task) {
        task.run();
        long start = System.nanoTime();
        for (int i = 0; i < repeats; i++) {
            task.run();
        }
        return (System.nanoTime() - start) / 1_000_000.0 / repeats;
    }
}
