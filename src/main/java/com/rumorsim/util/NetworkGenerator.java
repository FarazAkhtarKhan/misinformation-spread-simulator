package com.rumorsim.util;

import com.rumorsim.model.Friendship;
import com.rumorsim.model.Person;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Generates a repeatable (fixed seed) social network that looks like real friend circles:
 * <ul>
 *   <li>people are split into communities (friend circles) with many links inside each one</li>
 *   <li>only a few ordinary friendships cross between communities</li>
 *   <li>a handful of "influencers" have many more friends, including friends in other
 *       communities, so they act as bridges</li>
 * </ul>
 */
public final class NetworkGenerator {

    /** Default network shown in the app. */
    public static final int DEFAULT_PEOPLE = 300;
    public static final int DEFAULT_COMMUNITIES = 6;
    public static final int DEFAULT_INFLUENCERS = 10;
    public static final long DEFAULT_SEED = 42L;

    private static final int EXTRA_LINKS_PER_PERSON = 2;
    private static final int INFLUENCER_INSIDE_LINKS = 12;
    private static final int INFLUENCER_OUTSIDE_LINKS = 8;
    private static final int PEOPLE_PER_ORDINARY_BRIDGE = 100;

    private static final String[] FIRST_NAMES = {
            "Arun", "Priya", "Rahul", "Ananya", "Vikram", "Sneha", "Karan", "Divya", "Rohan", "Meera",
            "Aditya", "Kavya", "Suresh", "Pooja", "Imran", "Fatima", "Arjun", "Neha", "Sanjay", "Lakshmi",
            "Farhan", "Ayesha", "Manoj", "Deepa", "Nikhil", "Shreya", "Ravi", "Anjali", "Zaid", "Sara",
            "Harish", "Nisha", "Gaurav", "Ishita", "Varun", "Swati", "Kabir", "Tanvi", "Rajesh", "Meena"
    };

    /** The small hand-made demo network: 3 friend circles of 4 people. */
    private static final String[] DEMO_NAMES = {
            "Arun", "Priya", "Kavya", "Rahul",      // circle 1
            "Sneha", "Vikram", "Meera", "Arjun",    // circle 2
            "Divya", "Karthik", "Anjali", "Rohan"   // circle 3
    };
    private static final int DEMO_CIRCLE_SIZE = 4;
    private static final int[][] DEMO_FRIENDSHIPS = {
            {0, 1}, {0, 2}, {1, 2}, {1, 3}, {2, 3},       // inside circle 1
            {4, 5}, {5, 6}, {6, 7}, {4, 7}, {5, 7},       // inside circle 2
            {8, 9}, {9, 10}, {10, 11}, {8, 11}, {9, 11},  // inside circle 3
            {1, 5}, {5, 9},   // Vikram is the bridge: friends with Priya (circle 1) and Karthik (circle 3)
            {3, 4}            // one ordinary link between circles: Rahul - Sneha
    };

    /** People and friendships produced by the generator. */
    public record Network(List<Person> people, List<Friendship> friendships, int communityCount) {
    }

    private NetworkGenerator() {
    }

    /**
     * The 12-person demo network used to explain the algorithms step by step.
     * Vikram (5 friends) is the bridge between the circles; Priya and Karthik (4 friends) are
     * the people he connects to.
     */
    public static Network generateDemo() {
        List<Person> people = new ArrayList<>();
        for (int id = 0; id < DEMO_NAMES.length; id++) {
            people.add(new Person(id, DEMO_NAMES[id], id / DEMO_CIRCLE_SIZE));
        }
        List<Friendship> friendships = new ArrayList<>();
        for (int[] pair : DEMO_FRIENDSHIPS) {
            friendships.add(new Friendship(pair[0], pair[1]));
        }
        return new Network(people, friendships, DEMO_NAMES.length / DEMO_CIRCLE_SIZE);
    }

    /** The default 300-person, 6-community network. */
    public static Network generateDefault() {
        return generate(DEFAULT_PEOPLE, DEFAULT_COMMUNITIES, DEFAULT_INFLUENCERS, DEFAULT_SEED);
    }

    /**
     * Generates a network. The same arguments always give the same network.
     *
     * @param peopleCount     number of people
     * @param communityCount  number of friend circles
     * @param influencerCount number of people with many extra friends
     * @param seed            random seed
     */
    public static Network generate(int peopleCount, int communityCount, int influencerCount, long seed) {
        Random random = new Random(seed);
        List<Person> people = new ArrayList<>();
        List<Friendship> friendships = new ArrayList<>();
        Set<Long> existingPairs = new HashSet<>();

        // Communities are consecutive blocks of ids: community c owns ids [start[c], start[c+1]).
        int[] communityStart = new int[communityCount + 1];
        for (int c = 0; c <= communityCount; c++) {
            communityStart[c] = (int) ((long) c * peopleCount / communityCount);
        }
        for (int id = 0; id < peopleCount; id++) {
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + "_" + id;
            people.add(new Person(id, name, communityOf(id, communityStart)));
        }

        // 1. Inside every community: a random tree (keeps the community connected) plus extra links.
        for (int c = 0; c < communityCount; c++) {
            int start = communityStart[c];
            int end = communityStart[c + 1];
            for (int person = start + 1; person < end; person++) {
                int earlier = start + random.nextInt(person - start);
                addPair(person, earlier, peopleCount, existingPairs, friendships);
            }
            for (int person = start; person < end; person++) {
                for (int i = 0; i < EXTRA_LINKS_PER_PERSON; i++) {
                    int other = start + random.nextInt(end - start);
                    addPair(person, other, peopleCount, existingPairs, friendships);
                }
            }
        }

        // 2. A few ordinary friendships between different communities.
        int ordinaryBridges = Math.max(1, peopleCount / PEOPLE_PER_ORDINARY_BRIDGE);
        int added = 0;
        while (added < ordinaryBridges && communityCount > 1) {
            int a = random.nextInt(peopleCount);
            int b = random.nextInt(peopleCount);
            if (communityOf(a, communityStart) != communityOf(b, communityStart)
                    && addPair(a, b, peopleCount, existingPairs, friendships)) {
                added++;
            }
        }

        // 3. Influencers: spread over the communities, with many friends inside and outside.
        for (int i = 0; i < influencerCount; i++) {
            int c = i % communityCount;
            int start = communityStart[c];
            int end = communityStart[c + 1];
            int influencer = start + random.nextInt(end - start);
            for (int j = 0; j < INFLUENCER_INSIDE_LINKS; j++) {
                addPair(influencer, start + random.nextInt(end - start), peopleCount, existingPairs, friendships);
            }
            for (int j = 0; j < INFLUENCER_OUTSIDE_LINKS; j++) {
                int other = random.nextInt(peopleCount);
                if (communityOf(other, communityStart) != c) {
                    addPair(influencer, other, peopleCount, existingPairs, friendships);
                }
            }
        }
        return new Network(people, friendships, communityCount);
    }

    private static int communityOf(int id, int[] communityStart) {
        int c = 0;
        while (id >= communityStart[c + 1]) {
            c++;
        }
        return c;
    }

    /** Adds the friendship unless it is a self-link or a duplicate. Returns true if added. */
    private static boolean addPair(int a, int b, int peopleCount, Set<Long> existingPairs,
                                   List<Friendship> friendships) {
        if (a == b) {
            return false;
        }
        int low = Math.min(a, b);
        int high = Math.max(a, b);
        long key = (long) low * peopleCount + high;
        if (!existingPairs.add(key)) {
            return false;
        }
        friendships.add(new Friendship(low, high));
        return true;
    }
}
