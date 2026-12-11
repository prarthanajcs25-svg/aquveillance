package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.LakeStatus;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Recommendation;
import com.aquveillance.model.Severity;
import com.aquveillance.service.AppContext;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Rule-based restoration advice generated from every lake's latest reading. */
public class RestorationView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    public RestorationView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Restoration"; }
    @Override public String getSubtitle() { return "Recommended actions for lakes that are outside their limits"; }
    @Override public String getSection() { return "MONITORING"; }
    @Override public Permission getPermission() { return Permission.VIEW_RESTORATION; }

    @Override
    public Node build() throws AquveillanceException {
        List<Recommendation> all = new ArrayList<>();
        for (LakeStatus s : ctx.analytics.monitoredOnly(ctx.analytics.getLakeStatuses())) {
            all.addAll(ctx.recommendations.detailed(s.getLake().getName(), s.getLatest()));
        }
        ObservableList<Recommendation> items = FXCollections.observableArrayList(all);
        FilteredList<Recommendation> shown = new FilteredList<>(items, r -> true);

        TextField search = UiUtil.searchField("Search lake, problem or action");
        ComboBox<Object> priorityFilter = new ComboBox<>();
        priorityFilter.getItems().add("All priorities");
        priorityFilter.getItems().addAll((Object[]) Severity.values());
        priorityFilter.setValue("All priorities");
        Runnable apply = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            Object p = priorityFilter.getValue();
            shown.setPredicate(r -> (q.isEmpty() || r.getLakeName().toLowerCase().contains(q)
                    || r.getProblem().toLowerCase().contains(q) || r.getAction().toLowerCase().contains(q))
                    && (!(p instanceof Severity) || r.getPriority() == p));
        };
        search.textProperty().addListener((o, a, b) -> apply.run());
        priorityFilter.setOnAction(e -> apply.run());

        TableView<Recommendation> table = new TableView<>(shown);
        table.setPlaceholder(new Label("Every monitored lake is within its limits. Nothing to restore right now."));
        table.getColumns().add(UiUtil.col("Lake", (Recommendation r) -> r.getLakeName(), 130));
        table.getColumns().add(UiUtil.col("Problem", (Recommendation r) -> r.getProblem(), 170));
        table.getColumns().add(UiUtil.col("Parameter", (Recommendation r) -> r.getParameter(), 120));
        table.getColumns().add(UiUtil.col("Recommended action", (Recommendation r) -> r.getAction(), 520));
        table.getColumns().add(UiUtil.badgeColumn("Priority", (Recommendation r) -> r.getPriority().getLabel(),
                (Recommendation r) -> r.getPriority().getColorHex(), 90));
        table.getColumns().add(UiUtil.col("Based on reading", (Recommendation r) -> r.getGeneratedFrom().format(TIME), 130));
        table.setPrefHeight(460);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        long high = all.stream().filter(r -> r.getPriority() == Severity.HIGH).count();
        HBox cards = new HBox(14,
                UiUtil.card("Recommendations", String.valueOf(all.size()), "#1565c0"),
                UiUtil.card("High priority", String.valueOf(high), "#c62828"),
                UiUtil.card("Lakes affected", String.valueOf(all.stream().map(Recommendation::getLakeName).distinct().count()), "#ef6c00"));

        VBox panel = new VBox(8, UiUtil.section("Restoration recommendations"), new HBox(10, search, priorityFilter), table);
        panel.getStyleClass().add("panel");
        VBox page = new VBox(16, cards, panel);
        page.setPadding(new Insets(24));
        return page;
    }
}
