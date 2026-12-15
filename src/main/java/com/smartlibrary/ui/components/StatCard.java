package com.smartlibrary.ui.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class StatCard extends VBox {

    private final Label titleLabel;
    private final Label valueLabel;
    private final Label subtitleLabel;

    public StatCard(String title, String value, String subtitle, String accentColor) {
        this(title, value, subtitle, accentColor, null);
    }

    public StatCard(String title, String value, String subtitle, String accentColor, IconFactory.Icon icon) {
        getStyleClass().add("stat-card");
        setSpacing(8);
        HBox.setHgrow(this, Priority.ALWAYS);
        setMaxWidth(Double.MAX_VALUE);

        titleLabel = new Label(title);
        titleLabel.getStyleClass().add("stat-title");
        titleLabel.setWrapText(true);

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topRow.getChildren().addAll(titleLabel, spacer);

        if (icon != null) {
            Region glyph = IconFactory.create(icon, 15);
            if (accentColor != null && !accentColor.isBlank()) {
                glyph.setStyle(glyph.getStyle() + " -fx-background-color: " + accentColor + ";");
            }
            StackPane iconBadge = new StackPane(glyph);
            iconBadge.getStyleClass().add("stat-icon-box");
            topRow.getChildren().add(iconBadge);
        }

        valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");

        subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("stat-subtitle");
        subtitleLabel.setWrapText(true);
        VBox.setMargin(subtitleLabel, new Insets(1, 0, 0, 0));

        getChildren().addAll(topRow, valueLabel, subtitleLabel);
    }

    public void update(String value, String subtitle) {
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);
    }
}
