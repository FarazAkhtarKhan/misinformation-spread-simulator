package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import com.rumorsim.model.SimulationResult;
import com.rumorsim.service.NetworkService;
import com.rumorsim.service.SpreadService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.sql.SQLException;
import java.util.function.Function;

/** Tab 4: every saved spread run, read from the SQLite {@code simulations} table. */
public class HistoryTab extends Tab {

    private final SpreadService spreadService;
    private final TableView<SimulationResult> table = new TableView<>();

    public HistoryTab(NetworkService demoNetwork, NetworkService fullNetwork, SpreadService spreadService) {
        super("History");
        setGraphic(new FontIcon(Feather.CLOCK));
        this.spreadService = spreadService;

        Label title = new Label("Past simulations");
        title.getStyleClass().add(Styles.TITLE_4);
        Label explanation = Ui.caption("Every Spread is saved to rumorsim.db (table simulations). Newest first.");

        table.getColumns().add(column("#", SimulationResult::id));
        table.getColumns().add(column("Time", SimulationResult::createdAt));
        table.getColumns().add(column("Network", SimulationResult::network));
        table.getColumns().add(column("Source", row -> sourceName(row, demoNetwork, fullNetwork)));
        table.getColumns().add(column("Strategy", SimulationResult::strategy));
        table.getColumns().add(column("K", SimulationResult::kBlocked));
        table.getColumns().add(column("People reached", SimulationResult::peopleReached));
        table.getColumns().add(column("Hops", SimulationResult::hops));
        table.getColumns().add(column("Largest group", SimulationResult::largestGroup));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(Ui.caption("No runs yet. Spread a rumour on the Network tab."));
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox content = new VBox(new VBox(title, explanation), table);
        content.getStyleClass().add("tab-content");
        setContent(content);

        setOnSelectionChanged(event -> {
            if (isSelected()) {
                refresh();
            }
        });
    }

    /** The source's name, looked up in the network the run was made on. */
    private static String sourceName(SimulationResult row, NetworkService demoNetwork, NetworkService fullNetwork) {
        NetworkService network = "demo".equals(row.network()) ? demoNetwork : fullNetwork;
        int id = row.sourceId();
        return id >= 0 && id < network.people().size() ? network.person(id).name() : "#" + id;
    }

    /** Reloads the table from the database. */
    private void refresh() {
        try {
            table.getItems().setAll(spreadService.history());
        } catch (SQLException e) {
            RumorSimApp.showError("Could not read the history from the database", e);
        }
    }

    private static <T> TableColumn<SimulationResult, T> column(String title, Function<SimulationResult, T> value) {
        TableColumn<SimulationResult, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return column;
    }
}
