package com.rumorsim.dsa;

/**
 * ★ ADVANCED ★ Union-Find (also called Disjoint Set Union).
 *
 * <p>Keeps people in groups. Each group is a small tree; the root of the tree is the
 * group's representative. {@code parent[p]} is p's parent in its tree (a root is its own
 * parent), {@code rank[r]} is an upper bound on the height of r's tree, and
 * {@code size[r]} is how many people are in the group whose root is r.
 *
 * <p><b>Path compression</b> (in {@link #find}): after finding the root of p, every person on
 * the path from p to the root is pointed directly at the root, so the next find is almost
 * instant.
 *
 * <p><b>Union by rank</b> (in {@link #union}): when two groups join, the root of the shorter
 * tree is hung under the root of the taller tree, so trees stay shallow.
 *
 * <p>With both tricks a sequence of m operations costs O(m · α(n)), where α is the inverse
 * Ackermann function. α(n) is at most 4 for any n that fits in the universe, so each
 * operation is effectively constant time.
 *
 * <p>In this project: after fact-checking, every friendship whose two people are both
 * unblocked is unioned. Each resulting group is a set of people the rumour can travel
 * between, so the largest group is the <b>worst-case reach</b> no matter who starts it.
 */
public class UnionFind {

    private final int[] parent;
    private final int[] rank;
    private final int[] size;
    private int componentCount;
    private int largestComponentSize;

    /**
     * Creates n separate groups, one per person.
     * Time: O(n) | Space: O(n)
     */
    public UnionFind(int n) {
        parent = new int[n];
        rank = new int[n];
        size = new int[n];
        for (int p = 0; p < n; p++) {
            parent[p] = p;
            size[p] = 1;
        }
        componentCount = n;
        largestComponentSize = n > 0 ? 1 : 0;
    }

    /**
     * Returns the root (representative) of p's group, compressing the path on the way.
     * Time: O(α(n)) amortised | Space: O(1)
     */
    public int find(int p) {
        int root = p;
        while (parent[root] != root) {
            root = parent[root];
        }
        // Path compression: point everyone on the path straight at the root.
        int current = p;
        while (parent[current] != root) {
            int next = parent[current];
            parent[current] = root;
            current = next;
        }
        return root;
    }

    /**
     * Joins the groups of a and b (union by rank).
     * Time: O(α(n)) amortised | Space: O(1)
     *
     * @return true if they were in different groups and have now been joined
     */
    public boolean union(int a, int b) {
        int rootA = find(a);
        int rootB = find(b);
        if (rootA == rootB) {
            return false;
        }
        if (rank[rootA] < rank[rootB]) {
            int temp = rootA;
            rootA = rootB;
            rootB = temp;
        }
        // rootA is now the taller (or equal) tree: hang rootB under it.
        parent[rootB] = rootA;
        size[rootA] += size[rootB];
        if (rank[rootA] == rank[rootB]) {
            rank[rootA]++;
        }
        componentCount--;
        if (size[rootA] > largestComponentSize) {
            largestComponentSize = size[rootA];
        }
        return true;
    }

    /**
     * Returns true if a and b are in the same group (the rumour can travel between them).
     * Time: O(α(n)) amortised | Space: O(1)
     */
    public boolean connected(int a, int b) {
        return find(a) == find(b);
    }

    /**
     * Number of people in p's group.
     * Time: O(α(n)) amortised | Space: O(1)
     */
    public int componentSize(int p) {
        return size[find(p)];
    }

    /**
     * Number of separate groups.
     * Time: O(1) | Space: O(1)
     */
    public int componentCount() {
        return componentCount;
    }

    /**
     * Size of the biggest group = worst-case reach of a rumour. Kept up to date by union,
     * which works because groups only ever grow.
     * Time: O(1) | Space: O(1)
     */
    public int largestComponentSize() {
        return largestComponentSize;
    }
}
