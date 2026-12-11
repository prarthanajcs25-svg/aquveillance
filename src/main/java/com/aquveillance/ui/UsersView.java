package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.Role;
import com.aquveillance.model.User;
import com.aquveillance.model.Volunteer;
import com.aquveillance.service.AppContext;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/** Administrators create accounts, change roles, reset passwords and disable or delete users. */
public class UsersView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public UsersView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Users"; }
    @Override public String getSubtitle() { return "Accounts, roles and access"; }
    @Override public String getSection() { return "ADMINISTRATION"; }
    @Override public Permission getPermission() { return Permission.MANAGE_USERS; }

    @Override
    public Node build() throws AquveillanceException {
        ObservableList<User> users = FXCollections.observableArrayList(ctx.users.findAll());
        ObservableList<Volunteer> volunteers = FXCollections.observableArrayList(ctx.volunteers.findAll());

        TableView<User> table = new TableView<>(users);
        table.getColumns().add(UiUtil.col("Name", (User u) -> u.getFullName(), 170));
        table.getColumns().add(UiUtil.col("Username", (User u) -> u.getUsername(), 120));
        table.getColumns().add(UiUtil.badgeColumn("Role", (User u) -> u.getRole().getLabel(),
                (User u) -> u.getRole().getColorHex(), 120));
        table.getColumns().add(UiUtil.badgeColumn("Status", (User u) -> u.isActive() ? "Active" : "Disabled",
                (User u) -> u.isActive() ? "#2e8b57" : "#78909c", 90));
        table.getColumns().add(UiUtil.col("Email", (User u) -> u.getEmail(), 170));
        table.getColumns().add(UiUtil.col("Last sign-in", (User u) -> u.getLastLogin() == null ? "Never" : u.getLastLogin().format(TIME), 150));
        table.setPrefHeight(360);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        HBox.setHgrow(table, Priority.ALWAYS);

        Button edit = new Button("Edit role / status");
        edit.setOnAction(UiUtil.safe(Permission.MANAGE_USERS, () -> {
            User sel = selected(table);
            if (sel == null) return;
            ComboBox<Role> role = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
            role.setValue(sel.getRole());
            ComboBox<Volunteer> vol = new ComboBox<>(volunteers);
            vol.setPromptText("Linked volunteer");
            for (Volunteer v : volunteers) if (sel.getVolunteerId() != null && v.getId() == sel.getVolunteerId()) vol.setValue(v);
            CheckBox active = new CheckBox("Account is active");
            active.setSelected(sel.isActive());
            TextField name = new TextField(sel.getFullName());
            GridPane g = new GridPane();
            g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(16));
            g.addRow(0, new Label("Full name"), name);
            g.addRow(1, new Label("Role"), role);
            g.addRow(2, new Label("Volunteer"), vol);
            g.addRow(3, new Label(""), active);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Edit " + sel.getUsername());
            dialog.getDialogPane().setContent(g);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            if (!dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) return;
            sel.setFullName(name.getText().trim());
            sel.setRole(role.getValue());
            sel.setVolunteerId(role.getValue() == Role.VOLUNTEER && vol.getValue() != null ? vol.getValue().getId() : null);
            sel.setActive(active.isSelected());
            ctx.auth.updateUser(sel);
            users.setAll(ctx.users.findAll());
        }));

        Button reset = new Button("Reset password");
        reset.setOnAction(UiUtil.safe(Permission.MANAGE_USERS, () -> {
            User sel = selected(table);
            if (sel == null) return;
            PasswordField pw = new PasswordField();
            pw.setPromptText("New password");
            GridPane g = new GridPane();
            g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(16));
            g.addRow(0, new Label("New password for " + sel.getUsername()), pw);
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Reset password");
            dialog.getDialogPane().setContent(g);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            if (!dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) return;
            ctx.auth.resetPassword(sel, pw.getText());
            UiUtil.info("Password updated. Share it with the user securely.");
        }));

        Button delete = new Button("Delete");
        delete.getStyleClass().add("danger-button");
        delete.setOnAction(UiUtil.safe(Permission.MANAGE_USERS, () -> {
            User sel = selected(table);
            if (sel != null && UiUtil.confirm("Delete the account '" + sel.getUsername() + "'?")) {
                ctx.auth.deleteUser(sel);
                users.setAll(ctx.users.findAll());
            }
        }));

        VBox tablePanel = new VBox(8, UiUtil.section("All accounts"), table, new HBox(8, edit, reset, delete));
        tablePanel.getStyleClass().add("panel");
        HBox.setHgrow(tablePanel, Priority.ALWAYS);

        // ---- create account ----
        TextField fullName = new TextField();
        fullName.setPromptText("Full name");
        TextField username = new TextField();
        username.setPromptText("Username");
        TextField email = new TextField();
        email.setPromptText("Email (optional)");
        ComboBox<Role> role = new ComboBox<>(FXCollections.observableArrayList(Role.values()));
        role.setValue(Role.INSPECTOR);
        ComboBox<Volunteer> volunteer = new ComboBox<>(volunteers);
        volunteer.setPromptText("Linked volunteer record");
        volunteer.setDisable(true);
        role.setOnAction(e -> volunteer.setDisable(role.getValue() != Role.VOLUNTEER));
        Label roleInfo = UiUtil.muted(Role.INSPECTOR.getDescription());
        role.setOnAction(e -> {
            volunteer.setDisable(role.getValue() != Role.VOLUNTEER);
            roleInfo.setText(role.getValue().getDescription());
        });
        PasswordField password = new PasswordField();
        password.setPromptText("Temporary password");
        Button create = new Button("Create account");
        create.getStyleClass().add("primary-button");
        create.setOnAction(UiUtil.safe(Permission.MANAGE_USERS, () -> {
            ctx.auth.createUser(username.getText(), fullName.getText(), email.getText(), role.getValue(),
                    volunteer.getValue() == null ? null : volunteer.getValue().getId(), password.getText());
            users.setAll(ctx.users.findAll());
            fullName.clear(); username.clear(); email.clear(); password.clear();
        }));

        VBox form = new VBox(8, UiUtil.section("Create account"), fullName, username, email, role, roleInfo, volunteer,
                password, create);
        form.getStyleClass().add("panel");
        form.setPrefWidth(300);
        form.setMinWidth(300);

        VBox page = new VBox(16, new HBox(16, tablePanel, form));
        page.setPadding(new Insets(24));
        return page;
    }

    private static User selected(TableView<User> table) {
        User sel = table.getSelectionModel().getSelectedItem();
        if (sel == null) UiUtil.error("Select a user in the table first.");
        return sel;
    }
}
