package com.rumorsim.dsa;

/**
 * First-in-first-out queue of ints, stored in a circular array.
 *
 * <p>{@code head} points at the next item to remove and {@code tail} at the next free slot.
 * Both move forward and wrap around to 0 at the end of the array, so space freed by
 * dequeue is reused. When the array is full it is doubled.
 *
 * <p>BFS needs a FIFO queue: people who received the message earlier forward it earlier,
 * which is exactly what makes BFS visit people in order of hop distance.
 */
public class IntQueue {

    private int[] items;
    private int head;
    private int tail;
    private int size;

    /**
     * Creates an empty queue that can hold {@code capacity} items before it has to grow.
     * Time: O(capacity) | Space: O(capacity)
     */
    public IntQueue(int capacity) {
        items = new int[Math.max(1, capacity)];
    }

    /**
     * Adds a value at the back of the queue.
     * Time: O(1) amortised | Space: O(1) amortised
     */
    public void enqueue(int value) {
        if (size == items.length) {
            grow();
        }
        items[tail] = value;
        tail = (tail + 1) % items.length;
        size++;
    }

    /**
     * Removes and returns the value at the front of the queue.
     * Time: O(1) | Space: O(1)
     *
     * @throws IllegalStateException if the queue is empty
     */
    public int dequeue() {
        if (size == 0) {
            throw new IllegalStateException("Queue is empty");
        }
        int value = items[head];
        head = (head + 1) % items.length;
        size--;
        return value;
    }

    /**
     * Returns true if the queue holds no items.
     * Time: O(1) | Space: O(1)
     */
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Number of items in the queue.
     * Time: O(1) | Space: O(1)
     */
    public int size() {
        return size;
    }

    private void grow() {
        int[] bigger = new int[items.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = items[(head + i) % items.length];
        }
        items = bigger;
        head = 0;
        tail = size;
    }
}
