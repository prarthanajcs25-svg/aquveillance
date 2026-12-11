package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.ActivityEntry;
import com.aquveillance.model.Permission;
import com.aquveillance.service.AppContext;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/** Audit trail: who did what and when (administrators only). */
public class ActivityView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss");

    public ActivityView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Activity Log"; }
    @Override public String getSubtitle() { return "Audit trail of sign-ins and changes"; }
    @Override public String getSection() { return "ADMINISTRATION"; }
    @Override public Permission getPermission() { return Permission.VIEW_ACTIVITY; }

    @Override
    public Node build() throws AquveillanceException {
        FilteredList<ActivityEntry> shown = new FilteredList<>(
                FXCollections.observableArrayList(ctx.activity.findRecent(500)), e -> true);
        TextField search = UiUtil.searchField("Search user, action or details");
        search.textProperty().addListener((o, a, text) -> {
            String q = text == null ? "" : text.trim().toLowerCase();
            shown.setPredicate(e -> q.isEmpty() || e.getUsername().toLowerCase().contains(q)
                    || e.getAction().toLowerCase().contains(q)
                    || (e.getDetails() != null && e.getDetails().toLowerCase().contains(q)));
        });

        TableView<ActivityEntry> table = new TableView<>(shown);
        table.getColumns().add(UiUtil.col("When", (ActivityEntry e) -> e.getLoggedAt().format(TIME), 160));
        table.getColumns().add(UiUtil.col("User", (ActivityEntry e) -> e.getUsername(), 120));
        table.getColumns().add(UiUtil.col("Action", (ActivityEntry e) -> e.getAction(), 160));
        table.getColumns().add(UiUtil.col("Details", (ActivityEntry e) -> e.getDetails(), 560));
        table.setPrefHeight(520);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        VBox panel = new VBox(8, UiUtil.section("Latest 500 events"), search, table);
        panel.getStyleClass().add("panel");
        VBox page = new VBox(16, panel);
        page.setPadding(new Insets(24));
        return page;
    }
}
