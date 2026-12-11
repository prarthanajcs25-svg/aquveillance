package com.aquveillance.ui;

import com.aquveillance.exceptions.AccessDeniedException;
import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.CleanupTask;
import com.aquveillance.model.Permission;
import com.aquveillance.model.TaskStatus;
import com.aquveillance.model.User;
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
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/** Volunteers see only the tasks assigned to them and can move them forward. */
public class MyTasksView extends BaseView {
    public MyTasksView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "My Tasks"; }
    @Override public String getSubtitle() { return "Cleanup work assigned to you"; }
    @Override public String getSection() { return "RESPONSE"; }
    @Override public Permission getPermission() { return Permission.VIEW_OWN_TASKS; }

    /** Only volunteers get a personal task list; staff use the full Cleanup Tasks screen. */
    @Override
    public boolean isVisibleFor(User user) {
        return user.can(Permission.VIEW_OWN_TASKS) && !user.can(Permission.MANAGE_TASKS);
    }

    @Override
    public Node build() throws AquveillanceException {
        User me = Session.getUser();
        if (me.getVolunteerId() == null) {
            Label none = new Label("Your account is not linked to a volunteer profile yet. Ask an administrator to link it.");
            none.setPadding(new Insets(24));
            return none;
        }
        int volunteerId = me.getVolunteerId();
        ObservableList<CleanupTask> mine = FXCollections.observableArrayList(ctx.tasks.findByVolunteer(volunteerId));

        HBox cards = new HBox(14);
        Runnable refreshCards = () -> {
            long todo = mine.stream().filter(t -> t.getStatus() == TaskStatus.ASSIGNED || t.getStatus() == TaskStatus.PENDING).count();
            long active = mine.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
            long done = mine.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
            long overdue = mine.stream().filter(t -> t.getStatus() != TaskStatus.COMPLETED && t.getDueDate() != null
                    && t.getDueDate().isBefore(LocalDate.now())).count();
            cards.getChildren().setAll(UiUtil.card("To start", String.valueOf(todo), "#0b78b5"),
                    UiUtil.card("In progress", String.valueOf(active), "#ef6c00"),
                    UiUtil.card("Completed", String.valueOf(done), "#2e8b57"),
                    UiUtil.card("Overdue", String.valueOf(overdue), "#c62828"));
        };
        refreshCards.run();

        TableView<CleanupTask> table = new TableView<>(mine);
        table.setPlaceholder(new Label("No tasks are assigned to you right now."));
        table.getColumns().add(UiUtil.col("Lake", (CleanupTask t) -> t.getLakeName(), 130));
        table.getColumns().add(UiUtil.col("Task", (CleanupTask t) -> t.getDescription(), 340));
        table.getColumns().add(UiUtil.badgeColumn("Priority", (CleanupTask t) -> t.getPriority().getLabel(),
                (CleanupTask t) -> t.getPriority().getColorHex(), 90));
        table.getColumns().add(UiUtil.badgeColumn("Status", (CleanupTask t) -> t.getStatus().getLabel(),
                (CleanupTask t) -> t.getStatus().getColorHex(), 110));
        table.getColumns().add(UiUtil.col("Due", (CleanupTask t) -> t.getDueDate(), 95));
        table.getColumns().add(UiUtil.col("Notes", (CleanupTask t) -> t.getNotes(), 180));
        table.setPrefHeight(340);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        ComboBox<TaskStatus> statusBox = new ComboBox<>(FXCollections.observableArrayList(
                List.of(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED)));
        statusBox.setPromptText("Move to...");
        Button update = new Button("Update my task");
        update.getStyleClass().add("primary-button");
        update.setOnAction(UiUtil.safe(Permission.UPDATE_OWN_TASKS, () -> {
            CleanupTask sel = table.getSelectionModel().getSelectedItem();
            if (sel == null || statusBox.getValue() == null) { UiUtil.error("Select one of your tasks and a status."); return; }
            if (sel.getVolunteerId() == null || sel.getVolunteerId() != volunteerId) {
                throw new AccessDeniedException("You can only update tasks assigned to you.");   // checked again, not just the list
            }
            sel.setStatus(statusBox.getValue());
            ctx.tasks.update(sel);
            ctx.audit.log("TASK_STATUS", sel.getLakeName() + " is now " + sel.getStatus());
            mine.setAll(ctx.tasks.findByVolunteer(volunteerId));
            refreshCards.run();
        }));

        VBox panel = new VBox(8, UiUtil.section("Assigned to me"), table, new HBox(8, statusBox, update));
        panel.getStyleClass().add("panel");
        VBox page = new VBox(16, cards, panel);
        page.setPadding(new Insets(24));
        return page;
    }
}
