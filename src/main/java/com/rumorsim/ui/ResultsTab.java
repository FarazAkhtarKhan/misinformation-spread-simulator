package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import com.rumorsim.service.FactCheckService;
import com.rumorsim.service.FactCheckService.ComparisonRow;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Tab 2: worst-case reach vs K for "top-K influencers" and "K random people". */
public class ResultsTab extends Tab {

    private static final int MAX_K = 20;
    private static final int RANDOM_TRIES = 10;
    private static final long RANDOM_SEED = 99L;
    private static final double TABLE_WIDTH = 360;
    private static final int EXAMPLE_K = 10;

    private final FactCheckService factCheckService;
    private final Consumer<String> status;
    private final XYChart.Series<Number, Number> influencerSeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> randomSeries = new XYChart.Series<>();
    private final TableView<ComparisonRow> table = new TableView<>();
    private final Button compareButton = Ui.button("Compare", Feather.TRENDING_DOWN);

    public ResultsTab(FactCheckService factCheckService, Consumer<String> status) {
        super("Results");
        setGraphic(new FontIcon(Feather.TRENDING_DOWN));
        this.factCheckService = factCheckService;
        this.status = status;

        Label title = new Label("Worst-case reach vs number of people fact-checked");
        title.getStyleClass().add(Styles.TITLE_4);
        Label explanation = Ui.caption("For each K from 0 to 20: fact-check the top-K influencers (MaxHeap) "
                + "or K random people (average of 10 tries), then measure the largest Union-Find group. "
                + "Lower is better.");
        explanation.setWrapText(true);
        compareButton.getStyleClass().add(Styles.ACCENT);
        compareButton.setMaxWidth(Region.USE_PREF_SIZE);
        compareButton.setOnAction(event -> runComparison());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(new VBox(title, explanation), spacer, compareButton);
        header.getStyleClass().add("button-row");

        NumberAxis kAxis = new NumberAxis("K (people fact-checked)", 0, MAX_K, 2);
        NumberAxis reachAxis = new NumberAxis();
        reachAxis.setLabel("Worst-case reach (people)");
        LineChart<Number, Number> chart = new LineChart<>(kAxis, reachAxis);
        influencerSeries.setName("Top-K influencers");
        randomSeries.setName("K random people (avg of 10)");
        chart.getData().add(influencerSeries);
        chart.getData().add(randomSeries);
        chart.setAnimated(false);
        HBox.setHgrow(chart, Priority.ALWAYS);

        table.getColumns().add(column("K", ComparisonRow::k));
        table.getColumns().add(column("Influencers", ComparisonRow::influencerWorstCase));
        table.getColumns().add(column("Random (avg)", row -> String.format("%.1f", row.randomWorstCase())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(Ui.caption("Press Compare to run the experiment."));
        table.setPrefWidth(TABLE_WIDTH);
        table.setMinWidth(TABLE_WIDTH);

        HBox body = new HBox(chart, table);
        body.getStyleClass().add("tab-content");
        VBox.setVgrow(body, Priority.ALWAYS);
        VBox content = new VBox(header, body);
        content.getStyleClass().add("tab-content");
        setContent(content);
    }

    /** Runs the 21 x 11 Union-Find builds in a background Task, then fills the chart and table. */
    private void runComparison() {
        compareButton.setDisable(true);
        status.accept("Comparing strategies for K = 0 to " + MAX_K + "...");
        Task<List<ComparisonRow>> task = new Task<>() {
            @Override
            protected List<ComparisonRow> call() {
                return factCheckService.compareStrategies(MAX_K, RANDOM_TRIES, RANDOM_SEED);
            }
        };
        task.setOnSucceeded(event -> {
            showRows(task.getValue());
            compareButton.setDisable(false);
        });
        task.setOnFailed(event -> {
            compareButton.setDisable(false);
            RumorSimApp.showError("The comparison failed", (Exception) task.getException());
        });
        Thread thread = new Thread(task, "compare-strategies");
        thread.setDaemon(true);
        thread.start();
    }

    private void showRows(List<ComparisonRow> rows) {
        influencerSeries.getData().clear();
        randomSeries.getData().clear();
        for (ComparisonRow row : rows) {
            influencerSeries.getData().add(new XYChart.Data<>(row.k(), row.influencerWorstCase()));
            randomSeries.getData().add(new XYChart.Data<>(row.k(), row.randomWorstCase()));
        }
        table.getItems().setAll(rows);
        ComparisonRow none = rows.get(0);
        ComparisonRow example = rows.get(Math.min(EXAMPLE_K, rows.size() - 1));
        status.accept(String.format("With K = %d: influencers cut the worst case from %d to %d people; "
                        + "random people only to %.0f.", example.k(), none.influencerWorstCase(),
                example.influencerWorstCase(), example.randomWorstCase()));
    }

    private static <T> TableColumn<ComparisonRow, T> column(String title, Function<ComparisonRow, T> value) {
        TableColumn<ComparisonRow, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setSortable(false);
        return column;
    }
}
