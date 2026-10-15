package com.rumorsim.dsa;

/**
 * Breadth-first search that simulates the rumour spreading hop by hop.
 *
 * <p>Rule: everyone who receives the message forwards it to all their friends in the next
 * step. Fact-checked (blocked) people recognise it as fake, so they never receive or
 * forward it; BFS simply skips them.
 *
 * <p>Why BFS? A FIFO queue processes everyone at hop 1 before anyone at hop 2, so the first
 * time BFS reaches a person is along the shortest path, which is exactly the hop at which
 * they would get the message. DFS (a stack) would follow one long chain first and give
 * wrong hop numbers.
 */
public final class BfsSpread {

    private BfsSpread() {
    }

    /**
     * Spreads the rumour from {@code source} and records who got it at which hop.
     * If the source itself is blocked, only the source "has" the rumour (reach 1, 0 hops).
     * Time: O(V + E) (every person is queued at most once and every friendship looked at twice)
     * | Space: O(V) for level[], parent[] and the queue
     *
     * @param graph   the social network
     * @param source  person who starts the rumour
     * @param blocked blocked[p] is true if p is fact-checked (may be null = nobody blocked)
     */
    public static SpreadResult spread(Graph graph, int source, boolean[] blocked) {
        int personCount = graph.personCount();
        int[] level = new int[personCount];
        int[] parent = new int[personCount];
        for (int p = 0; p < personCount; p++) {
            level[p] = -1;
            parent[p] = -1;
        }

        IntQueue queue = new IntQueue(personCount);
        level[source] = 0;
        queue.enqueue(source);
        int totalReached = 1;
        int deepestLevel = 0;
        boolean sourceForwards = !isBlocked(blocked, source);

        while (sourceForwards && !queue.isEmpty()) {
            int current = queue.dequeue();
            for (int i = 0; i < graph.degree(current); i++) {
                int friend = graph.friendAt(current, i);
                if (level[friend] == -1 && !isBlocked(blocked, friend)) {
                    level[friend] = level[current] + 1;
                    parent[friend] = current;
                    queue.enqueue(friend);
                    totalReached++;
                    if (level[friend] > deepestLevel) {
                        deepestLevel = level[friend];
                    }
                }
            }
        }

        int[][] peopleAtHop = groupByLevel(level, deepestLevel);
        return new SpreadResult(source, level, parent, peopleAtHop, totalReached);
    }

    /**
     * Counts how many people the rumour reaches from {@code source}, without recording levels.
     * Used by the benchmark that runs BFS from every person.
     * Time: O(V + E) | Space: O(V)
     */
    public static int countReach(Graph graph, int source, boolean[] blocked) {
        if (isBlocked(blocked, source)) {
            return 1;
        }
        boolean[] visited = new boolean[graph.personCount()];
        IntQueue queue = new IntQueue(graph.personCount());
        visited[source] = true;
        queue.enqueue(source);
        int reached = 1;
        while (!queue.isEmpty()) {
            int current = queue.dequeue();
            for (int i = 0; i < graph.degree(current); i++) {
                int friend = graph.friendAt(current, i);
                if (!visited[friend] && !isBlocked(blocked, friend)) {
                    visited[friend] = true;
                    queue.enqueue(friend);
                    reached++;
                }
            }
        }
        return reached;
    }

    /**
     * Worst-case reach found the slow way: run BFS from every person and keep the maximum.
     * Union-Find gives the same answer in about O(E) (see UnionFind).
     * Time: O(V * (V + E)) | Space: O(V)
     */
    public static int worstCaseReach(Graph graph, boolean[] blocked) {
        int worst = 0;
        for (int source = 0; source < graph.personCount(); source++) {
            int reach = countReach(graph, source, blocked);
            if (reach > worst) {
                worst = reach;
            }
        }
        return worst;
    }

    /** Builds peopleAtHop[h] = all people whose level is h. Time: O(V) | Space: O(V) */
    private static int[][] groupByLevel(int[] level, int deepestLevel) {
        int[] countAtLevel = new int[deepestLevel + 1];
        for (int p = 0; p < level.length; p++) {
            if (level[p] >= 0) {
                countAtLevel[level[p]]++;
            }
        }
        int[][] peopleAtHop = new int[deepestLevel + 1][];
        for (int hop = 0; hop <= deepestLevel; hop++) {
            peopleAtHop[hop] = new int[countAtLevel[hop]];
        }
        int[] filled = new int[deepestLevel + 1];
        for (int p = 0; p < level.length; p++) {
            if (level[p] >= 0) {
                peopleAtHop[level[p]][filled[level[p]]] = p;
                filled[level[p]]++;
            }
        }
        return peopleAtHop;
    }

    private static boolean isBlocked(boolean[] blocked, int person) {
        return blocked != null && blocked[person];
    }
}
