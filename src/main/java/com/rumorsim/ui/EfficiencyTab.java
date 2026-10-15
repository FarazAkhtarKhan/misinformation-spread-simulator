package com.rumorsim.ui;

import atlantafx.base.theme.Styles;
import com.rumorsim.service.BenchmarkService;
import com.rumorsim.service.BenchmarkService.BenchmarkRow;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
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

/** Tab 3: measured running times compared with the theoretical complexity. */
public class EfficiencyTab extends Tab {

    private static final double TABLE_HEIGHT = 300;

    private final BenchmarkService benchmarkService = new BenchmarkService();
    private final Consumer<String> status;
    private final XYChart.Series<Number, Number> unionFindSeries = series("Union-Find  O(E·α(n))");
    private final XYChart.Series<Number, Number> bfsAllSeries = series("BFS from every person  O(n·(V+E))");
    private final XYChart.Series<Number, Number> heapSeries = series("buildHeap + 20 extractMax  O(n + K log n)");
    private final XYChart.Series<Number, Number> sortSeries = series("Full sort  O(n log n)");
    private final TableView<BenchmarkRow> table = new TableView<>();
    private final Button runButton = Ui.button("Run benchmark", Feather.ZAP);
    private final ProgressBar progress = new ProgressBar(0);

    public EfficiencyTab(Consumer<String> status) {
        super("Efficiency");
        setGraphic(new FontIcon(Feather.CPU));
        this.status = status;

        Label title = new Label("Running time on bigger networks (500 to 10,000 people)");
        title.getStyleClass().add(Styles.TITLE_4);
        Label explanation = Ui.caption("Both methods in each chart give the same answer; only the time differs. "
                + "Times are averages in milliseconds after a warm-up run.");
        explanation.setWrapText(true);
        runButton.getStyleClass().add(Styles.ACCENT);
        runButton.setMaxWidth(Region.USE_PREF_SIZE);
        runButton.setOnAction(event -> runBenchmark());
        progress.setVisible(false);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(new VBox(title, explanation), spacer, progress, runButton);
        header.getStyleClass().add("button-row");

        LineChart<Number, Number> reachChart = chart("Worst-case reach", unionFindSeries, bfsAllSeries);
        LineChart<Number, Number> topKChart = chart("Top-20 influencers", heapSeries, sortSeries);
        HBox charts = new HBox(reachChart, topKChart);
        charts.getStyleClass().add("button-row");
        HBox.setHgrow(reachChart, Priority.ALWAYS);
        HBox.setHgrow(topKChart, Priority.ALWAYS);
        VBox.setVgrow(charts, Priority.ALWAYS);

        table.getColumns().add(column("People", BenchmarkRow::people));
        table.getColumns().add(column("Friendships", BenchmarkRow::friendships));
        table.getColumns().add(column("BFS all (ms)\nO(n·(V+E))", row -> format(row.bfsAllMs())));
        table.getColumns().add(column("Union-Find (ms)\nO(E·α(n))", row -> format(row.unionFindMs())));
        table.getColumns().add(column("Full sort (ms)\nO(n log n)", row -> format(row.sortMs())));
        table.getColumns().add(column("Heap top-20 (ms)\nO(n + K log n)", row -> format(row.heapMs())));
        table.getColumns().add(column("Same answer", row -> row.sameAnswer() ? "yes" : "NO"));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(Ui.caption("Press Run benchmark (takes about half a minute)."));
        table.setPrefHeight(TABLE_HEIGHT);
        table.setMinHeight(TABLE_HEIGHT);

        VBox content = new VBox(header, charts, table);
        content.getStyleClass().add("tab-content");
        setContent(content);
    }

    /** Measures every network size in a background Task, adding each row as soon as it is ready. */
    private void runBenchmark() {
        runButton.setDisable(true);
        progress.setVisible(true);
        for (XYChart.Series<Number, Number> series : List.of(unionFindSeries, bfsAllSeries, heapSeries, sortSeries)) {
            series.getData().clear();
        }
        table.getItems().clear();

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                int[] sizes = BenchmarkService.SIZES;
                for (int i = 0; i < sizes.length; i++) {
                    int size = sizes[i];
                    updateProgress(i, sizes.length);
                    Platform.runLater(() -> status.accept(String.format("Benchmark: measuring %,d people...", size)));
                    BenchmarkRow row = benchmarkService.measure(size);
                    Platform.runLater(() -> addRow(row));
                }
                updateProgress(sizes.length, sizes.length);
                return null;
            }
        };
        progress.progressProperty().bind(task.progressProperty());
        task.setOnSucceeded(event -> {
            finish();
            status.accept("Benchmark done. Union-Find and the heap stay fast as the network grows; "
                    + "BFS-from-everyone grows roughly with n².");
        });
        task.setOnFailed(event -> {
            finish();
            RumorSimApp.showError("The benchmark failed", (Exception) task.getException());
        });
        Thread thread = new Thread(task, "benchmark");
        thread.setDaemon(true);
        thread.start();
    }

    private void finish() {
        progress.progressProperty().unbind();
        progress.setVisible(false);
        runButton.setDisable(false);
    }

    private void addRow(BenchmarkRow row) {
        unionFindSeries.getData().add(new XYChart.Data<>(row.people(), row.unionFindMs()));
        bfsAllSeries.getData().add(new XYChart.Data<>(row.people(), row.bfsAllMs()));
        heapSeries.getData().add(new XYChart.Data<>(row.people(), row.heapMs()));
        sortSeries.getData().add(new XYChart.Data<>(row.people(), row.sortMs()));
        table.getItems().add(row);
    }

    private static LineChart<Number, Number> chart(String title, XYChart.Series<Number, Number> fast,
                                                   XYChart.Series<Number, Number> slow) {
        NumberAxis peopleAxis = new NumberAxis();
        peopleAxis.setLabel("People in the network");
        NumberAxis timeAxis = new NumberAxis();
        timeAxis.setLabel("Time (ms)");
        LineChart<Number, Number> chart = new LineChart<>(peopleAxis, timeAxis);
        chart.setTitle(title);
        chart.setAnimated(false);
        chart.getData().add(fast);
        chart.getData().add(slow);
        return chart;
    }

    private static XYChart.Series<Number, Number> series(String name) {
        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName(name);
        return series;
    }

    private static String format(double milliseconds) {
        return milliseconds >= 10 ? String.format("%,.0f", milliseconds) : String.format("%.3f", milliseconds);
    }

    private static <T> TableColumn<BenchmarkRow, T> column(String title, Function<BenchmarkRow, T> value) {
        TableColumn<BenchmarkRow, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        column.setSortable(false);
        return column;
    }
}
