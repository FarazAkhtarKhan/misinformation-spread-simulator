package com.rumorsim.ui;

import com.rumorsim.dsa.SpreadResult;
import com.rumorsim.dsa.UnionFind;
import com.rumorsim.service.BfsReplay;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import com.rumorsim.service.SpreadService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The state of one simulation (source, fact-checked people, groups, current spread) and the
 * actions on it. The side panel buttons and the guided demo both call these methods, so they
 * always agree. Every action is narrated in plain English through {@code status}.
 */
class SimulationController {

    /** Numbers for the result card: reach without vs with fact-checking, and the worst case. */
    record Result(int withoutFactCheck, int withFactCheck, int worstCase) {
        int percentChange() {
            return (int) Math.round(100.0 * (withFactCheck - withoutFactCheck) / withoutFactCheck);
        }

        /** "−50%" (a real minus sign) or "+0%". */
        String changeText() {
            int percent = percentChange();
            return percent < 0 ? "−" + (-percent) + "%" : "+" + percent + "%";
        }
    }

    private static final Duration HOP_INTERVAL = Duration.millis(500);
    private static final Duration DEMO_QUEUE_INTERVAL = Duration.millis(800);
    private static final long RANDOM_SEED = 2026L;

    private final NetworkService network;
    private final SpreadService spreadService;
    private final FactCheckService factCheckService;
    private final NetworkView view;
    private final Consumer<String> status;
    private final boolean demo;
    private final Random random = new Random(RANDOM_SEED);
    private Runnable onChange = () -> { };

    private int source = -1;
    private boolean[] blocked;
    private int kBlocked;
    private String strategy = "none";
    private UnionFind groups;
    private boolean showGroups;
    private SpreadResult spread;
    private int shownHop = -1;
    private int reachedSoFar;
    private boolean finished;
    private int reachWithoutFactCheck;
    private Timeline timeline;

    SimulationController(NetworkService network, SpreadService spreadService, FactCheckService factCheckService,
                         NetworkView view, Consumer<String> status, boolean demo) {
        this.network = network;
        this.spreadService = spreadService;
        this.factCheckService = factCheckService;
        this.view = view;
        this.status = status;
        this.demo = demo;
        this.blocked = new boolean[network.graph().personCount()];
        this.groups = factCheckService.buildGroups(blocked);
        view.setGroups(groups);
        view.setOnPersonClicked(this::chooseSource);
    }

    // ------------------------------------------------------------------ read-only state for the UI

    void setOnChange(Runnable listener) {
        onChange = listener;
    }

    NetworkService network() {
        return network;
    }

    int source() {
        return source;
    }

    boolean isBlocked(int person) {
        return blocked[person];
    }

    UnionFind groups() {
        return groups;
    }

    boolean showingGroups() {
        return showGroups;
    }

    /** People reached so far in the current animation, or -1 if nothing is shown. */
    int reachedSoFar() {
        return spread == null || shownHop < 0 ? -1 : reachedSoFar;
    }

    /** Hop currently shown, or -1. */
    int shownHop() {
        return spread == null ? -1 : shownHop;
    }

    /** The result card numbers, or null until a spread with fact-checking has finished. */
    Result result() {
        if (!finished || kBlocked == 0) {
            return null;
        }
        return new Result(reachWithoutFactCheck, spread.totalReached(), groups.largestComponentSize());
    }

    // ------------------------------------------------------------------ source and spread

    void chooseSource(int person) {
        resetSpread();
        source = person;
        view.setSource(person);
        String name = network.person(person).name();
        if (blocked[person]) {
            status.accept(name + " is fact-checked, so they will not forward the rumour. Press Spread anyway.");
        } else {
            status.accept(name + " will start the rumour (" + network.graph().degree(person)
                    + " friends). Press Spread to watch it travel.");
        }
        onChange.run();
    }

    /** Spread: run BFS and animate it one hop every 0.5 s. */
    void startSpread() {
        if (!ensureSpreadComputed()) {
            return;
        }
        stopAnimation();
        showHop(0);
        timeline = new Timeline(new KeyFrame(HOP_INTERVAL, event -> {
            if (shownHop < spread.hops()) {
                showHop(shownHop + 1);
            } else {
                stopAnimation();
                finish();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    /** Step: show exactly one more hop. */
    void step() {
        boolean isNewRun = spread == null;
        if (!ensureSpreadComputed()) {
            return;
        }
        stopAnimation();
        if (isNewRun || shownHop < 0) {
            showHop(0);
        } else if (shownHop < spread.hops()) {
            showHop(shownHop + 1);
        } else {
            finish();
        }
    }

    /** Shows the finished spread at once, without animation (guided demo, last step). */
    void showWholeSpread() {
        if (!ensureSpreadComputed()) {
            return;
        }
        stopAnimation();
        reachedSoFar = spread.totalReached();
        shownHop = spread.hops();
        view.showHop(spread.hops());
        finished = true;
        onChange.run();
    }

    /**
     * Guided demo: replays the real BFS queue. In the demo network every dequeue is one tick
     * (so you see each person forward it); in the full network one tick is one whole hop.
     *
     * @param onQueue called with the queue contents (front first) after every tick
     */
    void playQueueReplay(Consumer<int[]> onQueue) {
        if (!ensureSpreadComputed()) {
            return;
        }
        stopAnimation();
        List<List<BfsReplay.Event>> ticks = groupIntoTicks(BfsReplay.replay(network.graph(), spread));

        shownHop = 0;
        reachedSoFar = 1;
        view.showHop(0);
        onQueue.accept(new int[]{source});
        status.accept("Hop 0: " + network.person(source).name() + " starts the rumour. The queue holds just "
                + network.person(source).name() + ".");
        onChange.run();

        int[] nextTick = {0};
        timeline = new Timeline(new KeyFrame(demo ? DEMO_QUEUE_INTERVAL : HOP_INTERVAL, event -> {
            if (nextTick[0] < ticks.size()) {
                playTick(ticks.get(nextTick[0]), onQueue);
                nextTick[0]++;
            } else {
                stopAnimation();
                finish();
            }
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    private List<List<BfsReplay.Event>> groupIntoTicks(List<BfsReplay.Event> events) {
        List<List<BfsReplay.Event>> ticks = new ArrayList<>();
        for (BfsReplay.Event event : events) {
            boolean sameHopAsPrevious = !ticks.isEmpty() && !demo
                    && spread.levelOf(ticks.getLast().getFirst().dequeued()) == spread.levelOf(event.dequeued());
            if (sameHopAsPrevious) {
                ticks.getLast().add(event);
            } else {
                ticks.add(new ArrayList<>(List.of(event)));
            }
        }
        return ticks;
    }

    private void playTick(List<BfsReplay.Event> tick, Consumer<int[]> onQueue) {
        List<Integer> forwarders = new ArrayList<>();
        List<Integer> received = new ArrayList<>();
        for (BfsReplay.Event event : tick) {
            if (event.enqueued().length > 0) {
                forwarders.add(event.dequeued());
            }
            for (int person : event.enqueued()) {
                received.add(person);
            }
        }
        int[] newPeople = toArray(received);
        int hop = spread.levelOf(tick.getFirst().dequeued()) + 1;
        reachedSoFar += newPeople.length;
        if (newPeople.length > 0) {
            shownHop = hop;
            view.reveal(newPeople);
        }
        onQueue.accept(tick.getLast().queueAfter());

        String who = Narration.names(network, toArray(forwarders));
        if (newPeople.length == 0) {
            status.accept(Narration.names(network, new int[]{tick.getFirst().dequeued()})
                    + " leaves the queue: all their friends already have it or are fact-checked.");
        } else if (demo) {
            status.accept("Hop " + hop + ": " + who + " forwarded it to " + Narration.names(network, newPeople)
                    + " (total " + reachedSoFar + "). They join the back of the queue.");
        } else {
            status.accept("Hop " + hop + ": " + who + " forwarded it to " + Narration.newPeople(newPeople.length)
                    + " (total " + reachedSoFar + ")");
        }
        onChange.run();
    }

    /** Runs BFS once per run and saves the run to SQLite. Returns false if no source is chosen. */
    private boolean ensureSpreadComputed() {
        if (source < 0) {
            status.accept("First click a person in the network to choose who starts the rumour.");
            return false;
        }
        if (spread == null) {
            spread = spreadService.spread(source, blocked);
            reachWithoutFactCheck = kBlocked == 0 ? spread.totalReached()
                    : spreadService.spread(source, null).totalReached();
            shownHop = -1;
            finished = false;
            view.setSpread(spread);
            try {
                spreadService.saveRun(spread, kBlocked, strategy, groups.largestComponentSize());
            } catch (SQLException e) {
                RumorSimApp.showError("Could not save this run to the database", e);
            }
        }
        return true;
    }

    private void showHop(int hop) {
        shownHop = hop;
        view.showHop(hop);
        int[] newPeople = spread.peopleAtHop(hop);
        reachedSoFar = hop == 0 ? newPeople.length : reachedSoFar + newPeople.length;
        if (hop == 0) {
            status.accept("Hop 0: " + network.person(source).name() + " starts the rumour.");
        } else {
            String whoGotIt = newPeople.length <= 3 ? Narration.names(network, newPeople)
                    : Narration.newPeople(newPeople.length);
            status.accept("Hop " + hop + ": " + Narration.names(network, forwardersOf(newPeople))
                    + " forwarded it to " + whoGotIt + " (total " + reachedSoFar + ")");
        }
        onChange.run();
    }

    /** The distinct people who passed the rumour to these people, in order. */
    private int[] forwardersOf(int[] people) {
        Set<Integer> forwarders = new LinkedHashSet<>();
        for (int person : people) {
            forwarders.add(spread.parentOf(person));
        }
        return toArray(new ArrayList<>(forwarders));
    }

    /** The spread has stopped: narrate the summary and show the result card. */
    private void finish() {
        finished = true;
        String summary = "Done: the rumour reached " + spread.totalReached() + " of "
                + network.graph().personCount() + " people in " + spread.hops() + " hops.";
        Result result = result();
        if (result != null) {
            summary += " Without fact-checking it would reach " + result.withoutFactCheck() + " ("
                    + result.changeText() + ").";
        }
        status.accept(summary);
        onChange.run();
    }

    void resetSpread() {
        stopAnimation();
        spread = null;
        shownHop = -1;
        reachedSoFar = 0;
        finished = false;
        view.clearSpread();
        onChange.run();
    }

    void stopAnimation() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    // ------------------------------------------------------------------ fact-checking

    void factCheckTopK(int k) {
        applyFactChecks(factCheckService.topInfluencers(k), "top-k",
                "Fact-checked the top " + k + " influencers (found with the max-heap)");
    }

    void factCheckRandom(int k) {
        applyFactChecks(factCheckService.randomPeople(k, random), "random",
                "Fact-checked " + k + " random people");
    }

    void clearFactChecks() {
        applyFactChecks(new int[0], "none", "Removed all fact-checks");
    }

    /** Blocks the chosen people, rebuilds the Union-Find groups and updates everything. */
    void applyFactChecks(int[] people, String newStrategy, String message) {
        int previousWorst = groups.largestComponentSize();
        resetSpread();
        blocked = factCheckService.toBlockedArray(people);
        kBlocked = people.length;
        strategy = newStrategy;
        groups = factCheckService.buildGroups(blocked);
        view.setBlocked(blocked);
        view.setGroups(groups);
        String names = people.length > 0 && people.length <= 3 ? " (" + Narration.names(network, people) + ")" : "";
        status.accept(message + names + ". Worst-case reach is now " + groups.largestComponentSize()
                + " (was " + previousWorst + ")." + (source >= 0 ? " Press Spread to see the new reach." : ""));
        onChange.run();
    }

    void setShowGroups(boolean show) {
        if (show == showGroups) {
            return;
        }
        showGroups = show;
        view.setShowGroups(show);
        if (show) {
            status.accept("Union-Find found " + groups.componentCount() + " groups. The largest (red) has "
                    + groups.largestComponentSize() + " people: that is the worst-case reach.");
        } else {
            status.accept("Back to the normal colours.");
        }
        onChange.run();
    }

    /** Back to a clean start: no source, nobody fact-checked, no spread, normal colours. */
    void resetAll() {
        resetSpread();
        source = -1;
        view.setSource(-1);
        blocked = new boolean[network.graph().personCount()];
        kBlocked = 0;
        strategy = "none";
        groups = factCheckService.buildGroups(blocked);
        view.setBlocked(blocked);
        view.setGroups(groups);
        showGroups = false;
        view.setShowGroups(false);
        onChange.run();
    }

    private static int[] toArray(List<Integer> values) {
        int[] array = new int[values.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = values.get(i);
        }
        return array;
    }
}
