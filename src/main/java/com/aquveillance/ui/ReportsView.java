package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Permission;
import com.aquveillance.service.AppContext;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

public class ReportsView extends BaseView {
    public ReportsView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Reports"; }
    @Override public String getSubtitle() { return "Generate and export water quality reports"; }
    @Override public String getSection() { return "MONITORING"; }
    @Override public Permission getPermission() { return Permission.EXPORT_REPORTS; }

    @Override
    public Node build() throws AquveillanceException {
        TextArea preview = new TextArea();
        preview.setEditable(false);
        preview.setPrefRowCount(26);
        preview.setStyle("-fx-font-family: monospace;");

        Button generate = new Button("Generate report");
        generate.getStyleClass().add("primary-button");
        generate.setOnAction(UiUtil.safe(Permission.EXPORT_REPORTS, () -> preview.setText(buildReport())));

        Button saveText = new Button("Save as text...");
        saveText.setOnAction(UiUtil.safe(Permission.EXPORT_REPORTS, () -> {
            File f = chooseSave("lake-report.txt");
            if (f == null) return;
            ctx.reports.saveText(f, preview.getText().isEmpty() ? buildReport() : preview.getText());
            ctx.audit.log("EXPORT", f.getName());
            UiUtil.info("Saved " + f.getName());
        }));

        Button exportRanking = new Button("Export ranking (CSV)...");
        exportRanking.setOnAction(UiUtil.safe(Permission.EXPORT_REPORTS, () -> {
            File f = chooseSave("lake-ranking.csv");
            if (f == null) return;
            ctx.reports.exportLakeRanking(f, ctx.analytics.getLakeStatuses());
            ctx.audit.log("EXPORT", f.getName());
            UiUtil.info("Saved " + f.getName());
        }));

        Button exportReadings = new Button("Export readings (CSV)...");
        exportReadings.setOnAction(UiUtil.safe(Permission.EXPORT_REPORTS, () -> {
            File f = chooseSave("readings.csv");
            if (f == null) return;
            ctx.reports.exportReadings(f, ctx.readings.findAll());
            ctx.audit.log("EXPORT", f.getName());
            UiUtil.info("Saved " + f.getName());
        }));

        VBox panel = new VBox(10, UiUtil.section("Water quality report"),
                new HBox(8, generate, saveText, exportRanking, exportReadings), preview);
        panel.getStyleClass().add("panel");
        VBox page = new VBox(16, panel);
        page.setPadding(new Insets(24));
        return page;
    }

    private String buildReport() throws AquveillanceException {
        List<LakeStatus> statuses = ctx.analytics.getLakeStatuses();
        return ctx.reports.buildTextReport(statuses, ctx.analytics.gradeDistribution(statuses),
                ctx.analytics.averageWqi(statuses), ctx.incidents.countOpen(), ctx.readings.count());
    }

    private File chooseSave(String defaultName) {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName(defaultName);
        return chooser.showSaveDialog(null);
    }
}
