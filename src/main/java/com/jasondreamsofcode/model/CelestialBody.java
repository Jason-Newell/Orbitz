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

  // non-observable properties
  public PhysicsState physicsState;
  public Circle graphic;

  public CelestialBody(String name, double mass, double graphicRadius, Color graphicColor, Vector3D positionVector, Vector3D velocityVector) {
    this.name = new SimpleStringProperty(name);
    this.mass = new SimpleDoubleProperty(mass);
    this.physicsState = new PhysicsState(positionVector, velocityVector);
    this.graphic = new Circle(-100, -100, graphicRadius, graphicColor); 
    instanceCount++;

    // Initialize observable properties based on Vector3D data
    this.position = new SimpleStringProperty(positionVector.asCoordinates());
    this.velocity = new SimpleDoubleProperty(velocityVector.magnitude());
    this.distance = new SimpleDoubleProperty(positionVector.magnitude());

  }

  // convenience ctors

  // with random color and default graphic radius
  public CelestialBody(String name, double mass, Vector3D positionVector, Vector3D velocityVector) {
    this(name, mass, 5.0, Color.color(Math.random(), Math.random(), Math.random()), positionVector, velocityVector);
  }

  // with default graphic radius
  public CelestialBody(String name, double mass, Color graphicColor, Vector3D positionVector, Vector3D velocityVector) {
    this(name, mass, 5.0, graphicColor, positionVector, velocityVector);
  }

  // with random graphic color
  public CelestialBody(String name, double mass, double graphicRadius, Vector3D positionVector, Vector3D velocityVector) {
    this(name, mass, graphicRadius, Color.color(Math.random(), Math.random(), Math.random()), positionVector, velocityVector);
  }

  // auto-generated name, random color, and default graphic radius
  public CelestialBody(double mass, Vector3D positionVector, Vector3D velocityVector) {
    this(mass, 5.0, Color.color(Math.random(), Math.random(), Math.random()), positionVector, velocityVector);
  }
  // auto-generated name
  public CelestialBody(double mass, double graphicRadius, Color graphicColor, Vector3D positionVector, Vector3D velocityVector) {
    this("CB_" + instanceCount, mass, graphicRadius, graphicColor, positionVector, velocityVector);
  }

  // getters and setters 
  public StringProperty nameProperty() { return name; }
  public DoubleProperty massProperty() { return mass; }
  public StringProperty positionProperty() { return position; }
  public DoubleProperty velocityProperty() { return velocity; }
  public DoubleProperty distanceProperty() { return distance; }

  public String getName() { return name.get(); }
  public double getMass() { return mass.get(); }
  public String getPosition() { return position.get(); }
  public double getVelocity() { return velocity.get(); }
  public double getDistance() { return distance.get(); }

  
  public void setColor(Color color) { this.graphic.setFill(color); }
  public void setRadius(double radius) { this.graphic.setRadius(radius); }
  public void setName(String name) { this.name.set(name); }
  public void setMass(double mass) { this.mass.set(mass); }
  
  public void setPosition(Vector3D positionVector) { 
    this.physicsState.setPosition(positionVector);
    this.position.set(positionVector.asCoordinates());
  }

  public void setVelocity(Vector3D velocityVector) {
    this.physicsState.setVelocity(velocityVector);
    this.velocity.set(velocityVector.magnitude());
  }

  public void setDistance(Vector3D positionVector) {
    this.physicsState.setPosition(positionVector);
    this.distance.set(positionVector.magnitude());
  }

  

  @Override
  public String toString() {
    Double pvX = this.physicsState.getPosition().getX();
    Double pvY = this.physicsState.getPosition().getY();
    Double pvZ = this.physicsState.getPosition().getZ();
    Double vvX = this.physicsState.getVelocity().getX();
    Double vvY = this.physicsState.getVelocity().getY();
    Double vvZ = this.physicsState.getVelocity().getZ();

      return "CelestialBody{\n" +
              "  Name: " + getName() + "\n" +
              "  Mass: " + getMass() + "\n" +
              "  Position: " + getPosition() + "\n" +
              "  Distance from the Sun: " + getDistance() + "\n" +
              "  Angle relative to the Sun: " + Math.toDegrees(Math.atan2(pvY, pvX)) + "\n" +
              "  Velocity: " + getVelocity() + "\n" +
              "  Velocity Angle relative to the Sun: " + Math.toDegrees(Math.atan2(vvY, vvX)) + "\n" +
              "  Acceleration: " + this.physicsState.getAcceleration().asCoordinates() + "\n" +
              "}"; 
  }
}