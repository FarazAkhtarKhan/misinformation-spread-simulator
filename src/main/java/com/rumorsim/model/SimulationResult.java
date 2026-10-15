package com.rumorsim.model;

/**
 * One saved spread run (a row of the {@code simulations} table).
 *
 * @param id            database id (0 before it is saved)
 * @param network       "demo" (12 people) or "full" (300 people)
 * @param sourceId      person who started the rumour
 * @param kBlocked      how many people were fact-checked
 * @param strategy      "none", "top-k" or "random"
 * @param peopleReached people who received the rumour (including the source)
 * @param hops          number of forwarding steps until the rumour stopped
 * @param largestGroup  worst-case reach (largest Union-Find group)
 * @param createdAt     when the run happened, "yyyy-MM-dd HH:mm:ss"
 */
public record SimulationResult(int id, String network, int sourceId, int kBlocked, String strategy,
                               int peopleReached, int hops, int largestGroup, String createdAt) {
}
