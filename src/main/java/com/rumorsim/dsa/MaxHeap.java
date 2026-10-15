package com.rumorsim.dsa;

/**
 * Array-based binary <b>max-heap</b> of (personId, degree) pairs.
 * The person with the most friends is always at index 0.
 *
 * <p>The tree is stored in two parallel arrays, level by level:
 * the children of index i are at 2i+1 and 2i+2, and its parent is at (i-1)/2.
 * Heap rule: every parent's degree is &gt;= its children's degrees.
 * Ties are broken by the smaller person id so results are always the same.
 *
 * <p>Used to find the top-K influencers: {@link #buildHeap} in O(n) and then K calls to
 * {@link #extractMax} in O(K log n), instead of sorting all n people in O(n log n).
 */
public class MaxHeap {

    private static final int INITIAL_CAPACITY = 16;

    private int[] personIds;
    private int[] degrees;
    private int size;

    /**
     * Creates an empty heap.
     * Time: O(1) | Space: O(1)
     */
    public MaxHeap() {
        personIds = new int[INITIAL_CAPACITY];
        degrees = new int[INITIAL_CAPACITY];
    }

    /**
     * Adds one person: put them in the last slot, then move them up while they beat their parent.
     * Time: O(log n) | Space: O(1) amortised
     */
    public void insert(int personId, int degree) {
        if (size == personIds.length) {
            grow();
        }
        personIds[size] = personId;
        degrees[size] = degree;
        size++;
        heapifyUp(size - 1);
    }

    /**
     * Removes and returns the person with the most friends: move the last item to the root,
     * then move it down until the heap rule holds again.
     * Time: O(log n) | Space: O(1)
     *
     * @throws IllegalStateException if the heap is empty
     */
    public HeapEntry extractMax() {
        HeapEntry top = peek();
        size--;
        if (size > 0) {
            personIds[0] = personIds[size];
            degrees[0] = degrees[size];
            heapifyDown(0);
        }
        return top;
    }

    /**
     * Returns the person with the most friends without removing them.
     * Time: O(1) | Space: O(1)
     *
     * @throws IllegalStateException if the heap is empty
     */
    public HeapEntry peek() {
        if (size == 0) {
            throw new IllegalStateException("Heap is empty");
        }
        return new HeapEntry(personIds[0], degrees[0]);
    }

    /**
     * Number of items in the heap.
     * Time: O(1) | Space: O(1)
     */
    public int size() {
        return size;
    }

    /**
     * Returns true if the heap holds no items.
     * Time: O(1) | Space: O(1)
     */
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Replaces the heap contents with the given people and arranges them into a heap
     * <b>bottom-up</b>: call heapifyDown on every non-leaf, from the last one back to the root.
     *
     * <p>Why O(n) and not O(n log n)? Half of the nodes are leaves and need no work, a quarter
     * can move down at most 1 level, an eighth at most 2 levels, and so on.
     * The total n/4*1 + n/8*2 + n/16*3 + ... is less than n.
     * Time: O(n) | Space: O(n)
     */
    public void buildHeap(int[] ids, int[] keys) {
        if (ids.length != keys.length) {
            throw new IllegalArgumentException("ids and keys must have the same length");
        }
        int capacity = Math.max(INITIAL_CAPACITY, ids.length);
        personIds = new int[capacity];
        degrees = new int[capacity];
        for (int i = 0; i < ids.length; i++) {
            personIds[i] = ids[i];
            degrees[i] = keys[i];
        }
        size = ids.length;
        for (int i = size / 2 - 1; i >= 0; i--) {
            heapifyDown(i);
        }
    }

    /**
     * Moves the item at {@code index} up, swapping with its parent while it is bigger.
     * Time: O(log n) | Space: O(1)
     */
    private void heapifyUp(int index) {
        int child = index;
        while (child > 0) {
            int parent = (child - 1) / 2;
            if (!isHigher(child, parent)) {
                break;
            }
            swap(child, parent);
            child = parent;
        }
    }

    /**
     * Moves the item at {@code index} down, swapping with its bigger child while that child is bigger.
     * Time: O(log n) | Space: O(1)
     */
    private void heapifyDown(int index) {
        int parent = index;
        while (true) {
            int left = 2 * parent + 1;
            int right = 2 * parent + 2;
            int biggest = parent;
            if (left < size && isHigher(left, biggest)) {
                biggest = left;
            }
            if (right < size && isHigher(right, biggest)) {
                biggest = right;
            }
            if (biggest == parent) {
                return;
            }
            swap(parent, biggest);
            parent = biggest;
        }
    }

    /** True if item a should sit above item b: more friends, or same friends and smaller id. */
    private boolean isHigher(int a, int b) {
        if (degrees[a] != degrees[b]) {
            return degrees[a] > degrees[b];
        }
        return personIds[a] < personIds[b];
    }

    private void swap(int a, int b) {
        int tempId = personIds[a];
        personIds[a] = personIds[b];
        personIds[b] = tempId;
        int tempDegree = degrees[a];
        degrees[a] = degrees[b];
        degrees[b] = tempDegree;
    }

    private void grow() {
        int[] biggerIds = new int[personIds.length * 2];
        int[] biggerDegrees = new int[degrees.length * 2];
        for (int i = 0; i < size; i++) {
            biggerIds[i] = personIds[i];
            biggerDegrees[i] = degrees[i];
        }
        personIds = biggerIds;
        degrees = biggerDegrees;
    }
}
