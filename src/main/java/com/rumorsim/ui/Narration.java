package com.rumorsim.ui;

import com.rumorsim.service.NetworkService;

/** Turns lists of people into plain-English text for the status bar and the guided demo. */
final class Narration {

    private static final int MAX_NAMES = 3;

    private Narration() {
    }

    /** "Priya", "Priya and Rahul", "Priya, Rahul and Kavya", "Priya, Rahul and 5 others". */
    static String names(NetworkService network, int[] people) {
        if (people.length == 0) {
            return "nobody";
        }
        int shown = people.length <= MAX_NAMES ? people.length : MAX_NAMES - 1;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < shown; i++) {
            if (i > 0) {
                text.append(i == people.length - 1 ? " and " : ", ");
            }
            text.append(network.person(people[i]).name());
        }
        if (shown < people.length) {
            text.append(" and ").append(people.length - shown).append(" others");
        }
        return text.toString();
    }

    /** A plain comma list, like a row of the adjacency list: "Priya, Kavya" (long rows end in "… +8"). */
    static String list(NetworkService network, int[] people) {
        int maxShown = MAX_NAMES * 2;
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Math.min(people.length, maxShown); i++) {
            text.append(i > 0 ? ", " : "").append(network.person(people[i]).name());
        }
        if (people.length > maxShown) {
            text.append(", … +").append(people.length - maxShown);
        }
        return text.toString();
    }

    /** "1 new person" / "4 new people". */
    static String newPeople(int count) {
        return count == 1 ? "1 new person" : count + " new people";
    }
}
