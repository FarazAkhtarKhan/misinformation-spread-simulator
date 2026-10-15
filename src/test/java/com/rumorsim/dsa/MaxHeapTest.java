package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MaxHeapTest {

    @Test
    void insertThenExtractGivesDescendingOrder() {
        MaxHeap heap = new MaxHeap();
        int[] degrees = {5, 1, 9, 3, 7, 2};
        for (int id = 0; id < degrees.length; id++) {
            heap.insert(id, degrees[id]);
        }
        assertEquals(new HeapEntry(2, 9), heap.peek());
        int[] expectedDegrees = {9, 7, 5, 3, 2, 1};
        for (int expected : expectedDegrees) {
            assertEquals(expected, heap.extractMax().degree());
        }
        assertTrue(heap.isEmpty());
    }

    @Test
    void buildHeapGivesSameOrderAsInserting() {
        int[] ids = {0, 1, 2, 3, 4, 5, 6, 7};
        int[] degrees = {4, 8, 1, 8, 6, 2, 9, 3};
        MaxHeap heap = new MaxHeap();
        heap.buildHeap(ids, degrees);
        assertEquals(8, heap.size());
        // Ties (two people with 8 friends) come out smaller id first.
        int[] expectedIds = {6, 1, 3, 4, 0, 7, 5, 2};
        for (int expectedId : expectedIds) {
            assertEquals(expectedId, heap.extractMax().personId());
        }
    }

    @Test
    void largeRandomHeapAlwaysExtractsInOrder() {
        Random random = new Random(7);
        int n = 1000;
        int[] ids = new int[n];
        int[] degrees = new int[n];
        for (int i = 0; i < n; i++) {
            ids[i] = i;
            degrees[i] = random.nextInt(50);
        }
        MaxHeap heap = new MaxHeap();
        heap.buildHeap(ids, degrees);
        HeapEntry previous = heap.extractMax();
        while (!heap.isEmpty()) {
            HeapEntry current = heap.extractMax();
            assertTrue(previous.degree() >= current.degree());
            previous = current;
        }
    }

    @Test
    void emptyHeapFails() {
        MaxHeap heap = new MaxHeap();
        assertThrows(IllegalStateException.class, heap::peek);
        assertThrows(IllegalStateException.class, heap::extractMax);
    }
}
