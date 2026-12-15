package com.smartlibrary.ui.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeLineCap;

/**
 * Çalışma alanı anlık doluluk oranını dairesel halka şeklinde görselleştiren bileşen.
 */
public class OccupancyRing extends VBox {

    private final Arc progressArc = new Arc();
    private final Label percentLabel = new Label("%0");
    private final Label captionLabel = new Label("0 / 0 alan dolu");

    public OccupancyRing() {
        setAlignment(Pos.CENTER);
        setSpacing(10);

        double size = 128;
        double center = size / 2.0;
        double radius = 50;
        double stroke = 10;

        Circle track = new Circle(center, center, radius);
        track.setFill(Color.TRANSPARENT);
        track.setStroke(Color.web("#848B85", 0.22));
        track.setStrokeWidth(stroke);

        progressArc.setCenterX(center);
        progressArc.setCenterY(center);
        progressArc.setRadiusX(radius);
        progressArc.setRadiusY(radius);
        progressArc.setStartAngle(90);
        progressArc.setLength(0);
        progressArc.setType(ArcType.OPEN);
        progressArc.setFill(Color.TRANSPARENT);
        progressArc.setStroke(Color.web("#2D6A4F"));
        progressArc.setStrokeWidth(stroke);
        progressArc.setStrokeLineCap(StrokeLineCap.ROUND);
        progressArc.setVisible(false);

        Pane ringCanvas = new Pane(track, progressArc);
        ringCanvas.setMinSize(size, size);
        ringCanvas.setPrefSize(size, size);
        ringCanvas.setMaxSize(size, size);

        percentLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        StackPane ringPane = new StackPane(ringCanvas, percentLabel);
        ringPane.setMinSize(size, size);
        ringPane.setPrefSize(size, size);
        ringPane.setMaxSize(size, size);

        captionLabel.getStyleClass().add("stat-subtitle");
        getChildren().addAll(ringPane, captionLabel);
    }

    public void update(double ratePercent, int occupied, int total) {
        double clamped = Math.max(0, Math.min(100, ratePercent));
        progressArc.setVisible(clamped > 0);
        progressArc.setLength(-3.6 * clamped);
        if (clamped >= 80) {
            progressArc.setStroke(Color.web("#C44536"));
        } else if (clamped >= 50) {
            progressArc.setStroke(Color.web("#C67D30"));
        } else {
            progressArc.setStroke(Color.web("#2D6A4F"));
        }
        percentLabel.setText(String.format("%%%.0f", clamped));
        captionLabel.setText(occupied + " / " + total + " aktif alan şu an dolu");
    }
}
