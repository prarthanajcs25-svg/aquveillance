package com.aquveillance.ui;

import com.aquveillance.exceptions.InvalidReadingException;
import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Reading;
import com.aquveillance.model.Station;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.ReportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReadingsView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm");

    public ReadingsView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Water Readings"; }
    @Override public String getSubtitle() { return "Record measurements and get an instant Water Quality Index"; }
    @Override public String getSection() { return "MONITORING"; }
    @Override public Permission getPermission() { return Permission.ADD_READING; }

    @Override
    public Node build() throws AquveillanceException {
        ObservableList<Reading> recent = FXCollections.observableArrayList(ctx.readings.findRecent(200));

        ComboBox<Station> stationBox = new ComboBox<>(FXCollections.observableArrayList(ctx.stations.findAll()));
        stationBox.setPromptText("Choose station");
        stationBox.setPrefWidth(300);
        TextField ph = field("6.5 - 8.5");
        TextField dO = field("at least 5 mg/L");
        TextField bod = field("at most 3 mg/L");
        TextField turb = field("at most 10 NTU");
        TextField tds = field("at most 500 mg/L");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        String[] labels = {"pH", "Dissolved oxygen (mg/L)", "BOD (mg/L)", "Turbidity (NTU)", "TDS (mg/L)"};
        TextField[] fields = {ph, dO, bod, turb, tds};
        for (int i = 0; i < labels.length; i++) {
            grid.add(new Label(labels[i]), 0, i);
            fields[i].setPrefWidth(190);
            grid.add(fields[i], 1, i);
        }

        Label wqiLabel = new Label("WQI: -");
        wqiLabel.getStyleClass().add("card-value");
        TextArea details = new TextArea();
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(13);
        details.setPromptText("Alerts and recommended actions appear here after you save a reading.");

        // ---- trend chart ----
        LineChart<String, Number> trend = new LineChart<>(new CategoryAxis(), new NumberAxis());
        trend.setLegendVisible(false);
        trend.setAnimated(false);
        trend.setCreateSymbols(true);
        trend.setPrefHeight(260);
        trend.setTitle("WQI trend - choose a station");

        Runnable refreshTrend = () -> {
            Station st = stationBox.getValue();
            if (st == null) return;
            try {
                Map<String, double[]> buckets = new LinkedHashMap<>();   // label -> {sum, count}
                for (Reading r : ctx.readings.findByLake(st.getLakeId(), 60)) {
                    buckets.merge(r.getRecordedAt().format(TIME), new double[]{r.getWqi(), 1},
                            (a, b) -> new double[]{a[0] + b[0], a[1] + b[1]});
                }
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                for (Map.Entry<String, double[]> e : buckets.entrySet()) {
                    series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue()[0] / e.getValue()[1]));
                }
                trend.getData().setAll(series);
                trend.setTitle("WQI trend - " + st.getLakeName());
            } catch (AquveillanceException e) {
                UiUtil.error(e.getMessage());
            }
        };
        stationBox.setOnAction(e -> refreshTrend.run());

        Button save = new Button("Save reading");
        save.getStyleClass().add("primary-button");
        save.setOnAction(UiUtil.safe(Permission.ADD_READING, () -> {
            Station st = stationBox.getValue();
            if (st == null) { UiUtil.error("Choose a station first."); return; }
            Reading r = ctx.readingService.addReading(st.getId(), number(ph, "pH"), number(dO, "Dissolved oxygen"),
                    number(bod, "BOD"), number(turb, "Turbidity"), number(tds, "TDS"));
            ctx.audit.log("ADD_READING", st + ": WQI " + String.format("%.1f", r.getWqi()) + " (" + r.getGrade() + ")");
            wqiLabel.setText(String.format("WQI: %.1f  (%s)", r.getWqi(), r.getGrade()));
            wqiLabel.setStyle("-fx-text-fill: " + UiUtil.gradeColor(r.getGrade()) + ";");
            StringBuilder sb = new StringBuilder();
            sb.append(r.hasAlerts() ? "ALERTS\n" : "No parameter is over its limit.\n");
            for (String a : r.getAlerts()) sb.append(" - ").append(a).append('\n');
            sb.append("\nRECOMMENDED ACTIONS\n");
            for (String advice : ctx.recommendations.recommend(r)) sb.append(" - ").append(advice).append('\n');
            details.setText(sb.toString());
            recent.setAll(ctx.readings.findRecent(200));
            refreshTrend.run();
        }));

        Button importCsv = new Button("Import CSV");
        importCsv.setOnAction(UiUtil.safe(Permission.ADD_READING, () -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choose a readings CSV (station_id,ph,do,bod,turbidity,tds)");
            File file = chooser.showOpenDialog(null);
            if (file == null) return;
            ReportService.ImportResult result = ctx.reports.importReadings(file, ctx.readingService);
            StringBuilder msg = new StringBuilder("Imported " + result.imported + " reading(s).");
            List<String> errors = result.errors;
            for (int i = 0; i < Math.min(5, errors.size()); i++) msg.append('\n').append(errors.get(i));
            if (errors.size() > 5) msg.append("\n... and ").append(errors.size() - 5).append(" more problem line(s).");
            ctx.audit.log("IMPORT_READINGS", result.imported + " imported from " + file.getName());
            UiUtil.info(msg.toString());
            recent.setAll(ctx.readings.findRecent(200));
            refreshTrend.run();
        }));

        VBox form = new VBox(10, UiUtil.section("New reading"), stationBox, grid, new HBox(8, save, importCsv),
                wqiLabel, details);
        form.getStyleClass().add("panel");
        form.setMinWidth(400);
        form.setPrefWidth(400);

        FilteredList<Reading> shown = new FilteredList<>(recent, r -> true);
        ObservableList<String> lakeNames = FXCollections.observableArrayList("All lakes");
        for (com.aquveillance.model.WaterBody w : ctx.lakes.findAll()) lakeNames.add(w.getName());
        ComboBox<String> lakeFilter = new ComboBox<>(lakeNames);
        lakeFilter.setValue("All lakes");
        lakeFilter.setOnAction(e -> shown.setPredicate(r ->
                "All lakes".equals(lakeFilter.getValue()) || r.getLakeName().equals(lakeFilter.getValue())));

        TableView<Reading> table = new TableView<>(shown);
        table.getColumns().add(UiUtil.col("Time", (Reading r) -> r.getRecordedAt().format(TIME), 100));
        table.getColumns().add(UiUtil.col("Lake", (Reading r) -> r.getLakeName(), 130));
        table.getColumns().add(UiUtil.col("Station", (Reading r) -> r.getStationName(), 110));
        table.getColumns().add(UiUtil.col("pH", (Reading r) -> r.getPh(), 55));
        table.getColumns().add(UiUtil.col("DO", (Reading r) -> r.getDissolvedOxygen(), 55));
        table.getColumns().add(UiUtil.col("BOD", (Reading r) -> r.getBod(), 60));
        table.getColumns().add(UiUtil.col("Turb.", (Reading r) -> r.getTurbidity(), 60));
        table.getColumns().add(UiUtil.col("TDS", (Reading r) -> r.getTds(), 65));
        table.getColumns().add(UiUtil.col("WQI", (Reading r) -> r.getWqi(), 65));
        table.getColumns().add(UiUtil.col("Grade", (Reading r) -> r.getGrade(), 85));
        table.setPrefHeight(300);

        VBox right = new VBox(12, trend, new HBox(12, UiUtil.section("Recent readings"), lakeFilter), table);
        right.getStyleClass().add("panel");
        HBox.setHgrow(right, Priority.ALWAYS);

        VBox page = new VBox(16, new HBox(16, form, right));
        page.setPadding(new Insets(24));
        return page;
    }

    private static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    private static double number(TextField f, String name) throws InvalidReadingException {
        try {
            return Double.parseDouble(f.getText().trim());
        } catch (NumberFormatException e) {
            throw new InvalidReadingException(name + " must be a number.", e);
        }
    }
}
