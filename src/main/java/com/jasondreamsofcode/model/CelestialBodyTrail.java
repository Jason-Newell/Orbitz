package com.jasondreamsofcode.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.DoubleUnaryOperator;

import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Polyline;

public final class CelestialBodyTrail {

  private static final int DEFAULT_MAX_POINTS = 5000;
  private static final double DEFAULT_MIN_SCREEN_STEP = 0.5;
  private static final double DEFAULT_STROKE_WIDTH = 1.0;
  private static final double DEFAULT_OPACITY = 0.8;
  private static final Color DEFAULT_STROKE_COLOR = Color.gray(0.7, DEFAULT_OPACITY);


  private final Polyline polyline = new Polyline();
  private final Deque<double[]> worldPoints = new ArrayDeque<>();
  private final Deque<Double> segmentPixels = new ArrayDeque<>();

  private final double minScreenStep;
  private final int maxPoints;
  private double totalLengthPixels;
  private double[] lastScreenPoint;

  public CelestialBodyTrail() { this(DEFAULT_MIN_SCREEN_STEP, DEFAULT_MAX_POINTS, DEFAULT_STROKE_WIDTH, DEFAULT_STROKE_COLOR, DEFAULT_OPACITY); }
  public CelestialBodyTrail(double minScreenStep, int maxPoints, double strokeWidth, Color strokeColor, double opacity) {
    this.minScreenStep = minScreenStep;
    this.maxPoints = maxPoints;
    this.polyline.setStrokeWidth(strokeWidth);
    this.polyline.setMouseTransparent(true);
    this.polyline.setOpacity(opacity);
    this.polyline.setStroke(strokeColor);
  }

  public boolean append(Vector3D worldPos, double screenX, double screenY, double targetLengthPixels) {
    Objects.requireNonNull(worldPos, "worldPos");

    if (lastScreenPoint != null) {
      double dx = Math.abs(screenX - lastScreenPoint[0]);
      double dy = Math.abs(screenY - lastScreenPoint[1]);
      if (dx <= minScreenStep && dy <= minScreenStep) {
        ensureSeed(worldPos, screenX, screenY);
        return false;
      }
      double seg = Math.hypot(dx, dy);
      segmentPixels.addLast(seg);
      totalLengthPixels += seg;
    } else {
      totalLengthPixels = 0;
    }

    worldPoints.addLast(copy(worldPos));
    polyline.getPoints().addAll(screenX, screenY);
    lastScreenPoint = new double[] {screenX, screenY};
    enforceLimits(targetLengthPixels);
    return true;
  }

  public void rebuildPolyline(DoubleUnaryOperator worldToScreenX, DoubleUnaryOperator worldToScreenY) {
    Objects.requireNonNull(worldToScreenX, "worldToScreenX");
    Objects.requireNonNull(worldToScreenY, "worldToScreenY");

    polyline.getPoints().clear();
    segmentPixels.clear();
    totalLengthPixels = 0;
    lastScreenPoint = null;

    double[] prev = null;
    for (double[] world : worldPoints) {
      double sx = worldToScreenX.applyAsDouble(world[0]);
      double sy = worldToScreenY.applyAsDouble(world[1]);
      polyline.getPoints().addAll(sx, sy);

      if (prev != null) {
        double seg = Math.hypot(sx - prev[0], sy - prev[1]);
        segmentPixels.addLast(seg);
        totalLengthPixels += seg;
      }
      prev = new double[] {sx, sy};
    }
    lastScreenPoint = prev;
  }

  public void clear() {
    worldPoints.clear();
    segmentPixels.clear();
    polyline.getPoints().clear();
    totalLengthPixels = 0;
    lastScreenPoint = null;
  }

  public void setStrokeFrom(Paint source, double opacityFallback) {
    if (source instanceof Color) {
      Color c = (Color) source;
      polyline.setStroke(Color.color(c.getRed(), c.getGreen(), c.getBlue(), polyline.getOpacity()));
    } else {
      polyline.setStroke(Color.gray(0.7, opacityFallback));
    }
  }

  public Polyline getPolyline() {
    return polyline;
  }

  public Deque<double[]> getWorldPoints() {
    return worldPoints;
  }

  public double getTotalLengthPixels() {
    return totalLengthPixels;
  }

  private void ensureSeed(Vector3D worldPos, double screenX, double screenY) {
    if (worldPoints.isEmpty()) {
      worldPoints.addLast(copy(worldPos));
      polyline.getPoints().addAll(screenX, screenY);
      lastScreenPoint = new double[] {screenX, screenY};
    }
  }

  private void enforceLimits(double targetLengthPixels) {
    while (needsTrim(targetLengthPixels)) {
      worldPoints.removeFirst();
      if (polyline.getPoints().size() >= 2) {
        polyline.getPoints().remove(0, 2);
      }
      if (!segmentPixels.isEmpty()) {
        totalLengthPixels -= segmentPixels.removeFirst();
        totalLengthPixels = Math.max(0, totalLengthPixels);
      }
    }
  }

  private boolean needsTrim(double targetLengthPixels) {
    boolean lengthExceeded = targetLengthPixels > 0 && totalLengthPixels > targetLengthPixels;
    boolean pointsExceeded = maxPoints > 0 && worldPoints.size() > maxPoints;
    return (lengthExceeded || pointsExceeded) && worldPoints.size() >= 2;
  }

  private static double[] copy(Vector3D v) {
    return new double[] {v.getX(), v.getY(), v.getZ()};
  }
}