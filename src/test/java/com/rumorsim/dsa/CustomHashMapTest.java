package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomHashMapTest {

    @Test
    void putAndGet() {
        CustomHashMap<String, Integer> map = new CustomHashMap<>();
        map.put("arun_23", 23);
        map.put("priya_7", 7);
        assertEquals(23, map.get("arun_23"));
        assertEquals(7, map.get("priya_7"));
        assertNull(map.get("nobody"));
        assertTrue(map.containsKey("priya_7"));
        assertFalse(map.containsKey("nobody"));
        assertEquals(2, map.size());
    }

    @Test
    void putSameKeyReplacesValue() {
        CustomHashMap<String, Integer> map = new CustomHashMap<>();
        map.put("a", 1);
        map.put("a", 2);
        assertEquals(2, map.get("a"));
        assertEquals(1, map.size());
    }

    @Test
    void removeDeletesOnlyThatKey() {
        CustomHashMap<String, Integer> map = new CustomHashMap<>();
        map.put("a", 1);
        map.put("b", 2);
        assertEquals(1, map.remove("a"));
        assertNull(map.remove("a"));
        assertFalse(map.containsKey("a"));
        assertEquals(2, map.get("b"));
        assertEquals(1, map.size());
    }

    @Test
    void rehashesAboveLoadFactorAndKeepsAllEntries() {
        CustomHashMap<String, Integer> map = new CustomHashMap<>();
        assertEquals(16, map.capacity());
        for (int i = 0; i < 12; i++) {     // 12 / 16 = 0.75, not above the limit yet
            map.put("person_" + i, i);
        }
        assertEquals(16, map.capacity());
        map.put("person_12", 12);          // 13 / 16 > 0.75 -> rehash to 32 buckets
        assertEquals(32, map.capacity());
        for (int i = 13; i < 1000; i++) {
            map.put("person_" + i, i);
        }
        assertEquals(1000, map.size());
        assertTrue((double) map.size() / map.capacity() <= 0.75);
        for (int i = 0; i < 1000; i++) {
            assertEquals(i, map.get("person_" + i));
        }
    }

    @Test
    void collidingKeysAreKeptInTheSameChain() {
        // "Aa" and "BB" have the same hashCode in Java, so they always share a bucket.
        CustomHashMap<String, Integer> map = new CustomHashMap<>();
        map.put("Aa", 1);
        map.put("BB", 2);
        assertEquals(1, map.get("Aa"));
        assertEquals(2, map.get("BB"));
        map.remove("Aa");
        assertEquals(2, map.get("BB"));
    }
}
