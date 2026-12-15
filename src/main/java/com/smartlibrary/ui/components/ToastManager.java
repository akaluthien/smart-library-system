package com.smartlibrary.ui.components;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Ekranı kilitlemeden sağ alt köşede kayan modern bildirim kartları gösterir.
 */
public final class ToastManager {

    public enum ToastType {
        SUCCESS("toast-success", IconFactory.Icon.CHECK, "icon-success"),
        INFO("toast-info", IconFactory.Icon.INFO, "icon-accent"),
        WARNING("toast-warning", IconFactory.Icon.WARNING, "icon-amber"),
        ERROR("toast-error", IconFactory.Icon.ERROR, "icon-danger");

        private final String styleClass;
        private final IconFactory.Icon icon;
        private final String iconColorClass;

        ToastType(String styleClass, IconFactory.Icon icon, String iconColorClass) {
            this.styleClass = styleClass;
            this.icon = icon;
            this.iconColorClass = iconColorClass;
        }
    }

    private static final int MAX_TOASTS = 4;
    private static VBox container;

    private ToastManager() {
    }

    public static void init(VBox overlayContainer) {
        container = overlayContainer;
    }

    public static void showSuccess(String title, String message) {
        show(ToastType.SUCCESS, title, message);
    }

    public static void showSuccess(String message) {
        show(ToastType.SUCCESS, "Başarılı", message);
    }

    public static void showInfo(String title, String message) {
        show(ToastType.INFO, title, message);
    }

    public static void showWarning(String title, String message) {
        show(ToastType.WARNING, title, message);
    }

    public static void showError(String title, String message) {
        show(ToastType.ERROR, title, message);
    }

    private static void show(ToastType type, String title, String message) {
        if (container == null) {
            return;
        }
        Runnable task = () -> addToastCard(type, title, message);
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    private static void addToastCard(ToastType type, String title, String message) {
        if (container == null) {
            return;
        }
        while (container.getChildren().size() >= MAX_TOASTS) {
            container.getChildren().remove(0);
        }

        HBox card = new HBox(10);
        card.getStyleClass().addAll("toast-card", type.styleClass);
        card.setAlignment(Pos.TOP_LEFT);
        card.setMaxWidth(360);
        card.setMinWidth(280);

        Region icon = IconFactory.create(type.icon, 16, type.iconColorClass);
        VBox iconWrap = new VBox(icon);
        iconWrap.setPadding(new javafx.geometry.Insets(2, 0, 0, 0));

        VBox textBox = new VBox(2);
        HBox.setHgrow(textBox, Priority.ALWAYS);
        Label titleLbl = new Label(title != null ? title : "");
        titleLbl.getStyleClass().add("toast-title");
        titleLbl.setWrapText(true);
        textBox.getChildren().add(titleLbl);

        if (message != null && !message.isBlank()) {
            Label msgLbl = new Label(message);
            msgLbl.getStyleClass().add("toast-message");
            msgLbl.setWrapText(true);
            textBox.getChildren().add(msgLbl);
        }

        Button closeBtn = new Button();
        closeBtn.setGraphic(IconFactory.create(IconFactory.Icon.CLOSE, 12));
        closeBtn.setStyle("-fx-background-color: transparent; -fx-padding: 2; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dismiss(card));

        card.getChildren().addAll(iconWrap, textBox, closeBtn);
        card.setOpacity(0);
        card.setTranslateY(14);
        container.getChildren().add(card);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), card);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(180), card);
        slideIn.setFromY(14);
        slideIn.setToY(0);
        fadeIn.play();
        slideIn.play();

        double holdSeconds = (message != null && message.length() > 60) ? 4.5 : 3.4;
        PauseTransition timer = new PauseTransition(Duration.seconds(holdSeconds));
        timer.setOnFinished(e -> dismiss(card));
        timer.play();
    }

    private static void dismiss(HBox card) {
        if (container == null || !container.getChildren().contains(card)) {
            return;
        }
        FadeTransition fadeOut = new FadeTransition(Duration.millis(160), card);
        fadeOut.setFromValue(card.getOpacity());
        fadeOut.setToValue(0);
        fadeOut.setOnFinished(e -> {
            if (container != null) {
                container.getChildren().remove(card);
            }
        });
        fadeOut.play();
    }
}
