package com.jasondreamsofcode.model;

public class Vector2D {
  private double x;
  private double y;
  
  public Vector2D(double x, double y) {
    this.x = x;
    this.y = y;
  }

  public Vector2D add(Vector2D v2D) { 
      return new Vector2D(this.x + v2D.x, this.y + v2D.y);
  }

  public Vector2D subtract(Vector2D v2D) {
      return new Vector2D(this.x - v2D.x, this.y - v2D.y);
  }

  public Vector2D multiply(double scalar) {
      return new Vector2D(this.x * scalar, this.y * scalar);
  }

  public Vector2D divide(double scalar) {
      return new Vector2D(this.x / scalar, this.y / scalar);
  }

  public double magnitude() {
      return Math.sqrt(x * x + y * y);
  }

  // ensures direction is maintained
  public Vector2D normalize() {
      double mag = magnitude();
      return new Vector2D(x / mag, y / mag);
  }

  public double getX() { return this.x; }
  public double getY() { return this.y; }

  public void setX(double x) { this.x = x; }
  public void setY(double y) { this.y = y; }

  public String asCoordinates() {
    return "(" + 
      String.format("%e", this.x) + ", " + 
      String.format("%e", this.y) + ")";
  }

  // factory method to create a 2D Vector from polar coordinates
  public static Vector2D fromPolar(double magnitude, double angleRadians) {
    
    double x = magnitude * Math.cos(angleRadians);
    double y = magnitude * Math.sin(angleRadians);

    return new Vector2D(x, y);
  }

  @Override
  public String toString() {
    return "Vector2D{ x: " + this.x + " y: " + this.y + " magnatude: " + this.magnitude() + " Normalized Coords: " + this.normalize().asCoordinates() +"}";
  }
}
