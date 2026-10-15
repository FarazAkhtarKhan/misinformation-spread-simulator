package com.rumorsim.dsa;

/**
 * One item in the {@link MaxHeap}: a person and their number of friends.
 *
 * @param personId the person
 * @param degree   their number of friends (the heap's key)
 */
public record HeapEntry(int personId, int degree) {
}
