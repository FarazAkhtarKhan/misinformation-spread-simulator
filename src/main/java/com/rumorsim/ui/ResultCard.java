package com.rumorsim.ui;

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextFlow;
import javafx.scene.text.Text;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * "Without fact-checking: X reached → With fact-checking: Y reached (−Z%)" and
 * "Worst case (any starter): W people". Hidden until there is a result to show.
 */
class ResultCard extends VBox {

    private static final String NON_BREAKING_SPACE = " ";

    private final Label withoutValue = new Label();
    private final Label withValue = new Label();
    private final Label change = new Label();
    private final Text worstValue = new Text();

    ResultCard() {
        withoutValue.getStyleClass().add("result-value");
        withValue.getStyleClass().addAll("result-value", "accent");
        change.getStyleClass().add("result-change");

        // Both captions take two lines, so the two numbers and the arrow line up.
        VBox without = new VBox(twoLines("Without\nfact-checking"), withoutValue, Ui.caption("reached"));
        VBox with = new VBox(twoLines("With\nfact-checking"), new HBox(withValue, change), Ui.caption("reached"));
        HBox.setHgrow(without, Priority.ALWAYS);
        HBox.setHgrow(with, Priority.ALWAYS);
        FontIcon arrow = new FontIcon(Feather.ARROW_RIGHT);
        arrow.getStyleClass().add("result-arrow");
        HBox numbers = new HBox(without, arrow, with);
        numbers.getStyleClass().add("result-numbers");

        Text worstLabel = new Text("Worst case (any starter): ");
        worstLabel.getStyleClass().add("result-worst-label");
        worstValue.getStyleClass().add("result-worst-value");
        TextFlow worst = new TextFlow(worstLabel, worstValue);

        getChildren().addAll(numbers, worst);
        getStyleClass().add("result-card");
        hideCard();
    }

    /** Shows the numbers, or hides the card when {@code result} is null. */
    void show(SimulationController.Result result) {
        if (result == null) {
            hideCard();
            return;
        }
        withoutValue.setText(String.valueOf(result.withoutFactCheck()));
        withValue.setText(String.valueOf(result.withFactCheck()));
        change.setText(result.changeText());
        worstValue.setText(result.worstCase() + NON_BREAKING_SPACE + "people");   // keeps "6 people" together
        setVisible(true);
        setManaged(true);
    }

    /** A caption that never shrinks below its two lines. */
    private static Label twoLines(String text) {
        Label label = Ui.caption(text);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    private void hideCard() {
        setVisible(false);
        setManaged(false);
    }
}
