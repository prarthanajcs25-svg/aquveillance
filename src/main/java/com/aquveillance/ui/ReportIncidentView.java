package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Incident;
import com.aquveillance.model.IncidentType;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Severity;
import com.aquveillance.model.User;
import com.aquveillance.model.WaterBody;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.Session;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Simple "see something, say something" screen for citizens and volunteers. */
public class ReportIncidentView extends BaseView {
    public ReportIncidentView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Report Incident"; }
    @Override public String getSubtitle() { return "Spotted pollution, dumping or encroachment? Tell us."; }
    @Override public String getSection() { return "RESPONSE"; }
    @Override public Permission getPermission() { return Permission.REPORT_INCIDENT; }

    /** Staff who can manage incidents use the full Incidents screen instead. */
    @Override
    public boolean isVisibleFor(User user) {
        return user.can(Permission.REPORT_INCIDENT) && !user.can(Permission.MANAGE_INCIDENTS);
    }

    @Override
    public Node build() throws AquveillanceException {
        User me = Session.getUser();
        ObservableList<Incident> mine = FXCollections.observableArrayList(ctx.incidents.findByReporter(me.getId()));

        ComboBox<WaterBody> lakeBox = new ComboBox<>(FXCollections.observableArrayList(ctx.lakes.findAll()));
        lakeBox.setPromptText("Which lake?");
        lakeBox.setPrefWidth(300);
        ComboBox<IncidentType> typeBox = new ComboBox<>(FXCollections.observableArrayList(IncidentType.values()));
        typeBox.setPromptText("What did you see?");
        typeBox.setPrefWidth(300);
        ComboBox<Severity> severityBox = new ComboBox<>(FXCollections.observableArrayList(Severity.values()));
        severityBox.setValue(Severity.MEDIUM);
        TextArea description = new TextArea();
        description.setPromptText("Describe what you saw and the exact spot (for example: near the north inlet drain)");
        description.setWrapText(true);
        description.setPrefRowCount(6);

        Button send = new Button("Submit report");
        send.getStyleClass().add("primary-button");
        send.setOnAction(UiUtil.safe(Permission.REPORT_INCIDENT, () -> {
            ctx.incidentService.report(lakeBox.getValue(), typeBox.getValue(), severityBox.getValue(), description.getText());
            UiUtil.info("Thank you. Your report has been sent to the lake team.");
            mine.setAll(ctx.incidents.findByReporter(me.getId()));
            description.clear();
        }));

        VBox form = new VBox(10, UiUtil.section("New report"), new Label("Lake"), lakeBox, new Label("Type"), typeBox,
                new Label("How serious does it look?"), severityBox, new Label("Details"), description, send);
        form.getStyleClass().add("panel");
        form.setPrefWidth(380);
        form.setMinWidth(380);

        TableView<Incident> table = new TableView<>(mine);
        table.setPlaceholder(new Label("You have not reported anything yet."));
        table.getColumns().add(UiUtil.col("Lake", (Incident i) -> i.getLakeName(), 130));
        table.getColumns().add(UiUtil.col("Type", (Incident i) -> i.getType(), 140));
        table.getColumns().add(UiUtil.col("Details", (Incident i) -> i.getDescription(), 260));
        table.getColumns().add(UiUtil.col("Date", (Incident i) -> i.getReportedOn(), 95));
        table.getColumns().add(UiUtil.badgeColumn("Status", (Incident i) -> i.isResolved() ? "Resolved" : "Under review",
                (Incident i) -> i.isResolved() ? "#2e8b57" : "#ef6c00", 110));
        table.setPrefHeight(420);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox history = new VBox(8, UiUtil.section("My reports"), table);
        history.getStyleClass().add("panel");
        HBox.setHgrow(history, Priority.ALWAYS);

        VBox page = new VBox(16, new HBox(16, form, history));
        page.setPadding(new Insets(24));
        return page;
    }
}
