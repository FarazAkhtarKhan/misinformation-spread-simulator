package com.rumorsim.ui;

import atlantafx.base.controls.Card;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.javafx.FontIcon;

/** Small helpers so every card and button is built the same way. Looks come from styles.css. */
final class Ui {

    /** Outer gap used where CSS cannot set a margin (StackPane overlays). Same as the CSS 16 px. */
    static final double GAP = 16;

    private Ui() {
    }

    /** A card with an icon + title header and the given body. */
    static Card card(String title, Ikon icon, Node body) {
        Label header = new Label(title, new FontIcon(icon));
        header.getStyleClass().add("card-title");
        Card card = new Card();
        card.setHeader(header);
        card.setBody(body);
        return card;
    }

    /** A button with a leading icon. */
    static Button button(String text, Ikon icon) {
        Button button = new Button(text, new FontIcon(icon));
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    /** A small muted label (used under numbers and above lists). */
    static Label caption(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("caption");
        return label;
    }
}
