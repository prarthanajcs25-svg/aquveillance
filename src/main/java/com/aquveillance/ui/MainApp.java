package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.User;
import com.aquveillance.service.AppContext;
import com.aquveillance.service.Session;
import com.aquveillance.util.DBConnection;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.InputEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MainApp extends Application {
    private static final double IDLE_MINUTES = 15;
    private static final String[] SECTIONS = {"OVERVIEW", "MONITORING", "RESPONSE", "ADMINISTRATION", "ACCOUNT"};

    private Stage stage;
    private AppContext ctx;
    private BorderPane content;
    private Label pageTitle;
    private Label pageSubtitle;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        try (Connection ignored = DBConnection.getConnection()) {
            // connection works
        } catch (SQLException e) {
            UiUtil.error("Cannot connect to the database.\n\nCheck db.properties (URL, user, password), make sure MySQL is "
                    + "running and sql/schema.sql has been executed.\n\nDetails: " + e.getMessage());
            Platform.exit();
            return;
        }
        ctx = new AppContext();
        stage.setTitle("Aquveillance - Urban Lake Water Quality Monitoring");
        stage.setMinWidth(1100);
        stage.setMinHeight(700);
        showLogin(null);
        stage.show();
    }

    // ------------------------------------------------------------------ login
    private void showLogin(String notice) {
        boolean firstSetup;
        try {
            firstSetup = ctx.auth.needsFirstSetup();
        } catch (AquveillanceException e) {
            UiUtil.error(e.getMessage() + "\n\nHave you run sql/schema.sql?");
            Platform.exit();
            return;
        }
        LoginView login = new LoginView(ctx, this::showShell);
        stage.setScene(styled(new Scene(login.build(notice, firstSetup), 1280, 800)));
    }

    private Scene styled(Scene scene) {
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        return scene;
    }

    // ------------------------------------------------------------------ shell
    private void showShell(User user) {
        List<BaseView> all = List.of(new DashboardView(ctx), new AnalyticsView(ctx), new LakesView(ctx),
                new ReadingsView(ctx), new RestorationView(ctx), new IncidentsView(ctx), new ReportIncidentView(ctx),
                new TasksView(ctx), new MyTasksView(ctx), new SimulatorView(ctx), new ReportsView(ctx),
                new UsersView(ctx), new ActivityView(ctx), new SettingsView(ctx));

        Label brand = new Label("Aquveillance");
        brand.getStyleClass().add("brand");
        Label tagline = new Label("Urban lake health monitor");
        tagline.getStyleClass().add("tagline");
        VBox sidebar = new VBox(4, brand, tagline);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(20, 12, 20, 12));

        VBox nav = new VBox(2);
        content = new BorderPane();
        ToggleGroup group = new ToggleGroup();
        BaseView first = null;
        ToggleButton firstButton = null;

        Map<String, List<BaseView>> bySection = new LinkedHashMap<>();
        for (String s : SECTIONS) bySection.put(s, new java.util.ArrayList<>());
        for (BaseView v : all) {
            if (v.isVisibleFor(user)) bySection.get(v.getSection()).add(v);
        }
        for (Map.Entry<String, List<BaseView>> e : bySection.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            Label header = new Label(e.getKey());
            header.getStyleClass().add("nav-section");
            nav.getChildren().add(header);
            for (BaseView view : e.getValue()) {
                ToggleButton button = new ToggleButton(view.getTitle());
                button.setToggleGroup(group);
                button.setMaxWidth(Double.MAX_VALUE);
                button.getStyleClass().add("nav-button");
                button.setOnAction(ev -> show(view));
                nav.getChildren().add(button);
                if (first == null) { first = view; firstButton = button; }
            }
        }
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) old.setSelected(true);   // always keep one screen selected
        });

        ScrollPane navScroll = new ScrollPane(nav);
        navScroll.setFitToWidth(true);
        navScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        navScroll.getStyleClass().add("nav-scroll");
        VBox.setVgrow(navScroll, Priority.ALWAYS);
        Label footer = new Label("\u25CF Database connected");
        footer.getStyleClass().add("footer");
        footer.setWrapText(true);
        sidebar.getChildren().addAll(navScroll, footer);

        BorderPane root = new BorderPane();
        root.setLeft(sidebar);
        root.setTop(header(user));
        root.setCenter(content);

        Scene scene = styled(new Scene(root, 1280, 800));
        stage.setScene(scene);
        installIdleTimeout(scene);

        if (firstButton != null) {
            firstButton.setSelected(true);
            show(first);
        }
    }

    private Node header(User user) {
        pageTitle = new Label();
        pageTitle.getStyleClass().add("page-title");
        pageSubtitle = new Label();
        pageSubtitle.getStyleClass().add("muted");
        VBox titles = new VBox(2, pageTitle, pageSubtitle);

        Label connected = UiUtil.badge("\u25CF Connected", "#2e8b57");
        Label role = UiUtil.badge(user.getRole().getLabel(), user.getRole().getColorHex());
        Label avatar = UiUtil.avatar(user.getInitials(), user.getRole().getColorHex(), 38);
        Label name = new Label(user.getFullName());
        name.getStyleClass().add("user-name");
        Label username = new Label("@" + user.getUsername());
        username.getStyleClass().add("muted");
        VBox who = new VBox(0, name, username);

        Button signOut = new Button("Sign out");
        signOut.setOnAction(e -> {
            ctx.auth.logout();
            showLogin(null);
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(12, titles, spacer, connected, role, avatar, who, signOut);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("header-bar");
        return bar;
    }

    private void show(BaseView view) {
        pageTitle.setText(view.getTitle());
        pageSubtitle.setText(view.getSubtitle());
        Node node;
        try {
            node = view.build();
        } catch (Exception e) {
            Label problem = new Label("Could not load " + view.getTitle() + ": " + e.getMessage());
            problem.setPadding(new Insets(24));
            node = problem;
        }
        ScrollPane scroll = new ScrollPane(node);
        scroll.setFitToWidth(true);
        content.setCenter(scroll);
    }

    /** Signs the user out after a period without any mouse or keyboard activity. */
    private void installIdleTimeout(Scene scene) {
        PauseTransition idle = new PauseTransition(Duration.minutes(IDLE_MINUTES));
        idle.setOnFinished(e -> {
            if (Session.isSignedIn()) {
                ctx.auth.logout();
                showLogin("You were signed out after " + (int) IDLE_MINUTES + " minutes of inactivity.");
            }
        });
        scene.addEventFilter(InputEvent.ANY, e -> idle.playFromStart());
        idle.play();
    }

    public static void main(String[] args) { launch(args); }
}
