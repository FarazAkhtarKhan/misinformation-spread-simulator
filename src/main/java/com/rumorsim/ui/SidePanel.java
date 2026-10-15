package com.rumorsim.ui;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import com.rumorsim.model.Person;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import javafx.geometry.Side;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.util.List;
import java.util.function.Consumer;

/**
 * The ~320 px panel on the right of the Network tab: Search, Simulation, Fact-checking
 * and Statistics cards. The buttons call {@link SimulationController}; after every change
 * the panel re-reads the controller's state.
 */
public class SidePanel extends ScrollPane {

    private static final int MAX_K = 20;
    private static final int DEFAULT_K = 5;
    private static final int TOP_LIST_SIZE = 10;
    private static final int MAX_SUGGESTIONS = 8;

    private final SimulationController simulation;
    private final NetworkService network;
    private final NetworkView networkView;
    private final Consumer<String> status;

    private final Label sourceLabel = Ui.caption("");
    private final Slider kSlider;
    private final Label kValue = new Label();
    private final Button topKButton = Ui.button("", Feather.SHIELD);
    private final ToggleSwitch showGroupsSwitch = new ToggleSwitch("Show groups");
    private final VBox influencerList = new VBox();
    private final int[] topInfluencers;
    private final Label reachedValue = statValue(true);
    private final Label hopsValue = statValue(false);
    private final Label groupsValue = statValue(false);
    private final Label largestValue = statValue(true);
    private final ResultCard resultCard = new ResultCard();

    public SidePanel(SimulationController simulation, FactCheckService factCheckService,
                     NetworkView networkView, Consumer<String> status) {
        this.simulation = simulation;
        this.network = simulation.network();
        this.networkView = networkView;
        this.status = status;
        int people = network.graph().personCount();
        // The demo network has only 12 people, so K and the influencer list are kept to half of it.
        int maxK = Math.min(MAX_K, people / 2);
        this.kSlider = new Slider(1, maxK, Math.min(DEFAULT_K, maxK / 2));
        this.topInfluencers = factCheckService.topInfluencers(Math.min(TOP_LIST_SIZE, people / 2));

        VBox cards = new VBox(searchCard(), simulationCard(), factCheckCard(), statisticsCard());
        cards.getStyleClass().add("side-panel");
        setContent(cards);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        getStyleClass().add("side-scroll");

        simulation.setOnChange(this::refresh);
        refresh();
    }

    // ------------------------------------------------------------------ cards

    private Region searchCard() {
        TextField searchField = new TextField();
        searchField.setPromptText("Type a name, e.g. Priya");
        ContextMenu suggestions = new ContextMenu();

        searchField.textProperty().addListener((obs, oldText, newText) -> {
            suggestions.getItems().clear();
            List<Person> matches = network.suggestions(newText, MAX_SUGGESTIONS);
            if (matches.isEmpty() || !searchField.isFocused()) {
                suggestions.hide();
                return;
            }
            for (Person person : matches) {
                Label itemLabel = new Label(person.name() + "  ·  " + network.graph().degree(person.id()) + " friends");
                CustomMenuItem item = new CustomMenuItem(itemLabel, true);
                item.setOnAction(event -> {
                    searchField.setText(person.name());
                    suggestions.hide();
                    findByName(person.name());
                });
                suggestions.getItems().add(item);
            }
            if (!suggestions.isShowing()) {
                suggestions.show(searchField, Side.BOTTOM, 0, 0);
            }
        });
        searchField.setOnAction(event -> {
            suggestions.hide();
            findByName(searchField.getText());
        });

        return Ui.card("Search", Feather.SEARCH, searchField);
    }

    private Region simulationCard() {
        Button spreadButton = Ui.button("Spread", Feather.PLAY);
        spreadButton.getStyleClass().add(Styles.ACCENT);
        spreadButton.setOnAction(event -> simulation.startSpread());
        Button stepButton = Ui.button("Step", Feather.SKIP_FORWARD);
        stepButton.setOnAction(event -> simulation.step());
        Button resetButton = Ui.button("Reset", Feather.ROTATE_CCW);
        resetButton.setOnAction(event -> {
            simulation.resetSpread();
            status.accept("Spread cleared. Press Spread to run it again.");
        });

        HBox secondRow = new HBox(stepButton, resetButton);
        secondRow.getStyleClass().add("button-row");
        HBox.setHgrow(stepButton, Priority.ALWAYS);
        HBox.setHgrow(resetButton, Priority.ALWAYS);
        VBox body = new VBox(sourceLabel, spreadButton, secondRow);
        body.getStyleClass().add("card-body-box");
        return Ui.card("Simulation", Feather.ACTIVITY, body);
    }

    private Region factCheckCard() {
        kSlider.setMajorTickUnit(1);
        kSlider.setMinorTickCount(0);
        kSlider.setSnapToTicks(true);
        kSlider.setBlockIncrement(1);
        kSlider.valueProperty().addListener((obs, oldValue, newValue) -> updateKLabels());
        kSlider.setOnMouseReleased(event -> status.accept("K = " + k() + ": the next fact-check will cover "
                + k() + " people."));
        kValue.getStyleClass().add("k-value");
        HBox.setHgrow(kSlider, Priority.ALWAYS);
        HBox kRow = new HBox(new Label("K"), kSlider, kValue);
        kRow.getStyleClass().add("button-row");

        topKButton.getStyleClass().add(Styles.ACCENT);
        topKButton.setOnAction(event -> simulation.factCheckTopK(k()));
        Button randomButton = Ui.button("K random", Feather.SHUFFLE);
        randomButton.setOnAction(event -> simulation.factCheckRandom(k()));
        Button clearButton = Ui.button("Clear", Feather.X);
        clearButton.setOnAction(event -> simulation.clearFactChecks());
        HBox.setHgrow(randomButton, Priority.ALWAYS);
        HBox.setHgrow(clearButton, Priority.ALWAYS);
        HBox secondRow = new HBox(randomButton, clearButton);
        secondRow.getStyleClass().add("button-row");

        showGroupsSwitch.selectedProperty().addListener((obs, wasOn, isOn) -> simulation.setShowGroups(isOn));

        influencerList.getStyleClass().add("influencer-list");
        updateKLabels();

        VBox body = new VBox(kRow, topKButton, secondRow, showGroupsSwitch,
                Ui.caption("Top " + topInfluencers.length + " influencers (MaxHeap)"), influencerList);
        body.getStyleClass().add("card-body-box");
        return Ui.card("Fact-checking", Feather.SHIELD, body);
    }

    private Region statisticsCard() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("stats-grid");
        grid.add(stat(reachedValue, "people reached"), 0, 0);
        grid.add(stat(hopsValue, "hops"), 1, 0);
        grid.add(stat(groupsValue, "groups"), 0, 1);
        grid.add(stat(largestValue, "largest group (worst case)"), 1, 1);
        VBox body = new VBox(grid, resultCard);
        body.getStyleClass().add("card-body-box");
        return Ui.card("Statistics", Feather.BAR_CHART_2, body);
    }

    private static VBox stat(Label value, String caption) {
        Label captionLabel = Ui.caption(caption);
        captionLabel.setWrapText(true);
        return new VBox(value, captionLabel);
    }

    private static Label statValue(boolean accent) {
        Label label = new Label("–");
        label.getStyleClass().add("stat-value");
        if (accent) {
            label.getStyleClass().add("accent");
        }
        return label;
    }

    // ------------------------------------------------------------------ actions

    /** Exact name lookup through the CustomHashMap, then centre the view on that person. */
    private void findByName(String name) {
        int id = network.findIdByName(name);
        if (id < 0) {
            status.accept("Nobody called \"" + name.trim() + "\" in this network.");
            return;
        }
        Person person = network.person(id);
        networkView.focusOn(id);
        status.accept("Found " + person.name() + " with the hash map: " + network.graph().degree(id)
                + " friends, circle " + (person.community() + 1) + ". Click them to start the rumour there.");
    }

    private int k() {
        return (int) Math.round(kSlider.getValue());
    }

    private void updateKLabels() {
        kValue.setText(String.valueOf(k()));
        topKButton.setText("Fact-check top " + k());
    }

    // ------------------------------------------------------------------ refresh from the controller

    private void refresh() {
        int source = simulation.source();
        sourceLabel.setText(source < 0 ? "Click a person to choose the source."
                : "Source: " + network.person(source).name() + " (" + network.graph().degree(source) + " friends)");

        int reached = simulation.reachedSoFar();
        reachedValue.setText(reached < 0 ? "–" : String.valueOf(reached));
        int hop = simulation.shownHop();
        hopsValue.setText(hop < 0 ? "–" : String.valueOf(hop));
        groupsValue.setText(String.valueOf(simulation.groups().componentCount()));
        largestValue.setText(String.valueOf(simulation.groups().largestComponentSize()));

        if (showGroupsSwitch.isSelected() != simulation.showingGroups()) {
            showGroupsSwitch.setSelected(simulation.showingGroups());
        }
        refreshInfluencerList();
        resultCard.show(simulation.result());
    }

    private void refreshInfluencerList() {
        influencerList.getChildren().clear();
        for (int rank = 0; rank < topInfluencers.length; rank++) {
            int person = topInfluencers[rank];
            Label rankLabel = new Label(String.valueOf(rank + 1));
            rankLabel.getStyleClass().add("influencer-rank");
            Label nameLabel = new Label(network.person(person).name());
            nameLabel.getStyleClass().add("influencer-name");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label countLabel = new Label(network.graph().degree(person) + " friends");
            countLabel.getStyleClass().add("influencer-count");
            HBox row = new HBox(rankLabel, nameLabel, spacer, countLabel);
            row.getStyleClass().add("influencer-row");
            if (simulation.isBlocked(person)) {
                row.getStyleClass().add("fact-checked");
            }
            influencerList.getChildren().add(row);
        }
    }
}
