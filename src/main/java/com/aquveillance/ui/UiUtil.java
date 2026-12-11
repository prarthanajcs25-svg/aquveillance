package com.aquveillance.ui;

import com.aquveillance.exceptions.AquveillanceException;
import com.aquveillance.model.Permission;
import com.aquveillance.model.QualityGrade;
import com.aquveillance.service.Session;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.function.Function;

/** Small helpers shared by every screen. */
public final class UiUtil {
    private UiUtil() { }

    /** An action that may throw checked exceptions (JDBC, validation, access control...). */
    @FunctionalInterface
    public interface Action { void run() throws Exception; }

    /** Wraps an Action so exceptions become friendly dialogs instead of crashing the UI thread. */
    public static EventHandler<ActionEvent> safe(Action action) {
        return event -> {
            try {
                action.run();
            } catch (AquveillanceException e) {
                error(e.getMessage());
            } catch (Exception e) {
                error("Unexpected error: " + e);
            }
        };
    }

    /** Same, but first checks that the signed-in user's role allows the action. */
    public static EventHandler<ActionEvent> safe(Permission required, Action action) {
        return safe(() -> {
            Session.require(required);
            action.run();
        });
    }

    /** Hides a control (and frees its space) when the signed-in user lacks the permission. */
    public static <T extends Node> T guard(T node, Permission required) {
        boolean allowed = Session.can(required);
        node.setVisible(allowed);
        node.setManaged(allowed);
        return node;
    }

    public static void error(String message) {
        Alert a = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        a.setHeaderText("Please check");
        a.showAndWait();
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    public static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }

    /** Generic column factory: shows whatever the getter returns as text ("-" for null). */
    public static <T> TableColumn<T, String> col(String title, Function<T, Object> getter, double width) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cd -> {
            Object value = getter.apply(cd.getValue());
            return new SimpleStringProperty(value == null ? "-" : value.toString());
        });
        column.setPrefWidth(width);
        return column;
    }

    /** Column that shows a coloured pill (grade, status, priority, role...). */
    public static <T> TableColumn<T, T> badgeColumn(String title, Function<T, String> text,
                                                    Function<T, String> color, double width) {
        TableColumn<T, T> column = new TableColumn<>(title);
        column.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue()));
        column.setCellFactory(c -> new TableCell<T, T>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    setText(null);
                    setGraphic(badge(text.apply(item), color.apply(item)));
                }
            }
        });
        column.setPrefWidth(width);
        return column;
    }

    public static Label badge(String text, String colorHex) {
        Label l = new Label(text);
        l.setStyle("-fx-background-color: " + tint(colorHex, 0.14) + "; -fx-text-fill: " + colorHex
                + "; -fx-font-weight: bold; -fx-background-radius: 999; -fx-padding: 2 10; -fx-font-size: 12px;");
        return l;
    }

    /** "#1c93d4" + 0.14 -> "rgba(28,147,212,0.14)" */
    public static String tint(String colorHex, double alpha) {
        Color c = Color.web(colorHex);
        return String.format("rgba(%d,%d,%d,%.2f)", (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255), (int) Math.round(c.getBlue() * 255), alpha);
    }

    public static Label avatar(String initials, String colorHex, double size) {
        Label l = new Label(initials);
        l.setMinSize(size, size);
        l.setPrefSize(size, size);
        l.setMaxSize(size, size);
        l.setAlignment(javafx.geometry.Pos.CENTER);
        l.setStyle("-fx-background-radius: 999; -fx-background-color: " + tint(colorHex, 0.16) + "; -fx-text-fill: "
                + colorHex + "; -fx-font-weight: bold; -fx-font-size: " + (int) (size * 0.38) + "px;");
        return l;
    }

    public static TextField searchField(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.setPrefWidth(280);
        return f;
    }

    public static VBox card(String title, String value, String colorHex) {
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        Label v = new Label(value);
        v.getStyleClass().add("card-value");
        v.setStyle("-fx-text-fill: " + colorHex + ";");
        VBox box = new VBox(4, t, v);
        box.getStyleClass().add("card");
        box.setMinWidth(190);
        return box;
    }

    public static Label section(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        return l;
    }

    public static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        return l;
    }

    public static String gradeColor(QualityGrade grade) {
        return grade == null ? "#78909c" : grade.getColorHex();
    }
}
