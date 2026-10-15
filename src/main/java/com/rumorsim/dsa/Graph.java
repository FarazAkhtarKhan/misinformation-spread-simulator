package com.rumorsim.dsa;

/**
 * Undirected social network stored as an <b>adjacency list</b> built from plain arrays.
 *
 * <p>People are numbered 0, 1, 2, ... in the order they are added.
 * {@code friends[p]} is an int array holding the ids of p's friends, and
 * {@code friendCount[p]} says how many slots of that array are in use.
 * When a row is full it is doubled in size (like an ArrayList, but written by hand).
 *
 * <p>Example with 4 people and friendships 0-1, 0-2, 2-3:
 * <pre>
 *   0 : [1, 2]
 *   1 : [0]
 *   2 : [0, 3]
 *   3 : [2]
 * </pre>
 * Memory is O(V + E), compared with O(V^2) for an adjacency matrix.
 */
public class Graph {

    private static final int INITIAL_PEOPLE_CAPACITY = 16;
    private static final int INITIAL_FRIENDS_CAPACITY = 4;

    private int[][] friends;
    private int[] friendCount;
    private int personCount;
    private int friendshipCount;

    /**
     * Creates an empty graph.
     * Time: O(1) | Space: O(1)
     */
    public Graph() {
        friends = new int[INITIAL_PEOPLE_CAPACITY][];
        friendCount = new int[INITIAL_PEOPLE_CAPACITY];
    }

    /**
     * Adds a new person with no friends and returns their id.
     * Time: O(1) amortised (arrays double when full) | Space: O(1) amortised
     */
    public int addPerson() {
        if (personCount == friends.length) {
            growPeopleArrays();
        }
        friends[personCount] = new int[INITIAL_FRIENDS_CAPACITY];
        friendCount[personCount] = 0;
        personCount++;
        return personCount - 1;
    }

    /**
     * Adds an undirected friendship between a and b (stored in both rows).
     * Self-friendships and duplicates are ignored.
     * Time: O(deg(a)) for the duplicate check | Space: O(1) amortised
     *
     * @return true if a new friendship was added
     */
    public boolean addFriendship(int a, int b) {
        checkPerson(a);
        checkPerson(b);
        if (a == b || areFriends(a, b)) {
            return false;
        }
        appendFriend(a, b);
        appendFriend(b, a);
        friendshipCount++;
        return true;
    }

    /**
     * Returns true if a and b are friends.
     * Time: O(deg(a)) | Space: O(1)
     */
    public boolean areFriends(int a, int b) {
        checkPerson(a);
        int[] row = friends[a];
        for (int i = 0; i < friendCount[a]; i++) {
            if (row[i] == b) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns a copy of the friend ids of a person.
     * Time: O(deg(person)) | Space: O(deg(person))
     */
    public int[] getFriends(int person) {
        checkPerson(person);
        int[] copy = new int[friendCount[person]];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = friends[person][i];
        }
        return copy;
    }

    /**
     * Returns the index-th friend of a person, without copying (used by fast loops such as BFS).
     * Time: O(1) | Space: O(1)
     */
    public int friendAt(int person, int index) {
        checkPerson(person);
        if (index < 0 || index >= friendCount[person]) {
            throw new IndexOutOfBoundsException("Friend index " + index + " out of range");
        }
        return friends[person][index];
    }

    /**
     * Number of friends of a person (the degree of the node).
     * Time: O(1) | Space: O(1)
     */
    public int degree(int person) {
        checkPerson(person);
        return friendCount[person];
    }

    /**
     * Number of people (nodes) in the graph.
     * Time: O(1) | Space: O(1)
     */
    public int personCount() {
        return personCount;
    }

    /**
     * Number of friendships (undirected edges) in the graph.
     * Time: O(1) | Space: O(1)
     */
    public int friendshipCount() {
        return friendshipCount;
    }

    private void appendFriend(int person, int friend) {
        if (friendCount[person] == friends[person].length) {
            int[] bigger = new int[friends[person].length * 2];
            for (int i = 0; i < friendCount[person]; i++) {
                bigger[i] = friends[person][i];
            }
            friends[person] = bigger;
        }
        friends[person][friendCount[person]] = friend;
        friendCount[person]++;
    }

    private void growPeopleArrays() {
        int newCapacity = friends.length * 2;
        int[][] biggerFriends = new int[newCapacity][];
        int[] biggerCounts = new int[newCapacity];
        for (int i = 0; i < personCount; i++) {
            biggerFriends[i] = friends[i];
            biggerCounts[i] = friendCount[i];
        }
        friends = biggerFriends;
        friendCount = biggerCounts;
    }

    private void checkPerson(int person) {
        if (person < 0 || person >= personCount) {
            throw new IllegalArgumentException("No person with id " + person);
        }
    }
}
