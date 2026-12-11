package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.User;
import com.aquveillance.service.AppContext;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/** Sign-in, citizen sign-up and first-run administrator setup, in one split-screen layout. */
public class LoginView {
    private final AppContext ctx;
    private final Consumer<User> onSuccess;
    private final StackPane cardHolder = new StackPane();

    public LoginView(AppContext ctx, Consumer<User> onSuccess) {
        this.ctx = ctx;
        this.onSuccess = onSuccess;
    }

    public Parent build(String notice, boolean firstSetup) {
        Label logo = UiUtil.avatar("A", "#1c93d4", 64);
        Label name = new Label("Aquveillance");
        name.getStyleClass().add("login-brand-name");
        Label tagline = new Label("Know your lakes. Protect them.");
        tagline.getStyleClass().add("login-tagline");
        VBox points = new VBox(12,
                point("Instant Water Quality Index for every reading"),
                point("Pollution alerts and incident tracking"),
                point("Cleanup tasks with volunteers and deadlines"),
                point("Restoration advice for every failing parameter"));
        Label footer = new Label("Urban Lake Water Quality Monitoring and Restoration Management");
        footer.getStyleClass().add("muted");
        footer.setWrapText(true);
        VBox brand = new VBox(18, logo, name, tagline, points, footer);
        brand.getStyleClass().add("login-brand");
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(60));
        brand.setPrefWidth(560);
        brand.setMinWidth(480);

        cardHolder.setPadding(new Insets(24));
        StackPane right = new StackPane(cardHolder);
        right.getStyleClass().add("login-right");
        HBox.setHgrow(right, Priority.ALWAYS);

        if (firstSetup) showSetup(); else showSignIn(notice);
        return new HBox(brand, right);
    }

    private Node point(String text) {
        Label tick = new Label("\u2713");
        tick.setStyle("-fx-text-fill: #1c93d4; -fx-font-weight: bold;");
        Label l = new Label(text);
        l.getStyleClass().add("login-point");
        l.setWrapText(true);
        return new HBox(10, tick, l);
    }

    // ---------------------------------------------------------------- sign in
    private void showSignIn(String notice) {
        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        Label error = errorLabel();
        if (notice != null && !notice.isEmpty()) show(error, notice);

        Button signIn = new Button("Sign in");
        signIn.getStyleClass().add("primary-button");
        signIn.setDefaultButton(true);
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(e -> {
            try {
                onSuccess.accept(ctx.auth.login(username.getText(), password.getText()));
            } catch (AquveillanceException ex) {
                show(error, ex.getMessage());
                password.clear();
            }
        });

        Hyperlink register = new Hyperlink("New here? Create a citizen account");
        register.setOnAction(e -> showRegister());

        cardHolder.getChildren().setAll(card("Welcome back", "Sign in to continue to Aquveillance.",
                field("Username", username), field("Password", password), error, signIn, register));
        username.requestFocus();
    }

    // ---------------------------------------------------------------- sign up
    private void showRegister() {
        TextField fullName = new TextField();
        fullName.setPromptText("Your full name");
        TextField username = new TextField();
        username.setPromptText("Choose a username");
        TextField email = new TextField();
        email.setPromptText("Email (optional)");
        PasswordField password = new PasswordField();
        password.setPromptText("At least 8 characters, letters and digits");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Repeat the password");
        Label error = errorLabel();

        Button create = new Button("Create account");
        create.getStyleClass().add("primary-button");
        create.setDefaultButton(true);
        create.setMaxWidth(Double.MAX_VALUE);
        create.setOnAction(e -> {
            if (!password.getText().equals(confirm.getText())) {
                show(error, "The two passwords do not match.");
                return;
            }
            try {
                ctx.auth.registerCitizen(username.getText(), fullName.getText(), email.getText(), password.getText());
                onSuccess.accept(ctx.auth.login(username.getText(), password.getText()));
            } catch (AquveillanceException ex) {
                show(error, ex.getMessage());
            }
        });
        Hyperlink back = new Hyperlink("Already have an account? Sign in");
        back.setOnAction(e -> showSignIn(null));

        cardHolder.getChildren().setAll(card("Create your account",
                "Citizen accounts can view lake health and report pollution.",
                field("Full name", fullName), field("Username", username), field("Email", email),
                field("Password", password), field("Confirm password", confirm), error, create, back));
        fullName.requestFocus();
    }

    // ---------------------------------------------------------------- first run
    private void showSetup() {
        TextField fullName = new TextField();
        fullName.setPromptText("Administrator's full name");
        TextField username = new TextField();
        username.setPromptText("e.g. admin");
        TextField email = new TextField();
        email.setPromptText("Email (optional)");
        PasswordField password = new PasswordField();
        password.setPromptText("At least 8 characters, letters and digits");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Repeat the password");
        Label error = errorLabel();

        Button create = new Button("Create administrator");
        create.getStyleClass().add("primary-button");
        create.setDefaultButton(true);
        create.setMaxWidth(Double.MAX_VALUE);
        create.setOnAction(e -> {
            if (!password.getText().equals(confirm.getText())) {
                show(error, "The two passwords do not match.");
                return;
            }
            try {
                ctx.auth.createFirstAdmin(username.getText(), fullName.getText(), email.getText(), password.getText());
                onSuccess.accept(ctx.auth.login(username.getText(), password.getText()));
            } catch (AquveillanceException ex) {
                show(error, ex.getMessage());
            }
        });

        cardHolder.getChildren().setAll(card("Welcome to Aquveillance",
                "First launch: create the administrator account. It can later add inspectors and volunteers.",
                field("Full name", fullName), field("Username", username), field("Email", email),
                field("Password", password), field("Confirm password", confirm), error, create));
        fullName.requestFocus();
    }

    // ---------------------------------------------------------------- helpers
    private VBox card(String title, String subtitle, Node... content) {
        Label t = new Label(title);
        t.getStyleClass().add("login-title");
        Label s = UiUtil.muted(subtitle);
        VBox box = new VBox(12, t, s);
        box.getChildren().addAll(content);
        box.getStyleClass().add("login-card");
        box.setMaxWidth(420);
        box.setMaxHeight(Region_USE_PREF);
        return box;
    }

    private static final double Region_USE_PREF = javafx.scene.layout.Region.USE_PREF_SIZE;

    private VBox field(String label, Node input) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, input);
    }

    private Label errorLabel() {
        Label l = new Label();
        l.getStyleClass().add("error-text");
        l.setWrapText(true);
        l.setVisible(false);
        l.setManaged(false);
        return l;
    }

    private void show(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }
}
