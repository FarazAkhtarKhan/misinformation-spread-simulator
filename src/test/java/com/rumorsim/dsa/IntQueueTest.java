package com.rumorsim.dsa;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntQueueTest {

    @Test
    void firstInFirstOut() {
        IntQueue queue = new IntQueue(4);
        queue.enqueue(10);
        queue.enqueue(20);
        queue.enqueue(30);
        assertEquals(3, queue.size());
        assertEquals(10, queue.dequeue());
        assertEquals(20, queue.dequeue());
        assertEquals(30, queue.dequeue());
        assertTrue(queue.isEmpty());
    }

    @Test
    void wrapsAroundAndGrowsKeepingOrder() {
        IntQueue queue = new IntQueue(3);
        queue.enqueue(1);
        queue.enqueue(2);
        queue.dequeue();          // head moves forward, so the next enqueues wrap around
        queue.enqueue(3);
        queue.enqueue(4);
        queue.enqueue(5);         // full: forces a grow while wrapped
        assertEquals(4, queue.size());
        for (int expected = 2; expected <= 5; expected++) {
            assertEquals(expected, queue.dequeue());
        }
    }

    @Test
    void dequeueOnEmptyQueueFails() {
        assertThrows(IllegalStateException.class, () -> new IntQueue(2).dequeue());
    }
}
