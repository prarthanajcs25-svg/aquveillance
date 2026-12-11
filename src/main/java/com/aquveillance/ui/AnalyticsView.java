package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Parameter;
import com.aquveillance.model.Permission;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.service.AppContext;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsView extends BaseView {
    public AnalyticsView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Analytics"; }
    @Override public String getSubtitle() { return "Trends, comparisons and compliance across all lakes"; }
    @Override public String getSection() { return "OVERVIEW"; }
    @Override public Permission getPermission() { return Permission.VIEW_ANALYTICS; }

    @Override
    public Node build() throws AquveillanceException {
        List<LakeStatus> statuses = ctx.analytics.getLakeStatuses();
        List<LakeStatus> monitored = ctx.analytics.monitoredOnly(statuses);
        Map<QualityGrade, Integer> distribution = ctx.analytics.gradeDistribution(statuses);

        long good = monitored.stream().filter(s -> s.getGrade().ordinal() <= QualityGrade.GOOD.ordinal()).count();
        HBox cards = new HBox(14,
                UiUtil.card("Lakes ranked", String.valueOf(monitored.size()), "#1565c0"),
                UiUtil.card("Readings stored", String.valueOf(ctx.readings.count()), "#0b78b5"),
                UiUtil.card("Good or better", monitored.isEmpty() ? "-" : Math.round(100.0 * good / monitored.size()) + "%", "#2e8b57"),
                UiUtil.card("Needs action", String.valueOf(monitored.size() - good), "#c62828"));

        // ---- grade distribution (pie) ----
        PieChart pie = new PieChart();
        pie.setTitle("Lakes by quality grade");
        pie.setLegendVisible(true);
        pie.setAnimated(false);
        pie.setLabelsVisible(false);
        for (QualityGrade g : QualityGrade.values()) {
            int n = distribution.get(g);
            if (n > 0) pie.getData().add(new PieChart.Data(g.getLabel() + " (" + n + ")", n));
        }
        java.util.List<String> sliceColors = new java.util.ArrayList<>();
        for (PieChart.Data d : pie.getData()) {
            for (QualityGrade g : QualityGrade.values()) {
                if (d.getName().startsWith(g.getLabel() + " (")) sliceColors.add(g.getColorHex());
            }
        }
        for (int k = 0; k < pie.getData().size(); k++) {
            String color = sliceColors.get(k);
            PieChart.Data d = pie.getData().get(k);
            if (d.getNode() != null) d.getNode().setStyle("-fx-pie-color: " + color + ";");
            d.nodeProperty().addListener((obs, o, node) -> { if (node != null) node.setStyle("-fx-pie-color: " + color + ";"); });
        }
        // legend swatches are created later, so colour them after the first layout pass
        javafx.animation.PauseTransition legendDelay = new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));
        legendDelay.setOnFinished(ev -> {
            int idx = 0;
            for (Node swatch : pie.lookupAll(".chart-legend-item-symbol")) {
                if (idx < sliceColors.size()) swatch.setStyle("-fx-background-color: " + sliceColors.get(idx++) + ";");
            }
        });
        legendDelay.play();
        pie.setPrefHeight(300);
        VBox piePanel = panel(pie);

        // ---- monthly trend ----
        LineChart<String, Number> trend = new LineChart<>(new CategoryAxis(), new NumberAxis());
        trend.setTitle("Average WQI by month");
        trend.setLegendVisible(false);
        trend.setAnimated(false);
        trend.setPrefHeight(300);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        for (Map.Entry<String, Double> e : ctx.readings.monthlyAverageWqi().entrySet()) {
            series.getData().add(new XYChart.Data<>(e.getKey(), Math.round(e.getValue() * 10) / 10.0));
        }
        trend.getData().add(series);
        VBox trendPanel = panel(trend);
        HBox.setHgrow(trendPanel, Priority.ALWAYS);

        // ---- zone comparison ----
        BarChart<String, Number> zones = new BarChart<>(new CategoryAxis(), new NumberAxis());
        zones.setTitle("Average WQI by zone");
        zones.setLegendVisible(false);
        zones.setAnimated(false);
        zones.setPrefHeight(300);
        XYChart.Series<String, Number> zoneSeries = new XYChart.Series<>();
        for (Map.Entry<String, Double> e : ctx.readings.averageWqiByZone().entrySet()) {
            XYChart.Data<String, Number> d = new XYChart.Data<>(e.getKey(), Math.round(e.getValue() * 10) / 10.0);
            String color = QualityGrade.fromWqi(e.getValue()).getColorHex();
            d.nodeProperty().addListener((obs, o, node) -> { if (node != null) node.setStyle("-fx-bar-fill: " + color + ";"); });
            zoneSeries.getData().add(d);
        }
        zones.getData().add(zoneSeries);
        VBox zonePanel = panel(zones);
        HBox.setHgrow(zonePanel, Priority.ALWAYS);

        // ---- parameter compliance: how many lakes are inside the limit for each parameter ----
        Map<String, Integer> within = new LinkedHashMap<>();
        for (LakeStatus s : monitored) {
            for (Parameter p : s.getLatest().toParameters()) {
                within.merge(p.getName(), p.isWithinLimit() ? 1 : 0, Integer::sum);
            }
        }
        BarChart<String, Number> compliance = new BarChart<>(new CategoryAxis(), new NumberAxis(0, 100, 20));
        compliance.setTitle("Lakes within the limit, by parameter (%)");
        compliance.setLegendVisible(false);
        compliance.setAnimated(false);
        compliance.setPrefHeight(300);
        XYChart.Series<String, Number> cs = new XYChart.Series<>();
        for (Map.Entry<String, Integer> e : within.entrySet()) {
            cs.getData().add(new XYChart.Data<>(e.getKey(), Math.round(100.0 * e.getValue() / Math.max(1, monitored.size()))));
        }
        compliance.getData().add(cs);
        VBox compliancePanel = panel(compliance);
        HBox.setHgrow(compliancePanel, Priority.ALWAYS);

        VBox page = new VBox(16, cards, new HBox(16, piePanel, trendPanel), new HBox(16, zonePanel, compliancePanel));
        page.setPadding(new Insets(24));
        return page;
    }

    private VBox panel(Node chart) {
        VBox box = new VBox(chart);
        box.getStyleClass().add("panel");
        return box;
    }
}
