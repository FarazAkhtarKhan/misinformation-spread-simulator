package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.function.Consumer;

/**
 * The narration card at the bottom of the network view. Six steps walk through the whole
 * idea; every step runs the real code (Graph, BFS, MaxHeap, Union-Find) through
 * {@link SimulationController} and highlights what changed. Each step rebuilds its state from
 * scratch, so Back works exactly like Next.
 */
class GuidedDemo {

    private static final int STEP_COUNT = 6;
    private static final int TOP_COUNT = 3;
    private static final int MAX_QUEUE_CHIPS = 10;
    private static final int STARTER = 0;   // Arun in the demo network
    private static final double CARD_WIDTH = 720;

    private final SimulationController simulation;
    private final NetworkService network;
    private final FactCheckService factCheckService;
    private final NetworkView view;
    private final Consumer<String> status;

    private final VBox card = new VBox();
    private final Label stepLabel = new Label();
    private final Label headline = new Label();
    private final Label detail = new Label();
    private final VBox extra = new VBox();
    private final Button backButton = Ui.button("Back", Feather.CHEVRON_LEFT);
    private final Button nextButton = Ui.button("Next", Feather.CHEVRON_RIGHT);
    private int step;

    GuidedDemo(SimulationController simulation, FactCheckService factCheckService, NetworkView view,
               Consumer<String> status) {
        this.simulation = simulation;
        this.network = simulation.network();
        this.factCheckService = factCheckService;
        this.view = view;
        this.status = status;
        buildCard();
    }

    /** The card node, to be placed at the bottom of the network view. */
    Node card() {
        return card;
    }

    /** Starts (or restarts) the guided demo at step 1. */
    void open() {
        card.setVisible(true);
        showStep(1);
        reserveSpaceForCard();
    }

    /** Fits the network into the space above the card, so the card never hides anyone. */
    private void reserveSpaceForCard() {
        if (card.isVisible()) {
            view.reserveBottom(card.getHeight() + 2 * Ui.GAP);
        }
    }

    /** Hides the card and stops any animation; the network keeps its current colours. */
    void close() {
        if (card.isVisible()) {
            simulation.stopAnimation();
            view.clearSpotlight();
            card.setVisible(false);
            view.reserveBottom(0);
        }
    }

    private void buildCard() {
        stepLabel.getStyleClass().add("narration-step");
        Button closeButton = new Button(null, new FontIcon(Feather.X));
        closeButton.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        closeButton.setOnAction(event -> {
            close();
            status.accept("Guided demo closed. Everything is still interactive.");
        });
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox top = new HBox(stepLabel, topSpacer, closeButton);
        top.getStyleClass().add("button-row");

        headline.getStyleClass().add("narration-headline");
        headline.setWrapText(true);
        headline.setMinHeight(Region.USE_PREF_SIZE);
        detail.getStyleClass().add("narration-detail");
        detail.setWrapText(true);
        detail.setMinHeight(Region.USE_PREF_SIZE);
        extra.getStyleClass().add("narration-extra");

        backButton.setMaxWidth(Region.USE_PREF_SIZE);
        backButton.setOnAction(event -> showStep(step - 1));
        nextButton.setMaxWidth(Region.USE_PREF_SIZE);
        nextButton.setContentDisplay(ContentDisplay.RIGHT);
        nextButton.getStyleClass().add(Styles.ACCENT);
        nextButton.setOnAction(event -> {
            if (step < STEP_COUNT) {
                showStep(step + 1);
            } else {
                close();
                status.accept("Guided demo finished. Try your own source, or press Fact-check top K.");
            }
        });
        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        HBox buttons = new HBox(backButton, bottomSpacer, nextButton);
        buttons.getStyleClass().add("button-row");

        card.getChildren().addAll(top, headline, detail, extra, buttons);
        card.getStyleClass().add("narration-card");
        card.setMaxSize(CARD_WIDTH, Region.USE_PREF_SIZE);
        card.setVisible(false);
        card.heightProperty().addListener((obs, oldHeight, newHeight) -> reserveSpaceForCard());
    }

    // ------------------------------------------------------------------ the six steps

    private void showStep(int newStep) {
        step = newStep;
        stepLabel.setText("Step " + step + " of " + STEP_COUNT);
        backButton.setDisable(step == 1);
        nextButton.setText(step == STEP_COUNT ? "Finish" : "Next");
        extra.getChildren().clear();
        view.clearSpotlight();
        simulation.resetAll();

        String starter = network.person(STARTER).name();
        int[] top = factCheckService.topInfluencers(TOP_COUNT);
        switch (step) {
            case 1 -> {
                view.spotlightFriends(STARTER);
                say("This is a social network. Each circle is a person, each line a friendship.",
                        "Graph stored as an adjacency list: " + starter + " → ["
                                + Narration.list(network, network.graph().getFriends(STARTER))
                                + "]. Memory O(V + E), friends of a person in O(degree).");
                status.accept(starter + "'s row in the adjacency list: "
                        + Narration.names(network, network.graph().getFriends(STARTER)) + ".");
            }
            case 2 -> {
                simulation.chooseSource(STARTER);
                view.pulse(new int[]{STARTER});
                say(starter + " starts a rumour.",
                        "The source is person " + STARTER + " in the graph; finding their friends is a direct "
                                + "array lookup, O(1).");
            }
            case 3 -> {
                simulation.chooseSource(STARTER);
                say("BFS spreads it hop by hop using a queue.",
                        "Queue (first in, first out): people are told in hop order. BFS visits each person "
                                + "and friendship once: O(V + E).");
                playReplayWithQueueChips();
            }
            case 4 -> {
                simulation.chooseSource(STARTER);
                view.spotlight(top);
                view.pulse(top);
                say("The max-heap finds the most connected people.",
                        "MaxHeap: buildHeap O(n), then " + TOP_COUNT + " × extractMax O(log n). "
                                + "Total O(n + K log n), no full sort needed.");
                extra.getChildren().add(topChips(top));
                status.accept("Top " + TOP_COUNT + " influencers from the max-heap: " + Narration.names(network, top) + ".");
            }
            case 5 -> {
                simulation.chooseSource(STARTER);
                simulation.applyFactChecks(top, "top-k", "Fact-checked the top " + TOP_COUNT + " influencers");
                say("We fact-check them. Now they won't forward the rumour.",
                        "BFS skips fact-checked people. Same queue, same O(V + E), smaller spread.");
                playReplayWithQueueChips();
            }
            default -> {
                simulation.chooseSource(STARTER);
                simulation.applyFactChecks(top, "top-k", "Fact-checked the top " + TOP_COUNT + " influencers");
                simulation.showWholeSpread();
                simulation.setShowGroups(true);
                say("Union-Find shows the network split into groups. The largest group is the worst case.",
                        "Union-Find: union every friendship between two people who are not fact-checked. "
                                + "Path compression + union by rank: O(α(n)) per operation, about O(1).");
                ResultCard result = new ResultCard();
                result.show(simulation.result());
                extra.getChildren().add(result);
            }
        }
    }

    private void say(String boldSentence, String dataStructureLine) {
        headline.setText(boldSentence);
        detail.setText(dataStructureLine);
    }

    /** Runs the BFS replay and shows the queue as chips that fill and empty. */
    private void playReplayWithQueueChips() {
        FlowPane chips = new FlowPane();
        chips.getStyleClass().add("chip-row");
        Label queueLabel = Ui.caption("Queue (front → back)");
        extra.getChildren().addAll(queueLabel, chips);
        int[][] previous = {new int[0]};
        simulation.playQueueReplay(queue -> {
            showQueue(chips, queue, previous[0]);
            previous[0] = queue;
        });
    }

    private void showQueue(FlowPane chips, int[] queue, int[] previousQueue) {
        chips.getChildren().clear();
        if (queue.length == 0) {
            chips.getChildren().add(Ui.caption("empty: nobody left to forward it"));
            return;
        }
        int shown = Math.min(queue.length, MAX_QUEUE_CHIPS);
        for (int i = 0; i < shown; i++) {
            Label chip = new Label(network.person(queue[i]).name());
            chip.getStyleClass().add("queue-chip");
            if (!contains(previousQueue, queue[i])) {
                chip.getStyleClass().add("fresh");
            }
            chips.getChildren().add(chip);
        }
        if (queue.length > shown) {
            chips.getChildren().add(Ui.caption("+" + (queue.length - shown) + " more"));
        }
    }

    private Node topChips(int[] top) {
        FlowPane chips = new FlowPane();
        chips.getStyleClass().add("chip-row");
        for (int rank = 0; rank < top.length; rank++) {
            Label chip = new Label((rank + 1) + ". " + network.person(top[rank]).name() + " · "
                    + network.graph().degree(top[rank]) + " friends");
            chip.getStyleClass().addAll("queue-chip", "fresh");
            chips.getChildren().add(chip);
        }
        return chips;
    }

    private static boolean contains(int[] values, int value) {
        for (int candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }
}
