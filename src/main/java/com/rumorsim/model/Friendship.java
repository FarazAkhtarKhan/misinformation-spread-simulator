package com.rumorsim.model;

/**
 * An undirected friendship (an edge in the graph) between two people.
 *
 * @param personA id of the first person
 * @param personB id of the second person
 */
public record Friendship(int personA, int personB) {
}
