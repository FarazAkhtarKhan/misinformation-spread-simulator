package com.rumorsim.ui;

import atlantafx.base.theme.PrimerDark;
import com.rumorsim.dao.SimulationDao;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import com.rumorsim.service.SpreadService;
import com.rumorsim.util.NetworkGenerator;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.sql.SQLException;

/** Builds the main window: the tabs and the status bar at the bottom. */
public class RumorSimApp extends Application {

    private static final double WINDOW_WIDTH = 1360;
    private static final double WINDOW_HEIGHT = 860;
    private static final double SCREEN_SHARE = 0.92;

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());

        NetworkService network;
        try {
            network = NetworkService.loadFromDatabase();
        } catch (SQLException e) {
            showError("Could not open the database rumorsim.db", e);
            Platform.exit();
            return;
        }
        NetworkService demoNetwork = demoNetwork();

        Label statusText = new Label();
        HBox statusBar = new HBox(new FontIcon(Feather.RADIO), statusText);
        statusBar.getStyleClass().add("status-bar");

        NetworkScreen networkScreen = new NetworkScreen(demoNetwork, network, statusText::setText);
        statusText.setText(networkScreen.description() + " Click a person to choose who starts the rumour, "
                + "or press Guided demo.");
        SpreadService historyService = new SpreadService(network.graph(), new SimulationDao(), "full");

        TabPane tabs = new TabPane(
                tab("Network", Feather.SHARE_2, networkScreen),
                new ResultsTab(new FactCheckService(network.graph()), statusText::setText),
                new EfficiencyTab(statusText::setText),
                new HistoryTab(demoNetwork, network, historyService),
                new HowItWorksTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) ->
                statusText.setText(tabHint(newTab.getText())));

        BorderPane root = new BorderPane(tabs);
        root.setBottom(statusBar);

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        Scene scene = new Scene(root,
                Math.min(WINDOW_WIDTH, screen.getWidth() * SCREEN_SHARE),
                Math.min(WINDOW_HEIGHT, screen.getHeight() * SCREEN_SHARE));
        scene.getStylesheets().add(getClass().getResource("styles.css").toExternalForm());
        stage.setTitle("Misinformation Spread Simulator");
        stage.setScene(scene);
        stage.show();
    }

    /** The 12-person demo network is built in memory (it is not stored in the people table). */
    private static NetworkService demoNetwork() {
        NetworkGenerator.Network demo = NetworkGenerator.generateDemo();
        return new NetworkService(demo.people(), demo.friendships());
    }

    /** One line of narration when a tab is opened. */
    private static String tabHint(String tabTitle) {
        return switch (tabTitle) {
            case "Results" -> "Results: press Compare to fact-check K = 0 to 20 influencers vs random people "
                    + "on the full network.";
            case "Efficiency" -> "Efficiency: press Run benchmark to time the data structures on networks of up to "
                    + "10,000 people.";
            case "History" -> "History: every Spread is saved in SQLite. Newest first.";
            case "How It Works" -> "How It Works: one card per data structure, and where the app uses it.";
            default -> "Network: click a person to choose the source, or press Guided demo.";
        };
    }

    private static Tab tab(String title, Feather icon, javafx.scene.Node content) {
        Tab tab = new Tab(title, content);
        tab.setGraphic(new FontIcon(icon));
        return tab;
    }

    /** The only pop-up in the app: shown when something goes wrong. */
    static void showError(String message, Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message + "\n\n" + e.getMessage());
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
