package com.jasondreamsofcode.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class CelestialBody {
  private static int instanceCount = 0;

  // observable properties
  private final StringProperty name;
  private final DoubleProperty mass;
  private final StringProperty position;
  private final DoubleProperty distance;
  private final DoubleProperty velocity;

  // non-observable fields
  public Vector2D positionVector;
  public Vector2D velocityVector;
  public Vector2D acceleration;
  public Circle graphic;

  public CelestialBody(String name, double mass, Vector2D positionVector, Vector2D velocityVector) {
    this.name = new SimpleStringProperty(name);
    this.mass = new SimpleDoubleProperty(mass);
    this.positionVector = positionVector;
    this.velocityVector = velocityVector;
    this.acceleration = new Vector2D(0, 0);
    this.graphic = new Circle(-100, -100, 10, Color.BLUE); // default for now
    instanceCount++;

    // Initialize observable properties based on Vector2D data
    this.position = new SimpleStringProperty(positionVector.asCoordinates());
    this.velocity = new SimpleDoubleProperty(velocityVector.magnitude());
    this.distance = new SimpleDoubleProperty(positionVector.magnitude());

  }

  public CelestialBody(double mass, Vector2D positionVector, Vector2D velocityVector) {
    this("CB_" + instanceCount, mass, positionVector, velocityVector);
  }

  

  // getters and setters 
  public StringProperty nameProperty() { return name; }
  public DoubleProperty massProperty() { return mass; }
  public StringProperty positionProperty() { return position; }
  public DoubleProperty velocityProperty() { return velocity; }
  public DoubleProperty distanceProperty() { return distance; }

  public String getName() { return name.get(); }
  public void setName(String name) { this.name.set(name); }

  public double getMass() { return mass.get(); }
  public void setMass(double mass) { this.mass.set(mass); }

  public String getPosition() { return position.get(); }
  public void setPosition(Vector2D positionVector) {
    this.positionVector = positionVector;
    this.position.set(positionVector.asCoordinates());
  }

  public double getVelocity() { return velocity.get(); }
  public void setVelocity(Vector2D velocityVector) {
    this.velocityVector = velocityVector;
    this.velocity.set(velocityVector.magnitude());
  }

  public double getDistance() { return distance.get(); }
  public void setDistance(Vector2D positionVector) {
    this.positionVector = positionVector;
    this.distance.set(positionVector.magnitude());
  }

  @Override
  public String toString() {
      return "CelestialBody{\n" +
              "  Name: " + getName() + "\n" +
              "  Mass: " + getMass() + "\n" +
              "  Position: " + getPosition() + "\n" +
              "  Distance from the Sun: " + getDistance() + "\n" +
              "  Angle relative to the Sun: " + Math.toDegrees(Math.atan2(positionVector.getY(), positionVector.getX())) + "\n" +
              "  Velocity: " + getVelocity() + "\n" +
              "  Velocity Angle relative to the Sun: " + Math.toDegrees(Math.atan2(velocityVector.getY(), velocityVector.getX())) + "\n" +
              "  Acceleration: " + this.acceleration.asCoordinates() + "\n" +
              "}"; 
  }
}