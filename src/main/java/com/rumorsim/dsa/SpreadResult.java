package com.rumorsim.dsa;

/**
 * Everything one BFS spread run found out. Created by {@link BfsSpread#spread}.
 *
 * <ul>
 *   <li>{@code level[p]}  hop at which person p received the rumour (0 = source, -1 = never)</li>
 *   <li>{@code parent[p]} the friend who forwarded it to p (-1 for the source / not reached);
 *       the UI uses this to colour the edge the message travelled along</li>
 *   <li>{@code peopleAtHop[h]} the people who received it at hop h, so the UI can animate hop by hop</li>
 * </ul>
 */
public class SpreadResult {

    private final int source;
    private final int[] level;
    private final int[] parent;
    private final int[][] peopleAtHop;
    private final int totalReached;

    /**
     * Stores the arrays produced by BFS.
     * Time: O(1) | Space: O(1) (the arrays are not copied)
     */
    public SpreadResult(int source, int[] level, int[] parent, int[][] peopleAtHop, int totalReached) {
        this.source = source;
        this.level = level;
        this.parent = parent;
        this.peopleAtHop = peopleAtHop;
        this.totalReached = totalReached;
    }

    /**
     * Person who started the rumour.
     * Time: O(1) | Space: O(1)
     */
    public int source() {
        return source;
    }

    /**
     * Total people who received the rumour, including the source.
     * Time: O(1) | Space: O(1)
     */
    public int totalReached() {
        return totalReached;
    }

    /**
     * Number of forwarding steps until the rumour stopped (the deepest level).
     * Time: O(1) | Space: O(1)
     */
    public int hops() {
        return peopleAtHop.length - 1;
    }

    /**
     * Hop at which the person was reached, or -1 if never reached.
     * Time: O(1) | Space: O(1)
     */
    public int levelOf(int person) {
        return level[person];
    }

    /**
     * Friend who forwarded the rumour to this person, or -1 (source / not reached).
     * Time: O(1) | Space: O(1)
     */
    public int parentOf(int person) {
        return parent[person];
    }

    /**
     * People newly reached at the given hop (hop 0 holds only the source).
     * Time: O(1) | Space: O(1) (returns the stored array, do not modify)
     */
    public int[] peopleAtHop(int hop) {
        return peopleAtHop[hop];
    }
}
