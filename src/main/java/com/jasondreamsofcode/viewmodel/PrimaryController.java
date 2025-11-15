package com.jasondreamsofcode.viewmodel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import com.jasondreamsofcode.App;
import com.jasondreamsofcode.model.CelestialBody;
import com.jasondreamsofcode.model.UniversalGravitySimulator;
import com.jasondreamsofcode.model.Vector3D;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polyline;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.scene.transform.Affine;

public class PrimaryController {
  @FXML private Pane simulatorPane;
  @FXML private StackPane simulatorWrapper;
  @FXML private HBox mainHBox;
  // Inject the included controller via fx:id + "Controller"
  @FXML private CelestialTableController celestialTableViewController;
  @FXML private TextField nameInput, massInput,
                          positionInputX, positionInputY, positionInputZ,
                          velocityInputX, velocityInputY, velocityInputZ;
  @FXML private Text statusMsgText, currentDistanceText, currentPositionText, currentVelocityText,
                     currentVelocityAngleText, currentForceText, currentScreenPositionText;
  @FXML private Button addCelestialBtn, startSimBtn, stopSimBtn;
  @FXML private Text elapsedTimeText;

  private UniversalGravitySimulator simulator;
  private double simulatorPaneCenterX, simulatorPaneCenterY;

  // camera (real world coordinates -> screen pixels)
  private double metersPerPixel = 900_000_000.0; // initial scale: 900 million meters per pixel
  private final double initialMetersPerPixel = metersPerPixel;
  private double offsetX = 0.0, offsetY = 0.0;   // pan (pixels)

  // celestrial body trails
  private Canvas trailCanvas;
  private GraphicsContext trailGc;

  private final Map<CelestialBody, Deque<double[]>> trailWorldPts = new HashMap<>();
  private final Map<CelestialBody, Integer> trailLen = new HashMap<>();

  /* remove while testing
  private final Map<CelestialBody, Deque<Vector3D>> trails = new HashMap<>();         // a trail is a deque of world-space points
  private final Map<CelestialBody, Deque<Double>> trailSegMeters = new HashMap<>();   // to track lengths of segments in meters
  */
  private final Map<CelestialBody, Double> trailLenMeters = new HashMap<>();          // total length of trail in meters
  
  private final Map<CelestialBody, Polyline> trailPolylines = new HashMap<>();        // a polyline connecting the screen-space points from the trails deque
  
  private static final int MAX_TRAIL_POINTS = 10000;  // hard limit to prevent runaway memory usage
  private static final double MIN_RENDER_DISTANCE_PX = 5.0 ;// minimum distance in pixels to render a body or trail segment
  private double trailOpacity = 0.5;

  // attempting to use transforms on trails to improve performance
  private final Map<CelestialBody, Affine> trailTransforms = new HashMap<>();
  private double lastMetersPerPixel = metersPerPixel;
  private double lastOffsetX = offsetX;
  private double lastOffsetY = offsetY;
  
  private Circle sunCircle; // track the Sun node
  private final Map<CelestialBody, Double> initialRadii = new HashMap<>(); // initial graphic radii of bodies for scaling

  // elapsed time tracking
  private static final long HOURS_PER_DAY = 24;
  private static final long HOURS_PER_WEEK = HOURS_PER_DAY * 7;
  private static final long HOURS_PER_MONTH = HOURS_PER_DAY * 30;
  private static final long HOURS_PER_YEAR = HOURS_PER_DAY * 365;


  /* depreciated in favor of full vector usage.  keeping incase I add polar option later 
  @FXML
  private void addCelestialBodyPolar() {
    String name = nameInput.getText();
    double mBody = Double.parseDouble(massInput.getText());
    double initR = Double.parseDouble(distanceInput.getText());
    double initV = Double.parseDouble(velocityInput.getText());
    double initVA = Double.parseDouble(velocityAngleInput.getText()); 
    double initTheta = Math.toRadians(Double.parseDouble(angleInput.getText()));
 

    //addCelestialBtn.setDisable(true);
    simulator.addBodyPolar(name, mBody, initR, initV, initTheta, initVA);
    statusMsgText.setText("Text body added!");
  }
  */

  @FXML
  private void addCelestialBody() {
    String name = nameInput.getText();
    double mBody = Double.parseDouble(massInput.getText());
    double px = Double.parseDouble(positionInputX.getText());
    double py = Double.parseDouble(positionInputY.getText());
    double pz = Double.parseDouble(positionInputZ.getText());
    double vx = Double.parseDouble(velocityInputX.getText());
    double vy = Double.parseDouble(velocityInputY.getText());
    double vz = Double.parseDouble(velocityInputZ.getText());

    simulator.addBodyCartesian(name, mBody, px, py, pz, vx, vy, vz);
    statusMsgText.setText("Celestial body added! (" + name + ")");
  }

  @FXML
  public void updateBodyProperties(CelestialBody body, CelestialBody theSun) {
    // hook for on-screen stats if needed
  }

  // Draw body + append trail on the canvas
  private void drawBody(CelestialBody body) {
    Circle bodyGraphic = body.graphic;

    if (!body.isShouldRender()) {
      bodyGraphic.setVisible(false);
      return;
    }

    bodyGraphic.setVisible(true);

    if (!initialRadii.containsKey(body)) {
      initialRadii.put(body, bodyGraphic.getRadius());
    }

    double screenX = worldToScreenX(body.physicsState.getPosition().getX());
    double screenY = worldToScreenY(body.physicsState.getPosition().getY());
    boolean withinBounds = true; //isWithinView(screenX, screenY);

    if (!simulatorPane.getChildren().contains(bodyGraphic) && withinBounds) simulatorPane.getChildren().add(bodyGraphic);
    if (simulatorPane.getChildren().contains(bodyGraphic) && !withinBounds) simulatorPane.getChildren().remove(bodyGraphic);

    if (sunCircle != null) { sunCircle.toFront(); }

    // render body
    bodyGraphic.setCenterX(screenX);
    bodyGraphic.setCenterY(screenY);
    updateElapsedTimeDisplay(); // TODO: move out drawBody(). should be called once per sim step, not per body

    // Trail using Polyline (retained mode)
    if (withinBounds) {
      Vector3D worldPos = body.physicsState.getPosition();
      //Deque<Vector3D> dq = trails.computeIfAbsent(body, k -> new ArrayDeque<>());
      Deque<double[]> dq = trailWorldPts.computeIfAbsent(body, k -> new ArrayDeque<>());
      //Vector3D prevWorld = dq.peekLast();
      double[] prevWorldPos = dq.peekLast();
      double[] screenDiff = new double[] {0, 0, 0};
      double minStep = MIN_RENDER_DISTANCE_PX;

      // calculate screen space difference from last point
      if (prevWorldPos != null) {
        double diffX = Math.abs(metersToPixel(worldPos.getX() - prevWorldPos[0]));
        double diffY = Math.abs(metersToPixel(worldPos.getY() - prevWorldPos[1]));
       //double diffZ = metersToPixel(worldPos.getZ() - prevWorld.getZ()); /* keep for future 3D implementation */
        screenDiff = new double[] {diffX, diffY, 0};
      }

      // only add point if moved enough in screen space
      if (screenDiff[0] <= minStep && screenDiff[1] <= minStep) {
        // before exiting, make sure at least one point exists
        if (prevWorldPos == null) dq.addLast(new double[] {worldPos.getX(), worldPos.getY(), worldPos.getZ()});
        
        return;
      }

      //dq.addLast(new Vector3D(worldPos.getX(), worldPos.getY(), worldPos.getZ())); // add the new world point
      dq.addLast(new double[] {worldPos.getX(), worldPos.getY(), worldPos.getZ()}); // add the new world point
      Polyline pl = trailPolylines.computeIfAbsent(body, k -> {
        Polyline np = new Polyline();
        np.setStrokeWidth(1.0);
        Paint fill = bodyGraphic.getFill();
        if (fill instanceof Color) {
          Color c = (Color) fill;
          np.setStroke(Color.color(c.getRed(), c.getGreen(), c.getBlue(), trailOpacity));
        } else {
          np.setStroke(Color.gray(0.7, 0.8));
        }
        np.setMouseTransparent(true);
        simulatorPane.getChildren().add(0, np);
        return np;
      });

      // Append new screen point
      pl.getPoints().addAll(screenX, screenY);

      // Update world-length bookkeeping (meters)
      /*
      Deque<Double> segs = trailSegMeters.computeIfAbsent(body, k -> new ArrayDeque<>());
      double totalLen = trailLenMeters.getOrDefault(body, 0.0);
      if (prevWorld != null) {
        double dx = worldPos.getX() - prevWorld.getX();
        double dy = worldPos.getY() - prevWorld.getY();
        double dz = worldPos.getZ() - prevWorld.getZ();
        double seg = Math.sqrt(dx*dx + dy*dy + dz*dz);
        segs.addLast(seg);
        totalLen += seg;
      }
      */

      // update trail length in pixels
      //int totalLen = trailLen.getOrDefault(body, 0);
      double totalLen = trailLenMeters.getOrDefault(body, 0.0);
      //int distancePixels = 0;
      double distancePixels = 0;
      if (prevWorldPos != null) {
        //double dx = screenX - worldToScreenX(prevWorldPos[0]);
        //double dy = screenY - worldToScreenY(prevWorldPos[1]);
        //double dz = 0; // keep for future 3D implementation
        //int distancePixels = (int) Math.sqrt(dx*dx + dy*dy);
        //distancePixels = (int) Math.sqrt(screenDiff[0]*screenDiff[0] + screenDiff[1]*screenDiff[1]);
        distancePixels = Math.sqrt(screenDiff[0]*screenDiff[0] + screenDiff[1]*screenDiff[1]);
        totalLen += distancePixels;
      }

      // Target: half-circumference (meters). For circle: π·r
      double r = body.getDistance();  // distance to origin in meters
      //int targetLen = (int) metersToPixel(Math.PI * r); // arc length of half circumference in pixels
      double targetLen = metersToPixel(Math.PI * r); // arc length of half circumference in pixels

      // enforce by pixel length
      //while (totalLen > targetLen && !segs.isEmpty() && dq.size() >= 2) {
      while (totalLen > targetLen && dq.size() >= 2) {
        dq.removeFirst();  // drop oldest world point
        totalLen -= distancePixels; // shrink total length
        if (pl.getPoints().size() >= 2) {
          pl.getPoints().remove(0, 2);  // drop oldest screen (x,y)
        }
      }
      trailLenMeters.put(body, totalLen);
      //trailLen.put(body, totalLen);
      if ("Jupiter".equals(body.getName())) {
        System.out.println("Jupiter trail len: " + totalLen + " / " + targetLen + " pixels, points: " + dq.size() + ", graphic screenXY: (" + screenX + ", " + screenY + ")");
      }

      // Optional hard safety cap
      /*
      if (dq.size() > MAX_TRAIL_POINTS) {
        dq.removeFirst();
        if (!segs.isEmpty()) {
          totalLen -= segs.removeFirst();
          trailLenMeters.put(body, totalLen);
        }
        if (pl.getPoints().size() >= 2) {
          pl.getPoints().remove(0, 2);
        }
      }
      */
    }
  }

  @FXML
  public void stopSimulation() {
    simulator.stop();
    startSimBtn.setDisable(false);
    stopSimBtn.setDisable(true);
  }

  @FXML
  public void startSimulation() {
    System.out.println("From start btn 1: " + this.simulatorPaneCenterX + ", " + this.simulatorPaneCenterY);
    simulator.resetElapsedTime();
    updateElapsedTimeDisplay();
    simulator.start();
    startSimBtn.setDisable(true);
    stopSimBtn.setDisable(false);
    System.out.println("From start btn 2: " + this.simulatorPaneCenterX + ", " + this.simulatorPaneCenterY);
  }

  private void initSimulator() {
    simulator = App.getSimulator();

    simulator.addBodyCalculationListener((CelestialBody body) -> drawBody(body));

    simulator.addRemoveBodyListener((CelestialBody body) -> {
      simulatorPane.getChildren().remove(body.graphic);
      //trails.remove(body);
      trailWorldPts.remove(body);
      //this.trailLen.remove(body);
      this.trailLenMeters.remove(body);

      // remove polyline trail node if present
      Polyline pl = trailPolylines.remove(body);
      if (pl != null) simulatorPane.getChildren().remove(pl);
      
      requestRedrawAll();
    });

    // populate radius map for existing bodies
    for (CelestialBody body : simulator.bodies) {
      initialRadii.put(body, body.graphic.getRadius());
    }

    initCanvas(); // must come before adding the Sun so trails are behind
    initSun();
    initCameraControls();
    updateElapsedTimeDisplay();
  
    Platform.runLater(new Runnable() {
      @Override
      public void run() {
        // init pane center values
        simulatorPaneCenterX = simulatorPane.getWidth() / 2.0;
        simulatorPaneCenterY = simulatorPane.getHeight() / 2.0;

        // draw all bodies to the screen for the first time
        for (CelestialBody body : simulator.bodies) {
          if (body.isShouldRender()) drawBody(body);
        }
      }
    });

  }

  private void initCanvas() {
    // set simulator wrapper max width to 75% of primary pane width
    simulatorWrapper.maxWidthProperty().bind(mainHBox.widthProperty().multiply(0.75));

    // set up trail canvas
    trailCanvas = new Canvas(Math.max(1, simulatorPane.getWidth()), Math.max(1, simulatorPane.getHeight()));
    trailGc = trailCanvas.getGraphicsContext2D();
    trailGc.setLineWidth(1.0);
    trailGc.setStroke(Color.gray(0.7, 0.8));

    // Put canvas at the back so bodies/Sun render above
    simulatorPane.getChildren().add(0, trailCanvas);

    // Resize canvas with pane
    trailCanvas.widthProperty().bind(simulatorPane.widthProperty());
    trailCanvas.heightProperty().bind(simulatorPane.heightProperty());

    // Redraw trails on size changes
    simulatorPane.widthProperty().addListener((obs, ov, nv) -> requestRedrawAll());
    simulatorPane.heightProperty().addListener((obs, ov, nv) -> requestRedrawAll());
  }

  private void initSun() {
    sunCircle = new Circle(25);
    RadialGradient sunFill = new RadialGradient(
      0, 0, 0.5, 0.5, 1.0, true, CycleMethod.NO_CYCLE,
      new Stop(0.0, Color.rgb(255, 192, 7)),
      new Stop(0.25, Color.rgb(232, 179, 2)),
      new Stop(0.55, Color.rgb(238, 237, 130)),
      new Stop(0.90, Color.rgb(238, 237, 130, 0.10))
    );
    sunCircle.setFill(sunFill);
    simulatorPane.getChildren().add(sunCircle);

    // Update pane center on resize, then reposition Sun
    simulatorPane.widthProperty().addListener((observable, oldValue, newValue) -> {
      simulatorPaneCenterX = newValue.doubleValue() / 2.0;
      updateSunPositionAndScale();
    });
    simulatorPane.heightProperty().addListener((observable, oldValue, newValue) -> {
      simulatorPaneCenterY = newValue.doubleValue() / 2.0;
      updateSunPositionAndScale();
    });

    updateSunPositionAndScale();
  }

  private void initClip() {
    Rectangle clipRect = new Rectangle();
    clipRect.widthProperty().bind(simulatorWrapper.widthProperty());
    clipRect.heightProperty().bind(simulatorWrapper.heightProperty());
    simulatorPane.setClip(clipRect);
  }

  // Reposition (world origin) + optional scale with zoom
  private void updateSunPositionAndScale() {
    if (sunCircle == null) return;
    sunCircle.setCenterX(worldToScreenX(0));
    sunCircle.setCenterY(worldToScreenY(0));

    // Optional: keep apparent size roughly stable as you zoom
    double zoomRatio = metersPerPixel / initialMetersPerPixel;
    double scaledRadius = 25 / Math.pow(zoomRatio, 0.55); // gentle scaling
    double clamped = Math.max(6, Math.min(50, scaledRadius));
    sunCircle.setRadius(clamped);
  }

  // Zoom (wheel) and Pan (drag)
  private void initCameraControls() {
    simulatorPane.setOnScroll(e -> {
      // slower zoom: use a smaller base (closer to 1). Increase zoomBase to speed up, decrease to slow.
      double zoomBase = 1.04; 
      double factor = (e.getDeltaY() > 0) ? 1.0 / zoomBase : zoomBase;
      zoomAt(e.getX(), e.getY(), factor);
      updateSunPositionAndScale();
      requestRedrawAll();
    });

    final double[] last = new double[2];
    simulatorPane.setOnMousePressed(e -> { last[0] = e.getX(); last[1] = e.getY(); });
    simulatorPane.setOnMouseDragged(e -> {
      offsetX += (e.getX() - last[0]);
      offsetY += (e.getY() - last[1]);
      last[0] = e.getX(); last[1] = e.getY();
      updateSunPositionAndScale();
      requestRedrawAll();
    });
  }

  // Keep the world point under cursor anchored while zooming
  private void zoomAt(double px, double py, double factor) {
    double wx = screenToWorldX(px);
    double wy = screenToWorldY(py);
    metersPerPixel *= factor;
    offsetX = px - simulatorPaneCenterX - (wx / metersPerPixel);
    offsetY = py - simulatorPaneCenterY + (wy / metersPerPixel);
  }

  private boolean cameraChanged() {
    return (metersPerPixel != lastMetersPerPixel ||
            offsetX != lastOffsetX ||
            offsetY != lastOffsetY);
  }
  
  private void requestRedrawAll_test() {
    if (!cameraChanged()) return;

    this.lastMetersPerPixel = this.metersPerPixel;
    this.lastOffsetX = this.offsetX;
    this.lastOffsetY = this.offsetY;

    this.trailPolylines.entrySet().forEach(entry -> {
      CelestialBody b = entry.getKey();
      Polyline pl = entry.getValue();
      Affine tx = trailTransforms.computeIfAbsent(b, k -> new Affine());
      double scale = initialMetersPerPixel / metersPerPixel;

      tx.setToTransform(1.0, 0.0, 0.0, 0.0, 1.0, 0.0);  // reset
      tx.appendTranslation(this.offsetX, this.offsetY);
      tx.appendScale(scale, scale, this.simulatorPaneCenterX, this.simulatorPaneCenterY);
      pl.getTransforms().setAll(tx);

      simulator.bodies.forEach(this::positionBodyNodeOnly);
    });

  }
    
  
  // Redraw all trails and reposition bodies (used after zoom/pan/resize)
  private void requestRedrawAll() {
    if (trailCanvas != null) {
      trailGc.clearRect(0, 0, trailCanvas.getWidth(), trailCanvas.getHeight());
    }

    // Rebuild polylines from world points for current camera
    //for (Map.Entry<CelestialBody, Deque<Vector3D>> entry : trails.entrySet()) {
    for (Map.Entry<CelestialBody, Deque<double[]>> entry : trailWorldPts.entrySet()) {
      CelestialBody body = entry.getKey();
      //Deque<Vector3D> dq = entry.getValue();
      Deque<double[]> dq = entry.getValue();
      Polyline pl = trailPolylines.get(body);
      if (pl == null) continue;

      var pts = pl.getPoints();
      pts.clear();
      //for (Vector3D p : dq) {
      for (double[] p : dq) {
        //pts.add(worldToScreenX(p.getX()));
        //pts.add(worldToScreenY(p.getY()));
        pts.add(worldToScreenX(p[0]));
        pts.add(worldToScreenY(p[1]));
      }
      // keep stroke color in sync if body color changed
      Paint fill = body.graphic.getFill();
      if (fill instanceof Color) {
        Color c = (Color) fill;
        pl.setStroke(Color.color(c.getRed(), c.getGreen(), c.getBlue(), trailOpacity));
      } else {
        pl.setStroke(Color.gray(0.7, 0.8));
      }
    }

    if (simulator != null && simulator.bodies != null) {
      simulator.bodies.forEach(this::positionBodyNodeOnly);
    }
  }

  private void positionBodyNodeOnly(CelestialBody body) {
    // find out if body should be rendered
    boolean shouldRender = body.isShouldRender();
    body.graphic.setVisible(shouldRender);
    if (!shouldRender) return;

    double screenX = worldToScreenX(body.physicsState.getPosition().getX());
    double screenY = worldToScreenY(body.physicsState.getPosition().getY());
    body.graphic.setCenterX(screenX);
    body.graphic.setCenterY(screenY);

    // Scale radius based on zoom, similar to sun
    double zoomRatio = metersPerPixel / initialMetersPerPixel;
    double scaledRadius = initialRadii.get(body) / Math.pow(zoomRatio, 0.25);
    double clamped = Math.max(1, Math.min(100, scaledRadius)); // adjust min/max as needed
    body.graphic.setRadius(clamped);
  }

  private double worldToScreenX(double worldX) { return simulatorPaneCenterX + (worldX / metersPerPixel) + offsetX; }
  private double worldToScreenY(double worldY) { return simulatorPaneCenterY - (worldY / metersPerPixel) + offsetY; }
  private double screenToWorldX(double screenX) { return (screenX - simulatorPaneCenterX - offsetX) * metersPerPixel; }
  private double screenToWorldY(double screenY) { return (simulatorPaneCenterY - screenY + offsetY) * metersPerPixel; }
  private double metersToPixel(double meters) { return meters / metersPerPixel; }
  private double minWorldStep() { return metersPerPixel * MIN_RENDER_DISTANCE_PX; }
  private boolean isWithinView(double screenX, double screenY) {
    return (screenX >= 0 && screenX <= simulatorPane.getWidth() &&
            screenY >= 0 && screenY <= simulatorPane.getHeight());
  }

  private void updateElapsedTimeDisplay() {
    double totalSeconds = simulator.getTotalSimulatedSeconds();
    long totalHours = (long) (totalSeconds / 3600.0);
    long years = totalHours / HOURS_PER_YEAR;
    long remaining = totalHours % HOURS_PER_YEAR;
    long months = remaining / HOURS_PER_MONTH;
    remaining %= HOURS_PER_MONTH;
    long weeks = remaining / HOURS_PER_WEEK;
    remaining %= HOURS_PER_WEEK;
    long days = remaining / HOURS_PER_DAY;
    long hours = remaining % HOURS_PER_DAY;
    if (elapsedTimeText != null) {
      elapsedTimeText.setText(
        String.format("Elapsed: %dy %dm %dw %dd %dh", years, months, weeks, days, hours)
      );
    }
  }

  public void initialize() {
    initClip();
    initSimulator();
    stopSimBtn.setDisable(true);

    // Provide mainHBox to the included controller
    celestialTableViewController.setMainHBox(mainHBox);

    /* future use in a info sub-pane.won't be using columns though. just putting here because
       we deleted distance, position, velocity columns from table view
    nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
    massColumn.setCellValueFactory(cellData -> cellData.getValue().massProperty().asObject());
    distanceColumn.setCellValueFactory(cellData -> cellData.getValue().distanceProperty().asObject());
    positionColumn.setCellValueFactory(cellData -> cellData.getValue().positionProperty());
    velocityColumn.setCellValueFactory(cellData -> cellData.getValue().velocityProperty().asObject());
    */
  }
}

