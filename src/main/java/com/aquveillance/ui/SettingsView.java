package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.User;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.Session;
import com.aquveillance.util.DBConnection;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;

/** Profile, password change and about information for the signed-in user. */
public class SettingsView extends BaseView {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public SettingsView(AppContext ctx) { super(ctx); }

    @Override public String getTitle() { return "Settings"; }
    @Override public String getSubtitle() { return "Your profile, password and access"; }
    @Override public String getSection() { return "ACCOUNT"; }
    @Override public Permission getPermission() { return null; }

    @Override
    public Node build() throws AquveillanceException {
        User me = Session.getUser();

        Label avatar = UiUtil.avatar(me.getInitials(), me.getRole().getColorHex(), 64);
        Label name = new Label(me.getFullName());
        name.getStyleClass().add("login-title");
        Label meta = UiUtil.muted("@" + me.getUsername() + (me.getEmail() == null ? "" : "  |  " + me.getEmail()));
        Label last = UiUtil.muted("Last sign-in: " + (me.getLastLogin() == null ? "this is your first sign-in" : me.getLastLogin().format(TIME)));
        VBox who = new VBox(4, name, UiUtil.badge(me.getRole().getLabel(), me.getRole().getColorHex()), meta, last);
        HBox head = new HBox(16, avatar, who);

        FlowPane perms = new FlowPane(8, 8);
        for (Permission p : Permission.values()) {
            if (me.getRole().can(p)) perms.getChildren().add(UiUtil.badge(p.name().replace('_', ' ').toLowerCase(), "#0b78b5"));
        }
        VBox profile = new VBox(12, UiUtil.section("Profile"), head, UiUtil.muted(me.getRole().getDescription()),
                UiUtil.section("What you can do"), perms);
        profile.getStyleClass().add("panel");
        HBox.setHgrow(profile, Priority.ALWAYS);

        PasswordField current = new PasswordField();
        current.setPromptText("Current password");
        PasswordField next = new PasswordField();
        next.setPromptText("New password (8+ characters, letters and digits)");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Repeat new password");
        Label message = new Label();
        message.setVisible(false);
        message.setManaged(false);
        message.setWrapText(true);
        Button save = new Button("Change password");
        save.getStyleClass().add("primary-button");
        save.setOnAction(e -> {
            try {
                if (!next.getText().equals(confirm.getText())) throw new AquveillanceException("The new passwords do not match.") { };
                ctx.auth.changePassword(me, current.getText(), next.getText());
                message.getStyleClass().setAll("label", "ok-text");
                message.setText("Password changed.");
                current.clear(); next.clear(); confirm.clear();
            } catch (AquveillanceException ex) {
                message.getStyleClass().setAll("label", "error-text");
                message.setText(ex.getMessage());
            }
            message.setVisible(true);
            message.setManaged(true);
        });
        VBox security = new VBox(10, UiUtil.section("Change password"), current, next, confirm, message, save);
        security.getStyleClass().add("panel");
        security.setPrefWidth(340);
        security.setMinWidth(340);

        VBox about = new VBox(6, UiUtil.section("About this app"),
                UiUtil.muted("Aquveillance 2.0  |  Urban Lake Water Quality Monitoring and Restoration Management"),
                UiUtil.muted("Database: " + DBConnection.describe().replaceAll("\\?.*", "")),
                UiUtil.muted("Passwords are stored as salted PBKDF2 hashes. You are signed out automatically after 15 minutes of inactivity."));
        about.getStyleClass().add("panel");

        VBox page = new VBox(16, new HBox(16, profile, security), about);
        page.setPadding(new Insets(24));
        return page;
    }
}
