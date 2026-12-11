package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Lake;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Pond;
import com.aquveillance.model.Station;
import com.aquveillance.model.WaterBody;
import com.aquveillance.service.AppContext;
import com.aquveillance.util.TextUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class LakesView extends BaseView {
    public LakesView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Lakes & Stations"; }
    @Override public String getSubtitle() { return "Water bodies and their monitoring stations"; }
    @Override public String getSection() { return "MONITORING"; }
    @Override public Permission getPermission() { return Permission.VIEW_LAKES; }

    @Override
    public Node build() throws AquveillanceException {
        ObservableList<WaterBody> lakes = FXCollections.observableArrayList(ctx.lakes.findAll());
        ObservableList<Station> stations = FXCollections.observableArrayList(ctx.stations.findAll());

        // ---- lakes table with search ----
        FilteredList<WaterBody> shown = new FilteredList<>(lakes, w -> true);
        TextField search = UiUtil.searchField("Search by name, zone or location");
        search.textProperty().addListener((obs, o, text) -> {
            String q = text == null ? "" : text.trim().toLowerCase();
            shown.setPredicate(w -> q.isEmpty() || w.getName().toLowerCase().contains(q)
                    || w.getZone().toLowerCase().contains(q) || w.getLocation().toLowerCase().contains(q));
        });

        TableView<WaterBody> lakeTable = new TableView<>(shown);
        lakeTable.getColumns().add(UiUtil.col("Name", (WaterBody w) -> w.getName(), 190));
        lakeTable.getColumns().add(UiUtil.col("Type", (WaterBody w) -> w.getBodyType(), 70));
        lakeTable.getColumns().add(UiUtil.col("Area (acres)", (WaterBody w) -> w.getAreaAcres(), 100));
        lakeTable.getColumns().add(UiUtil.col("Zone", (WaterBody w) -> w.getZone(), 80));
        lakeTable.getColumns().add(UiUtil.col("Location", (WaterBody w) -> w.getLocation(), 200));
        lakeTable.setPrefHeight(300);

        TextField name = new TextField();
        name.setPromptText("e.g. sankey tank");
        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("Lake", "Pond"));
        type.setValue("Lake");
        TextField area = new TextField();
        area.setPromptText("Area in acres");
        TextField location = new TextField();
        location.setPromptText("Locality, Bengaluru");
        ComboBox<String> zone = new ComboBox<>(FXCollections.observableArrayList("East", "West", "North", "South", "Central"));
        zone.setValue("Central");

        Button add = new Button("Add water body");
        add.getStyleClass().add("primary-button");
        add.setOnAction(UiUtil.safe(Permission.MANAGE_LAKES, () -> {
            if (TextUtil.isBlank(name.getText()) || TextUtil.isBlank(location.getText())) {
                UiUtil.error("Name and location are required.");
                return;
            }
            double acres;
            try {
                acres = Double.parseDouble(area.getText().trim());
            } catch (NumberFormatException e) {
                UiUtil.error("Area must be a number.");
                return;
            }
            if (acres <= 0) { UiUtil.error("Area must be greater than zero."); return; }
            String cleanName = TextUtil.toTitleCase(name.getText());
            WaterBody body = "Pond".equals(type.getValue())
                    ? new Pond(cleanName, acres, location.getText().trim(), zone.getValue())
                    : new Lake(cleanName, acres, location.getText().trim(), zone.getValue());
            ctx.lakes.add(body);
            ctx.audit.log("ADD_LAKE", cleanName);
            lakes.setAll(ctx.lakes.findAll());
            name.clear(); area.clear(); location.clear();
        }));

        Button delete = UiUtil.guard(new Button("Delete selected"), Permission.MANAGE_LAKES);
        delete.getStyleClass().add("danger-button");
        delete.setOnAction(UiUtil.safe(Permission.MANAGE_LAKES, () -> {
            WaterBody sel = lakeTable.getSelectionModel().getSelectedItem();
            if (sel == null) { UiUtil.error("Select a lake first."); return; }
            if (UiUtil.confirm("Delete " + sel.getName() + " with all its stations, readings and incidents?")) {
                ctx.lakes.delete(sel.getId());
                ctx.audit.log("DELETE_LAKE", sel.getName());
                lakes.setAll(ctx.lakes.findAll());
                stations.setAll(ctx.stations.findAll());
            }
        }));

        Button edit = UiUtil.guard(new Button("Edit selected"), Permission.MANAGE_LAKES);
        edit.setOnAction(UiUtil.safe(Permission.MANAGE_LAKES, () -> {
            WaterBody sel = lakeTable.getSelectionModel().getSelectedItem();
            if (sel == null) { UiUtil.error("Select a lake first."); return; }
            TextField n = new TextField(sel.getName());
            TextField a = new TextField(String.valueOf(sel.getAreaAcres()));
            TextField loc = new TextField(sel.getLocation());
            ComboBox<String> z = new ComboBox<>(FXCollections.observableArrayList("East", "West", "North", "South", "Central"));
            z.setValue(sel.getZone());
            GridPane g = new GridPane();
            g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(16));
            g.addRow(0, new Label("Name"), n);
            g.addRow(1, new Label("Area (acres)"), a);
            g.addRow(2, new Label("Location"), loc);
            g.addRow(3, new Label("Zone"), z);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Edit " + sel.getName());
            dialog.getDialogPane().setContent(g);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            if (!dialog.showAndWait().filter(bt -> bt == ButtonType.OK).isPresent()) return;
            double acres;
            try {
                acres = Double.parseDouble(a.getText().trim());
            } catch (NumberFormatException e) {
                UiUtil.error("Area must be a number.");
                return;
            }
            if (TextUtil.isBlank(n.getText()) || TextUtil.isBlank(loc.getText()) || acres <= 0) {
                UiUtil.error("Name, location and a positive area are required.");
                return;
            }
            sel.setName(TextUtil.toTitleCase(n.getText()));
            sel.setAreaAcres(acres);
            sel.setLocation(loc.getText().trim());
            sel.setZone(z.getValue());
            ctx.lakes.update(sel);
            ctx.audit.log("EDIT_LAKE", sel.getName());
            lakes.setAll(ctx.lakes.findAll());
            stations.setAll(ctx.stations.findAll());
        }));

        VBox form = new VBox(8, UiUtil.section("Add water body"), new Label("Name"), name, new Label("Type"), type,
                new Label("Area (acres)"), area, new Label("Location"), location, new Label("Zone"), zone, add);
        form.getStyleClass().add("panel");
        form.setPrefWidth(280);
        form.setMinWidth(280);
        UiUtil.guard(form, Permission.MANAGE_LAKES);

        VBox lakePanel = new VBox(8, UiUtil.section("Registered water bodies"), search, lakeTable, new HBox(8, edit, delete));
        lakePanel.getStyleClass().add("panel");
        HBox.setHgrow(lakePanel, Priority.ALWAYS);

        // ---- stations ----
        TableView<Station> stationTable = new TableView<>(stations);
        stationTable.getColumns().add(UiUtil.col("Lake", (Station s) -> s.getLakeName(), 200));
        stationTable.getColumns().add(UiUtil.col("Station", (Station s) -> s.getName(), 200));
        stationTable.setPrefHeight(220);

        ComboBox<WaterBody> lakeBox = new ComboBox<>(lakes);
        lakeBox.setPromptText("Choose lake");
        TextField stationName = new TextField();
        stationName.setPromptText("e.g. North Inlet");
        Button addStation = new Button("Add station");
        addStation.getStyleClass().add("primary-button");
        addStation.setOnAction(UiUtil.safe(Permission.MANAGE_STATIONS, () -> {
            if (lakeBox.getValue() == null || TextUtil.isBlank(stationName.getText())) {
                UiUtil.error("Choose a lake and enter a station name.");
                return;
            }
            String clean = TextUtil.toTitleCase(stationName.getText());
            ctx.stations.add(new Station(lakeBox.getValue().getId(), clean));
            ctx.audit.log("ADD_STATION", lakeBox.getValue().getName() + " / " + clean);
            stations.setAll(ctx.stations.findAll());
            stationName.clear();
        }));
        Button deleteStation = new Button("Delete selected station");
        deleteStation.getStyleClass().add("danger-button");
        deleteStation.setOnAction(UiUtil.safe(Permission.MANAGE_STATIONS, () -> {
            Station sel = stationTable.getSelectionModel().getSelectedItem();
            if (sel == null) { UiUtil.error("Select a station first."); return; }
            if (UiUtil.confirm("Delete station " + sel + " and its readings?")) {
                ctx.stations.delete(sel.getId());
                ctx.audit.log("DELETE_STATION", sel.toString());
                stations.setAll(ctx.stations.findAll());
            }
        }));
        HBox addRow = UiUtil.guard(new HBox(8, lakeBox, stationName, addStation, deleteStation), Permission.MANAGE_STATIONS);

        VBox stationPanel = new VBox(8, UiUtil.section("Monitoring stations"), addRow, stationTable);
        stationPanel.getStyleClass().add("panel");

        VBox page = new VBox(16, new HBox(16, lakePanel, form), stationPanel);
        page.setPadding(new Insets(24));
        return page;
    }
}
