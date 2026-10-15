package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import com.rumorsim.dao.SimulationDao;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.NetworkService;
import com.rumorsim.service.SpreadService;
import com.rumorsim.util.GraphLayout;
import com.rumorsim.util.NetworkGenerator;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;

import java.util.function.Consumer;

/**
 * The Network tab: the picture on the left, the side panel on the right, and the
 * "Demo (12) | Full (300)" switch on top of the side panel. Each network has its own
 * view, simulation state, side panel and guided demo, so switching back keeps your work.
 */
public class NetworkScreen extends BorderPane {

    private static final double DEMO_SPACING = 70;

    /** Everything that belongs to one network. */
    private static final class Workspace {
        final NetworkView view;
        final SidePanel sidePanel;
        final GuidedDemo guidedDemo;
        final String description;

        Workspace(NetworkService network, String name, boolean demo, Consumer<String> status) {
            GraphLayout layout = GraphLayout.compute(network.graph(), network.people(), network.communityCount(),
                    NetworkGenerator.DEFAULT_SEED, demo ? DEMO_SPACING : GraphLayout.DEFAULT_SPACING);
            FactCheckService factCheckService = new FactCheckService(network.graph());
            SpreadService spreadService = new SpreadService(network.graph(), new SimulationDao(), name);
            view = new NetworkView(network, layout, demo, status);
            SimulationController simulation = new SimulationController(network, spreadService, factCheckService,
                    view, status, demo);
            sidePanel = new SidePanel(simulation, factCheckService, view, status);
            guidedDemo = new GuidedDemo(simulation, factCheckService, view, status);

            Button guidedButton = Ui.button("Guided demo", Feather.COMPASS);
            guidedButton.getStyleClass().addAll(Styles.ACCENT, Styles.BUTTON_OUTLINED);
            guidedButton.setMaxWidth(Region.USE_PREF_SIZE);
            guidedButton.setOnAction(event -> guidedDemo.open());
            view.addOverlay(guidedButton, Pos.TOP_LEFT);
            view.addOverlay(guidedDemo.card(), Pos.BOTTOM_CENTER);

            description = (demo ? "Demo network: " : "Full network: ") + network.graph().personCount()
                    + " people in " + network.communityCount() + " friend circles, "
                    + network.graph().friendshipCount() + " friendships.";
        }
    }

    private final Workspace demo;
    private final Workspace full;
    private final VBox sideColumn = new VBox();
    private final Consumer<String> status;
    private Workspace current;

    public NetworkScreen(NetworkService demoNetwork, NetworkService fullNetwork, Consumer<String> status) {
        this.status = status;
        this.demo = new Workspace(demoNetwork, "demo", true, status);
        this.full = new Workspace(fullNetwork, "full", false, status);

        ToggleGroup sizes = new ToggleGroup();
        ToggleButton demoButton = new ToggleButton("Demo (" + demoNetwork.graph().personCount() + ")");
        ToggleButton fullButton = new ToggleButton("Full (" + fullNetwork.graph().personCount() + ")");
        demoButton.getStyleClass().add(Styles.LEFT_PILL);
        fullButton.getStyleClass().add(Styles.RIGHT_PILL);
        for (ToggleButton button : new ToggleButton[]{demoButton, fullButton}) {
            button.setToggleGroup(sizes);
            button.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
        }
        sizes.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                sizes.selectToggle(oldToggle);   // one of the two is always selected
            } else {
                show(newToggle == demoButton ? demo : full);
            }
        });
        HBox switchRow = new HBox(demoButton, fullButton);
        switchRow.getStyleClass().add("network-switch");

        sideColumn.getStyleClass().add("side-column");
        sideColumn.getChildren().add(switchRow);
        setRight(sideColumn);
        sizes.selectToggle(demoButton);
    }

    /** One line describing the network that is showing (for the first status message). */
    public String description() {
        return current.description;
    }

    private void show(Workspace workspace) {
        if (current != null) {
            current.guidedDemo.close();
        }
        boolean switching = current != null;
        current = workspace;
        setCenter(workspace.view);
        if (sideColumn.getChildren().size() > 1) {
            sideColumn.getChildren().remove(1);
        }
        VBox.setVgrow(workspace.sidePanel, Priority.ALWAYS);
        sideColumn.getChildren().add(workspace.sidePanel);
        if (switching) {
            status.accept("Switched to the " + workspace.description.substring(0, 1).toLowerCase()
                    + workspace.description.substring(1) + " Press Guided demo for a walk-through.");
        }
    }
}
