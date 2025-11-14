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
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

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

  // Camera (world -> screen)
  private double metersPerPixel = 900_000_000.0; // initial scale: 900 million meters per pixel
  private final double initialMetersPerPixel = metersPerPixel;
  private double offsetX = 0.0, offsetY = 0.0;   // pan (pixels)

  private Canvas trailCanvas;
  private GraphicsContext trailGc;
  private final Map<CelestialBody, Deque<Vector3D>> trails = new HashMap<>();
  private static final int MAX_TRAIL_POINTS = 10000;

  private Circle sunCircle; // track the Sun node

  private final Map<CelestialBody, Double> initialRadii = new HashMap<>();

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

  // Draw body + append trail on the single canvas
  private void drawBody(CelestialBody body) {
    Circle bodyGraphic = body.graphic;

    if (!body.isShouldRender()) {
      bodyGraphic.setVisible(false);
      return;
    }

    bodyGraphic.setVisible(true);

    // Store initial radius if not already stored
    if (!initialRadii.containsKey(body)) {
      initialRadii.put(body, bodyGraphic.getRadius());
    }

    double screenX = worldToScreenX(body.physicsState.getPosition().getX());
    double screenY = worldToScreenY(body.physicsState.getPosition().getY());

    double radius = bodyGraphic.getRadius();
    Rectangle bounds = new Rectangle(
      simulatorPane.getWidth() + (2 * radius),
      simulatorPane.getHeight() + (2 * radius)
    );
    boolean withinBounds = true; //bounds.contains(screenX, screenY);

    if (!simulatorPane.getChildren().contains(bodyGraphic) && withinBounds) simulatorPane.getChildren().add(bodyGraphic);
    if (simulatorPane.getChildren().contains(bodyGraphic) && !withinBounds) simulatorPane.getChildren().remove(bodyGraphic);

    // make sure sun graphic is always on top
    if (sunCircle != null) { sunCircle.toFront(); }

    // trail: draw last segment only (fast path)
    if (withinBounds) {
      Vector3D worldPos = body.physicsState.getPosition();
      Deque<Vector3D> dq = trails.computeIfAbsent(body, k -> new ArrayDeque<>());
      Vector3D prev = dq.peekLast();
      if (prev != null) {
        double x1 = worldToScreenX(prev.getX());
        double y1 = worldToScreenY(prev.getY());
        Paint fill = bodyGraphic.getFill();

        if (fill instanceof Color) {
          Color c = (Color) fill;
          trailGc.setStroke(Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.15));
        } else {
          trailGc.setStroke(Color.gray(0.7, 0.8));
        }

        trailGc.setLineWidth(1.0);
        trailGc.strokeLine(x1, y1, screenX, screenY);
      }
      dq.addLast(new Vector3D(worldPos.getX(), worldPos.getY(), worldPos.getZ()));
      if (dq.size() > MAX_TRAIL_POINTS) dq.removeFirst();
    }

    bodyGraphic.setCenterX(screenX);
    bodyGraphic.setCenterY(screenY);
    updateElapsedTimeDisplay();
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

    // draw/update after each body calculation step
    simulator.addBodyCalculationListener((CelestialBody body) -> drawBody(body));

    // cleanup when body is removed
    simulator.addRemoveBodyListener((CelestialBody body) -> {
      simulatorPane.getChildren().remove(body.graphic);
      trails.remove(body);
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
      double zoomBase = 1.02; 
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

  // Redraw all trails and reposition bodies (used after zoom/pan/resize)
  private void requestRedrawAll() {
    if (trailCanvas == null) return;
    trailGc.clearRect(0, 0, trailCanvas.getWidth(), trailCanvas.getHeight());

    for (Map.Entry<CelestialBody, Deque<Vector3D>> entry : trails.entrySet()) {
      Deque<Vector3D> dq = entry.getValue();
      if (dq.size() < 2) continue;
      Vector3D prev = null;

      Paint fill = entry.getKey().graphic.getFill();
      if (fill instanceof Color) {
        Color c = (Color) fill;
        trailGc.setStroke(Color.color(c.getRed(), c.getGreen(), c.getBlue(), 0.5));
      } else {
        trailGc.setStroke(Color.gray(0.7, 0.8));
      }
      trailGc.setLineWidth(1.0);
      for (Vector3D p : dq) {
        if (prev != null) {
          double x1 = worldToScreenX(prev.getX());
          double y1 = worldToScreenY(prev.getY());
          double x2 = worldToScreenX(p.getX());
          double y2 = worldToScreenY(p.getY());
          
          trailGc.strokeLine(x1, y1, x2, y2);
        }
        prev = p;
      }
    }

    // reposition any body nodes currently on screen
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

  private double metersToPixel(double meters) { return meters / metersPerPixel; } // kept if referenced elsewhere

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

