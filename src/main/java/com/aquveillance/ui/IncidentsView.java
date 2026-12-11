package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.CleanupTask;
import com.aquveillance.model.Incident;
import com.aquveillance.model.IncidentType;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Severity;
import com.aquveillance.model.WaterBody;
import com.aquveillance.service.AppContext;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

public class IncidentsView extends BaseView {
    public IncidentsView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Incidents"; }
    @Override public String getSubtitle() { return "Pollution reports from inspectors, volunteers and citizens"; }
    @Override public String getSection() { return "RESPONSE"; }
    @Override public Permission getPermission() { return Permission.MANAGE_INCIDENTS; }

    @Override
    public Node build() throws AquveillanceException {
        ObservableList<Incident> items = FXCollections.observableArrayList(ctx.incidents.findAll());
        FilteredList<Incident> shown = new FilteredList<>(items, i -> true);
        TextField search = UiUtil.searchField("Search lake, type or description");
        ComboBox<String> statusFilter = new ComboBox<>(FXCollections.observableArrayList("All", "Open", "Resolved"));
        statusFilter.setValue("All");
        Runnable applyFilter = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            String st = statusFilter.getValue();
            shown.setPredicate(i -> (q.isEmpty() || i.getLakeName().toLowerCase().contains(q)
                    || i.getType().getLabel().toLowerCase().contains(q) || i.getDescription().toLowerCase().contains(q))
                    && ("All".equals(st) || ("Open".equals(st) != i.isResolved())));
        };
        search.textProperty().addListener((o, a, b) -> applyFilter.run());
        statusFilter.setOnAction(e -> applyFilter.run());

        TableView<Incident> table = new TableView<>(shown);
        table.getColumns().add(UiUtil.col("Lake", (Incident i) -> i.getLakeName(), 130));
        table.getColumns().add(UiUtil.col("Type", (Incident i) -> i.getType(), 140));
        table.getColumns().add(UiUtil.badgeColumn("Severity", (Incident i) -> i.getSeverity().getLabel(),
                (Incident i) -> i.getSeverity().getColorHex(), 90));
        table.getColumns().add(UiUtil.col("Description", (Incident i) -> i.getDescription(), 280));
        table.getColumns().add(UiUtil.col("Reported", (Incident i) -> i.getReportedOn(), 95));
        table.getColumns().add(UiUtil.col("By", (Incident i) -> i.getReporterName(), 110));
        table.getColumns().add(UiUtil.badgeColumn("Status", (Incident i) -> i.isResolved() ? "Resolved" : "Open",
                (Incident i) -> i.isResolved() ? "#2e8b57" : "#ef6c00", 90));
        table.setPrefHeight(380);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        HBox.setHgrow(table, Priority.ALWAYS);

        Button resolve = new Button("Mark resolved");
        resolve.setOnAction(UiUtil.safe(Permission.MANAGE_INCIDENTS, () -> {
            Incident sel = selected(table);
            if (sel == null) return;
            sel.setResolved(true);
            ctx.incidents.update(sel);
            ctx.audit.log("RESOLVE_INCIDENT", sel.getLakeName() + " / " + sel.getType());
            items.setAll(ctx.incidents.findAll());
        }));

        Button createTask = UiUtil.guard(new Button("Create cleanup task"), Permission.MANAGE_TASKS);
        createTask.getStyleClass().add("primary-button");
        createTask.setOnAction(UiUtil.safe(Permission.MANAGE_TASKS, () -> {
            Incident sel = selected(table);
            if (sel == null) return;
            CleanupTask task = new CleanupTask(sel.getId(),
                    "Clean up: " + sel.getType().getLabel() + " at " + sel.getLakeName(),
                    LocalDate.now().plusDays(sel.getSeverity().getCleanupDays()));
            task.setPriority(sel.getSeverity());
            ctx.tasks.add(task);
            ctx.audit.log("CREATE_TASK", task.getDescription());
            UiUtil.info("Task created with " + sel.getSeverity().getLabel() + " priority, due in "
                    + sel.getSeverity().getCleanupDays() + " days. Assign a volunteer from the Cleanup Tasks screen.");
        }));

        Button delete = UiUtil.guard(new Button("Delete"), Permission.MANAGE_INCIDENTS);
        delete.getStyleClass().add("danger-button");
        delete.setOnAction(UiUtil.safe(Permission.MANAGE_INCIDENTS, () -> {
            Incident sel = selected(table);
            if (sel != null && UiUtil.confirm("Delete this incident and its cleanup tasks?")) {
                ctx.incidents.delete(sel.getId());
                ctx.audit.log("DELETE_INCIDENT", sel.getLakeName() + " / " + sel.getType());
                items.setAll(ctx.incidents.findAll());
            }
        }));

        VBox tablePanel = new VBox(8, UiUtil.section("Reported incidents"), new HBox(10, search, statusFilter), table,
                new HBox(8, resolve, createTask, delete));
        tablePanel.getStyleClass().add("panel");
        HBox.setHgrow(tablePanel, Priority.ALWAYS);

        // ---- report form (shared design with the citizen screen) ----
        ComboBox<WaterBody> lakeBox = new ComboBox<>(FXCollections.observableArrayList(ctx.lakes.findAll()));
        lakeBox.setPromptText("Choose lake");
        ComboBox<IncidentType> typeBox = new ComboBox<>(FXCollections.observableArrayList(IncidentType.values()));
        typeBox.setPromptText("Incident type");
        ComboBox<Severity> severityBox = new ComboBox<>(FXCollections.observableArrayList(Severity.values()));
        severityBox.setValue(Severity.MEDIUM);
        TextArea description = new TextArea();
        description.setPromptText("What was observed, and where?");
        description.setWrapText(true);
        description.setPrefRowCount(5);

        Button report = new Button("Report incident");
        report.getStyleClass().add("primary-button");
        report.setOnAction(UiUtil.safe(Permission.REPORT_INCIDENT, () -> {
            ctx.incidentService.report(lakeBox.getValue(), typeBox.getValue(), severityBox.getValue(), description.getText());
            UiUtil.info("Incident reported.");
            items.setAll(ctx.incidents.findAll());
            description.clear();
        }));

        description.setPrefRowCount(2);
        lakeBox.setPrefWidth(200);
        typeBox.setPrefWidth(200);
        HBox pickers = new HBox(10, lakeBox, typeBox, severityBox);
        HBox bottom = new HBox(10, description, report);
        bottom.setAlignment(Pos.BOTTOM_LEFT);
        HBox.setHgrow(description, Priority.ALWAYS);
        VBox form = new VBox(8, UiUtil.section("Report an incident"), pickers, bottom);
        form.getStyleClass().add("panel");
        UiUtil.guard(form, Permission.REPORT_INCIDENT);

        VBox page = new VBox(16, tablePanel, form);
        page.setPadding(new Insets(24));
        return page;
    }

    private static Incident selected(TableView<Incident> table) {
        Incident sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) UiUtil.error("Select an incident in the table first.");
        return sel;
    }
}
