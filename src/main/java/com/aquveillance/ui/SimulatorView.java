package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Station;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.ReadingGenerator;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Starts one sensor thread per station; every thread saves readings through JDBC. */
public class SimulatorView extends BaseView {
    public SimulatorView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Sensor Simulator"; }
    @Override public String getSubtitle() { return "One thread per station, writing readings through JDBC"; }
    @Override public String getSection() { return "ADMINISTRATION"; }
    @Override public Permission getPermission() { return Permission.RUN_SIMULATOR; }

    @Override
    public Node build() throws AquveillanceException {
        Spinner<Integer> rounds = new Spinner<>(1, 20, 3);
        Spinner<Integer> interval = new Spinner<>(100, 3000, 500, 100);
        rounds.setEditable(true);
        interval.setEditable(true);

        Button start = new Button("Start simulation");
        start.getStyleClass().add("primary-button");
        Button stop = new Button("Stop");
        stop.getStyleClass().add("danger-button");
        stop.setDisable(true);

        TextArea log = new TextArea();
        log.setEditable(false);
        log.setPrefRowCount(22);
        log.setStyle("-fx-font-family: monospace;");
        Label status = new Label("Idle");

        start.setOnAction(UiUtil.safe(Permission.RUN_SIMULATOR, () -> {
            // each lake's simulated pollution level continues from its latest real WQI
            Map<Integer, Double> lakeFactor = new HashMap<>();
            for (LakeStatus s : ctx.analytics.getLakeStatuses()) {
                lakeFactor.put(s.getLake().getId(), s.isMonitored() ? ReadingGenerator.factorFromWqi(s.getWqi()) : 0.5);
            }
            Map<Station, Double> factors = new LinkedHashMap<>();
            List<Station> stations = ctx.stations.findAll();
            for (Station st : stations) factors.put(st, lakeFactor.getOrDefault(st.getLakeId(), 0.5));
            if (factors.isEmpty()) { UiUtil.error("Add at least one station first."); return; }

            log.clear();
            ctx.audit.log("RUN_SIMULATOR", factors.size() + " sensors");
            start.setDisable(true);
            stop.setDisable(false);
            ctx.simulator.start(factors, rounds.getValue(), interval.getValue(),
                    msg -> Platform.runLater(() -> log.appendText(msg + "\n")),
                    () -> Platform.runLater(() -> { start.setDisable(false); stop.setDisable(true); }));
        }));
        stop.setOnAction(e -> ctx.simulator.stop());

        Timeline ticker = new Timeline(new KeyFrame(Duration.seconds(0.5), e -> status.setText(
                ctx.simulator.isRunning()
                        ? "Running - " + ctx.simulator.activeSensorCount() + " sensor thread(s) alive | " + ctx.simulator.getStats().summary()
                        : "Idle | last run: " + ctx.simulator.getStats().summary())));
        ticker.setCycleCount(Timeline.INDEFINITE);
        ticker.play();

        VBox panel = new VBox(10,
                UiUtil.section("Multithreaded sensor simulation"),
                new Label("Each station gets its own thread (Java thread model). All threads share synchronized counters and "
                        + "write readings through JDBC. Simulated data only."),
                new HBox(10, new Label("Readings per station"), rounds, new Label("Interval (ms)"), interval, start, stop),
                status, log);
        panel.getStyleClass().add("panel");
        ((Label) panel.getChildren().get(1)).setWrapText(true);

        VBox page = new VBox(16, panel);
        page.setPadding(new Insets(24));
        return page;
    }
}
