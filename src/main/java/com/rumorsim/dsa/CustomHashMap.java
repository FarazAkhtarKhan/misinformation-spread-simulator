package com.rumorsim.dsa;

/**
 * Hash map written from scratch, using <b>separate chaining</b>.
 *
 * <p>The map is an array of "buckets". A key's bucket is {@code hash(key) % buckets.length}.
 * Keys that land in the same bucket (a collision) are kept in a small linked list (a chain)
 * in that bucket. When the map gets more than 75% full (size / buckets &gt; 0.75) the bucket
 * array is doubled and every entry is re-inserted (rehash), so chains stay short and
 * get/put stay O(1) on average.
 *
 * <p>Used for the search box: lower-case name to person id.
 */
public class CustomHashMap<K, V> {

    private static final int INITIAL_CAPACITY = 16;
    private static final double MAX_LOAD_FACTOR = 0.75;

    /** One entry in a chain. */
    private static class Node<K, V> {
        final K key;
        V value;
        Node<K, V> next;

        Node(K key, V value, Node<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Node<K, V>[] buckets;
    private int size;

    /**
     * Creates an empty map with 16 buckets.
     * Time: O(1) | Space: O(1)
     */
    public CustomHashMap() {
        buckets = newBucketArray(INITIAL_CAPACITY);
    }

    /**
     * Stores the value for the key, replacing any old value. Rehashes when load factor &gt; 0.75.
     * Time: O(1) average, O(n) during a rehash | Space: O(1) amortised
     */
    public void put(K key, V value) {
        checkKey(key);
        int index = bucketIndex(key, buckets.length);
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                node.value = value;
                return;
            }
        }
        buckets[index] = new Node<>(key, value, buckets[index]);
        size++;
        if ((double) size / buckets.length > MAX_LOAD_FACTOR) {
            rehash();
        }
    }

    /**
     * Returns the value for the key, or null if the key is not in the map.
     * Time: O(1) average | Space: O(1)
     */
    public V get(K key) {
        checkKey(key);
        for (Node<K, V> node = buckets[bucketIndex(key, buckets.length)]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                return node.value;
            }
        }
        return null;
    }

    /**
     * Returns true if the key is in the map.
     * Time: O(1) average | Space: O(1)
     */
    public boolean containsKey(K key) {
        checkKey(key);
        for (Node<K, V> node = buckets[bucketIndex(key, buckets.length)]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes the key and returns its old value, or null if it was not there.
     * Time: O(1) average | Space: O(1)
     */
    public V remove(K key) {
        checkKey(key);
        int index = bucketIndex(key, buckets.length);
        Node<K, V> previous = null;
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (node.key.equals(key)) {
                if (previous == null) {
                    buckets[index] = node.next;
                } else {
                    previous.next = node.next;
                }
                size--;
                return node.value;
            }
            previous = node;
        }
        return null;
    }

    /**
     * Number of keys stored.
     * Time: O(1) | Space: O(1)
     */
    public int size() {
        return size;
    }

    /**
     * Current number of buckets (grows on rehash). Exposed so tests can check rehashing.
     * Time: O(1) | Space: O(1)
     */
    public int capacity() {
        return buckets.length;
    }

    /** Doubles the bucket array and moves every node to its new bucket. Time: O(n) */
    private void rehash() {
        Node<K, V>[] bigger = newBucketArray(buckets.length * 2);
        for (int i = 0; i < buckets.length; i++) {
            Node<K, V> node = buckets[i];
            while (node != null) {
                Node<K, V> next = node.next;
                int index = bucketIndex(node.key, bigger.length);
                node.next = bigger[index];
                bigger[index] = node;
                node = next;
            }
        }
        buckets = bigger;
    }

    /** Clears the sign bit so the hash is never negative, then takes the remainder. */
    private int bucketIndex(K key, int bucketCount) {
        return (key.hashCode() & 0x7fffffff) % bucketCount;
    }

    @SuppressWarnings("unchecked")
    private Node<K, V>[] newBucketArray(int capacity) {
        return (Node<K, V>[]) new Node[capacity];
    }

    private void checkKey(K key) {
        if (key == null) {
            throw new IllegalArgumentException("Key must not be null");
        }
    }
}
