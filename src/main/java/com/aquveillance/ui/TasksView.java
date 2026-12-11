package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.CleanupTask;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Severity;
import com.aquveillance.model.TaskStatus;
import com.aquveillance.model.Volunteer;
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
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

public class TasksView extends BaseView {
    public TasksView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Cleanup Tasks"; }
    @Override public String getSubtitle() { return "Plan, assign and track restoration work"; }
    @Override public String getSection() { return "RESPONSE"; }
    @Override public Permission getPermission() { return Permission.VIEW_TASKS; }

    @Override
    public Node build() throws AquveillanceException {
        ObservableList<CleanupTask> tasks = FXCollections.observableArrayList(ctx.tasks.findAll());
        ObservableList<Volunteer> volunteers = FXCollections.observableArrayList(ctx.volunteers.findAll());

        HBox cards = new HBox(14);
        Runnable refreshCards = () -> {
            long pending = tasks.stream().filter(t -> t.getStatus() == TaskStatus.PENDING || t.getStatus() == TaskStatus.ASSIGNED).count();
            long active = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
            long done = tasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
            long overdue = tasks.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null
                    && t.getDueDate().isBefore(LocalDate.now())).count();
            cards.getChildren().setAll(UiUtil.card("To do", String.valueOf(pending), "#0b78b5"),
                    UiUtil.card("In progress", String.valueOf(active), "#ef6c00"),
                    UiUtil.card("Completed", String.valueOf(done), "#2e8b57"),
                    UiUtil.card("Overdue", String.valueOf(overdue), "#c62828"));
        };
        refreshCards.run();

        FilteredList<CleanupTask> shown = new FilteredList<>(tasks, t -> true);
        TextField search = UiUtil.searchField("Search task, lake or volunteer");
        ComboBox<Object> statusFilter = new ComboBox<>();
        statusFilter.getItems().add("All statuses");
        statusFilter.getItems().addAll((Object[]) TaskStatus.values());
        statusFilter.setValue("All statuses");
        Runnable applyFilter = () -> {
            String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
            Object st = statusFilter.getValue();
            shown.setPredicate(t -> (q.isEmpty() || t.getDescription().toLowerCase().contains(q)
                    || t.getLakeName().toLowerCase().contains(q)
                    || (t.getVolunteerName() != null && t.getVolunteerName().toLowerCase().contains(q)))
                    && (!(st instanceof TaskStatus) || t.getStatus() == st));
        };
        search.textProperty().addListener((o, a, b) -> applyFilter.run());
        statusFilter.setOnAction(e -> applyFilter.run());

        TableView<CleanupTask> table = new TableView<>(shown);
        table.getColumns().add(UiUtil.col("Lake", (CleanupTask t) -> t.getLakeName(), 120));
        table.getColumns().add(UiUtil.col("Task", (CleanupTask t) -> t.getDescription(), 290));
        table.getColumns().add(UiUtil.badgeColumn("Priority", (CleanupTask t) -> t.getPriority().getLabel(),
                (CleanupTask t) -> t.getPriority().getColorHex(), 90));
        table.getColumns().add(UiUtil.badgeColumn("Status", (CleanupTask t) -> t.getStatus().getLabel(),
                (CleanupTask t) -> t.getStatus().getColorHex(), 110));
        table.getColumns().add(UiUtil.col("Volunteer", (CleanupTask t) -> t.getVolunteerName(), 110));
        table.getColumns().add(UiUtil.col("Due", (CleanupTask t) -> t.getDueDate(), 95));
        table.getColumns().add(UiUtil.col("Notes", (CleanupTask t) -> t.getNotes(), 170));
        table.setPrefHeight(300);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        ComboBox<Volunteer> volunteerBox = new ComboBox<>(volunteers);
        volunteerBox.setPromptText("Volunteer");
        Button assign = new Button("Assign");
        assign.getStyleClass().add("primary-button");
        assign.setOnAction(UiUtil.safe(Permission.MANAGE_TASKS, () -> {
            CleanupTask sel = table.getSelectionModel().getSelectedItem();
            if (sel == null || volunteerBox.getValue() == null) { UiUtil.error("Select a task and a volunteer."); return; }
            sel.setVolunteerId(volunteerBox.getValue().getId());
            if (sel.getStatus() == TaskStatus.PENDING) sel.setStatus(TaskStatus.ASSIGNED);
            ctx.tasks.update(sel);
            ctx.audit.log("ASSIGN_TASK", sel.getLakeName() + " -> " + volunteerBox.getValue().getName());
            tasks.setAll(ctx.tasks.findAll());
            refreshCards.run();
        }));

        ComboBox<TaskStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(TaskStatus.values()));
        statusBox.setPromptText("New status");
        Button updateStatus = new Button("Update status");
        updateStatus.setOnAction(UiUtil.safe(Permission.MANAGE_TASKS, () -> {
            CleanupTask sel = table.getSelectionModel().getSelectedItem();
            if (sel == null || statusBox.getValue() == null) { UiUtil.error("Select a task and a status."); return; }
            sel.setStatus(statusBox.getValue());
            ctx.tasks.update(sel);
            ctx.audit.log("TASK_STATUS", sel.getLakeName() + " is now " + sel.getStatus());
            tasks.setAll(ctx.tasks.findAll());
            refreshCards.run();
        }));

        Button edit = new Button("Edit details");
        edit.setOnAction(UiUtil.safe(Permission.MANAGE_TASKS, () -> {
            CleanupTask sel = table.getSelectionModel().getSelectedItem();
            if (sel == null) { UiUtil.error("Select a task first."); return; }
            ComboBox<Severity> priority = new ComboBox<>(FXCollections.observableArrayList(Severity.values()));
            priority.setValue(sel.getPriority());
            DatePicker due = new DatePicker(sel.getDueDate());
            TextField notes = new TextField(sel.getNotes() == null ? "" : sel.getNotes());
            notes.setPrefWidth(280);
            GridPane g = new GridPane();
            g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(16));
            g.addRow(0, new Label("Priority"), priority);
            g.addRow(1, new Label("Due date"), due);
            g.addRow(2, new Label("Notes"), notes);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Edit task");
            dialog.getDialogPane().setContent(g);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            if (!dialog.showAndWait().filter(bt -> bt == ButtonType.OK).isPresent()) return;
            if (notes.getText().length() > 255) { UiUtil.error("Notes must be 255 characters or fewer."); return; }
            sel.setPriority(priority.getValue());
            sel.setDueDate(due.getValue());
            sel.setNotes(TextUtil.isBlank(notes.getText()) ? null : notes.getText().trim());
            ctx.tasks.update(sel);
            ctx.audit.log("EDIT_TASK", sel.getDescription());
            tasks.setAll(ctx.tasks.findAll());
            refreshCards.run();
        }));

        Button deleteTask = new Button("Delete");
        deleteTask.getStyleClass().add("danger-button");
        deleteTask.setOnAction(UiUtil.safe(Permission.MANAGE_TASKS, () -> {
            CleanupTask sel = table.getSelectionModel().getSelectedItem();
            if (sel != null && UiUtil.confirm("Delete this task?")) {
                ctx.tasks.delete(sel.getId());
                ctx.audit.log("DELETE_TASK", sel.getDescription());
                tasks.setAll(ctx.tasks.findAll());
                refreshCards.run();
            }
        }));

        HBox actions = UiUtil.guard(new HBox(8, volunteerBox, assign, statusBox, updateStatus, edit, deleteTask),
                Permission.MANAGE_TASKS);
        VBox taskPanel = new VBox(8, UiUtil.section("All cleanup tasks"), new HBox(10, search, statusFilter), table, actions);
        taskPanel.getStyleClass().add("panel");

        // ---- volunteers (administrators only) ----
        TableView<Volunteer> volunteerTable = new TableView<>(volunteers);
        volunteerTable.getColumns().add(UiUtil.col("Name", (Volunteer v) -> v.getName(), 160));
        volunteerTable.getColumns().add(UiUtil.col("Phone", (Volunteer v) -> v.getPhone(), 120));
        volunteerTable.getColumns().add(UiUtil.col("Area", (Volunteer v) -> v.getArea(), 100));
        volunteerTable.setPrefHeight(200);
        HBox.setHgrow(volunteerTable, Priority.ALWAYS);

        TextField name = new TextField();
        name.setPromptText("Full name");
        TextField phone = new TextField();
        phone.setPromptText("10-digit mobile");
        TextField area = new TextField();
        area.setPromptText("Area / zone");
        Button addVolunteer = new Button("Register volunteer");
        addVolunteer.getStyleClass().add("primary-button");
        addVolunteer.setOnAction(UiUtil.safe(Permission.MANAGE_VOLUNTEERS, () -> {
            if (TextUtil.isBlank(name.getText()) || TextUtil.isBlank(area.getText())) {
                UiUtil.error("Name and area are required.");
                return;
            }
            if (!TextUtil.isValidPhone(phone.getText())) {
                UiUtil.error("Phone number must be exactly 10 digits.");
                return;
            }
            String clean = TextUtil.toTitleCase(name.getText());
            ctx.volunteers.add(new Volunteer(clean, phone.getText().trim(), TextUtil.toTitleCase(area.getText())));
            ctx.audit.log("ADD_VOLUNTEER", clean);
            volunteers.setAll(ctx.volunteers.findAll());
            name.clear(); phone.clear(); area.clear();
        }));
        Button deleteVolunteer = new Button("Remove selected");
        deleteVolunteer.getStyleClass().add("danger-button");
        deleteVolunteer.setOnAction(UiUtil.safe(Permission.MANAGE_VOLUNTEERS, () -> {
            Volunteer sel = volunteerTable.getSelectionModel().getSelectedItem();
            if (sel != null && UiUtil.confirm("Remove " + sel.getName() + "? Their tasks become unassigned.")) {
                ctx.volunteers.delete(sel.getId());
                ctx.audit.log("DELETE_VOLUNTEER", sel.getName());
                volunteers.setAll(ctx.volunteers.findAll());
                tasks.setAll(ctx.tasks.findAll());
                refreshCards.run();
            }
        }));
        VBox volunteerForm = new VBox(8, name, phone, area, addVolunteer, deleteVolunteer);
        volunteerForm.setPrefWidth(240);
        volunteerForm.setMinWidth(240);
        VBox volunteerPanel = new VBox(8, UiUtil.section("Volunteers"), new HBox(16, volunteerTable, volunteerForm));
        volunteerPanel.getStyleClass().add("panel");
        UiUtil.guard(volunteerPanel, Permission.MANAGE_VOLUNTEERS);

        List<Node> parts = List.of(cards, taskPanel, volunteerPanel);
        VBox page = new VBox(16);
        page.getChildren().addAll(parts);
        page.setPadding(new Insets(24));
        return page;
    }
}
