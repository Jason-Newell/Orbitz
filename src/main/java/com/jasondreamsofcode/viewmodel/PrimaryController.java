package com.jasondreamsofcode.viewmodel;

import com.jasondreamsofcode.App;
import com.jasondreamsofcode.model.CelestialBody;
import com.jasondreamsofcode.model.UniversalGravitySimulator;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;

public class PrimaryController {
  @FXML private Pane simulatorPane;
  @FXML private TextField nameInput, massInput, 
                          positionInputX, positionInputY, positionInputZ,
                          velocityInputX, velocityInputY, velocityInputZ;
  @FXML private Text statusMsgText, currentDistanceText, currentPositionText, currentVelocityText,
                     currentVelocityAngleText, currentForceText, currentScreenPositionText;
  @FXML private Button addCelestialBtn, startSimBtn, stopSimBtn;

  private UniversalGravitySimulator simulator;
  private double simulatorPaneCenterX, simulatorPaneCenterY;
  private final double metersPerPixel = 500_000_000; // 500 million meters per pixel (5e+8)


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
    //if (!body.getName().equals("test")) return;
    /*
    System.out.println("updating - " + simulator.counter);
    currentDistanceText.setText(String.format("%e", body.position.magnitude()) + " meters");
    currentVelocityText.setText(String.format("%e", body.velocity.magnitude()) + " m/s");
    currentForceText.setText(body.computeForce(theSun).asCoordinates());
    currentPositionText.setText(body.position.asCoordinates());

    drawBody(body);
    */
  }

  private void drawBody(CelestialBody body) {
    Circle bodyGraphic = body.graphic;
    double radius = bodyGraphic.getRadius();
    double posX = metersToPixel(body.physicsState.getPosition().getX()); // convert position to pixel within pane coordinates
    double posY = metersToPixel(body.physicsState.getPosition().getY());
    double screenX = simulatorPaneCenterX + posX;  // offset position based on center of pane
    double screenY = simulatorPaneCenterY - posY;
    Rectangle bounds = new Rectangle(
      simulatorPane.getWidth() + (2 * radius),
      simulatorPane.getHeight() + (2 * radius)
    );
    boolean withinBounds = bounds.contains(screenX, screenY);

    // check body graphic is already on the simulation viewer, if not add it before changing it's position (if it's in bounds of the canvas)
    if (!simulatorPane.getChildren().contains(bodyGraphic) && withinBounds) simulatorPane.getChildren().add(bodyGraphic);
    // if it's not withing bound of the canvas and it's already been added to the viewer, then remove it
    if (simulatorPane.getChildren().contains(bodyGraphic) && !withinBounds) simulatorPane.getChildren().remove(bodyGraphic);

    // creates a path line behind the body as it moves around the canvas
    if (withinBounds) {
      Circle dot = new Circle(screenX, screenY, 0.5, Color.GRAY);
      simulatorPane.getChildren().add(dot);
      dot.toBack();
      System.out.println("Drawing: " + body.getName());
    } else {
      System.out.println("Not Drawing: " + body.getName());
    }
    
    // set position either way for consistency
    bodyGraphic.setCenterX(screenX);
    bodyGraphic.setCenterY(screenY);
    //System.out.println(screenX + " " + screenY);
  }

  @FXML
  public void stopSimulation() {
    simulator.stop();
    startSimBtn.setDisable(false);
    stopSimBtn.setDisable(true);
  }

  @FXML
  public void startSimulation() { 
    simulator.start();
    startSimBtn.setDisable(true);
    stopSimBtn.setDisable(false);
  }

  private void initSimulator() {
    simulator = App.getSimulator();

    // add actions to perform after each body calculation performed while the simulation is running
    simulator.addBodyCalculationListener((CelestialBody body) -> {
        drawBody(body);
    });

    // add actions to perform after a body is removed from the simulation
    simulator.addRemoveBodyListener((CelestialBody body) -> {
        simulatorPane.getChildren().remove(body.graphic);
    });

    initSun();
  }

  private void initSun() {
    Circle theSun = new Circle(25);
    RadialGradient sunFill = new RadialGradient(
      0,                         
      0,                       
      0.5,                       
      0.5,                   
      1.0,                     
      true,                    
      CycleMethod.NO_CYCLE,   
      new Stop(0.0, Color.rgb(255, 192, 7)),
      new Stop(0.25, Color.rgb(232, 179, 2)),
      new Stop(0.55, Color.rgb(238, 237, 130)),
      new Stop(0.90, Color.rgb(238, 237, 130, 0.10))
    );

    theSun.setFill(sunFill);
    simulatorPane.getChildren().add(theSun);
    
    // since the application window's layout is not complete yet, add listeners to the width and height properties
    // of pane to update the Sun's location based on those properties
    simulatorPane.widthProperty().addListener((observable, oldValue, newValue) -> {
      double x = newValue.doubleValue()/2.0;

      theSun.setCenterX(x);
      simulatorPaneCenterX = x;
    });
    simulatorPane.heightProperty().addListener((observable, oldValue, newValue) -> {
      double y = newValue.doubleValue()/2.0;
      
      theSun.setCenterY(y);
      simulatorPaneCenterY = y;
    });

  }

  private double metersToPixel(double meters) {
    return meters / metersPerPixel;
  }

  public void initialize() {
    initSimulator();
    stopSimBtn.setDisable(true);
  }

    
}

