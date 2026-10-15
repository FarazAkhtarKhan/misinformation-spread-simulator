package com.rumorsim.model;

/**
 * One person in the social network (a node in the graph).
 *
 * @param id        position of the person in the graph (0, 1, 2, ...)
 * @param name      generated display name, e.g. "Arun_23"
 * @param community friend circle the person belongs to (0 .. communities-1)
 */
public record Person(int id, String name, int community) {
}
