package com.smartlibrary.ui.components;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Avatar monogramı, kategori renk paleti ve yumuşak görünüm geçişleri için yardımcı sınıf.
 */
public final class UiHelper {

    private static final String[] CATEGORY_PALETTE = {
            "#1E4D3B",
            "#25637A",
            "#C67D30",
            "#6B4C9A",
            "#B5503C",
            "#3B6E5C"
    };

    private static final Set<String> HONORIFICS = Set.of(
            "dr.", "dr", "prof.", "prof", "doç.", "doç", "sayın", "mr.", "mrs.", "ms."
    );

    private UiHelper() {
    }

    public static String extractInitials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] rawTokens = fullName.trim().split("\\s+");
        List<String> tokens = new ArrayList<>();
        for (String token : rawTokens) {
            if (!token.isEmpty() && !HONORIFICS.contains(token.toLowerCase(Locale.ROOT))) {
                tokens.add(token);
            }
        }
        if (tokens.isEmpty()) {
            tokens = List.of(rawTokens);
        }
        if (tokens.size() == 1) {
            String single = tokens.get(0);
            if (single.length() >= 2) {
                return single.substring(0, 2).toUpperCase(new Locale("tr", "TR"));
            }
            return single.substring(0, 1).toUpperCase(new Locale("tr", "TR"));
        }
        String first = tokens.get(0).substring(0, 1);
        String last = tokens.get(tokens.size() - 1).substring(0, 1);
        return (first + last).toUpperCase(new Locale("tr", "TR"));
    }

    public static String categoryAccentColor(String category) {
        if (category == null || category.isBlank()) {
            return CATEGORY_PALETTE[0];
        }
        int idx = Math.floorMod(category.trim().toLowerCase(Locale.ROOT).hashCode(), CATEGORY_PALETTE.length);
        return CATEGORY_PALETTE[idx];
    }

    public static StackPane createAvatar(String fullName, double size) {
        StackPane circle = new StackPane();
        circle.getStyleClass().add("avatar-circle");
        circle.setMinSize(size, size);
        circle.setPrefSize(size, size);
        circle.setMaxSize(size, size);

        Label label = new Label(extractInitials(fullName));
        label.getStyleClass().add("avatar-text");
        label.setStyle("-fx-font-size: " + Math.max(10, Math.round(size * 0.36)) + "px;");
        circle.getChildren().add(label);
        return circle;
    }

    public static void animateEntrance(Node node) {
        if (node == null) {
            return;
        }
        node.setOpacity(0);
        node.setTranslateY(8);

        FadeTransition fade = new FadeTransition(Duration.millis(160), node);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(160), node);
        slide.setFromY(8);
        slide.setToY(0);

        new ParallelTransition(fade, slide).play();
    }
}
