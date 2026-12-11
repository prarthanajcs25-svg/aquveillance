package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Permission;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.Session;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class DashboardView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    public DashboardView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Dashboard"; }
    @Override public String getSection() { return "OVERVIEW"; }
    @Override public Permission getPermission() { return Permission.VIEW_DASHBOARD; }

    @Override
    public String getSubtitle() {
        String first = Session.getUser().getFullName().split("\\s+")[0];
        return "Welcome back, " + first + ". Here is how Bengaluru's lakes are doing.";
    }

    @Override
    public Node build() throws AquveillanceException {
        List<LakeStatus> statuses = ctx.analytics.getLakeStatuses();
        Map<QualityGrade, Integer> distribution = ctx.analytics.gradeDistribution(statuses);
        double average = ctx.analytics.averageWqi(statuses);
        int openIncidents = ctx.incidents.countOpen();
        boolean anyMonitored = !ctx.analytics.monitoredOnly(statuses).isEmpty();

        HBox cards = new HBox(14,
                UiUtil.card("Water bodies", String.valueOf(statuses.size()), "#1565c0"),
                UiUtil.card("Average WQI", anyMonitored ? String.format("%.1f", average) : "-",
                        anyMonitored ? QualityGrade.fromWqi(average).getColorHex() : "#78909c"),
                UiUtil.card("Critical lakes", String.valueOf(distribution.get(QualityGrade.CRITICAL)), "#c62828"),
                UiUtil.card("Open incidents", String.valueOf(openIncidents), "#ef6c00"));

        BarChart<String, Number> chart = new BarChart<>(new CategoryAxis(), new NumberAxis());
        chart.setTitle("Latest WQI by lake (lower is cleaner)");
        chart.setLegendVisible(false);
        chart.setAnimated(false);
        chart.setPrefHeight(320);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (LakeStatus s : ctx.analytics.monitoredOnly(statuses)) {
            XYChart.Data<String, Number> d = new XYChart.Data<>(s.getLake().getName(), s.getWqi());
            String color = s.getGrade().getColorHex();
            d.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) node.setStyle("-fx-bar-fill: " + color + ";");
            });
            series.getData().add(d);
        }
        chart.getData().add(series);
        VBox chartPanel = new VBox(chart);
        chartPanel.getStyleClass().add("panel");
        HBox.setHgrow(chartPanel, Priority.ALWAYS);

        ListView<String> alerts = new ListView<>(FXCollections.observableArrayList(ctx.analytics.recentAlerts(statuses, 8)));
        alerts.setPlaceholder(new Label("No active alerts"));
        VBox alertPanel = new VBox(8, UiUtil.section("Active alerts"), alerts);
        alertPanel.getStyleClass().add("panel");
        alertPanel.setPrefWidth(430);
        alertPanel.setMinWidth(430);

        TableView<LakeStatus> table = new TableView<>(FXCollections.observableArrayList(statuses));
        table.setPrefHeight(300);
        table.getColumns().add(UiUtil.col("Lake", (LakeStatus s) -> s.getLake().getName(), 200));
        table.getColumns().add(UiUtil.col("Zone", (LakeStatus s) -> s.getLake().getZone(), 100));
        table.getColumns().add(UiUtil.col("Type", (LakeStatus s) -> s.getLake().getBodyType(), 80));
        table.getColumns().add(UiUtil.col("Area (acres)", (LakeStatus s) -> s.getLake().getAreaAcres(), 110));
        table.getColumns().add(UiUtil.col("WQI", (LakeStatus s) -> s.isMonitored() ? String.format("%.1f", s.getWqi()) : null, 80));
        table.getColumns().add(UiUtil.badgeColumn("Grade",
                (LakeStatus s) -> s.isMonitored() ? s.getGrade().getLabel() : "Not monitored",
                (LakeStatus s) -> UiUtil.gradeColor(s.getGrade()), 140));
        table.getColumns().add(UiUtil.col("Last reading",
                (LakeStatus s) -> s.isMonitored() ? s.getLastReading().format(TIME) : null, 150));
        VBox tablePanel = new VBox(8, UiUtil.section("Lake ranking (worst first)"), table);
        tablePanel.getStyleClass().add("panel");

        VBox page = new VBox(16, cards, new HBox(16, chartPanel, alertPanel), tablePanel);
        page.setPadding(new Insets(24));
        return page;
    }
}
