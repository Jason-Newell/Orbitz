package com.jasondreamsofcode.model;

public class Vector3D {
  private double x, y, z;
  
  public Vector3D(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }

  public Vector3D add(Vector3D v3D) { return new Vector3D(this.x + v3D.x, this.y + v3D.y, this.z + v3D.z); }
  public Vector3D subtract(Vector3D v3D) { return new Vector3D(this.x - v3D.x, this.y - v3D.y, this.z - v3D.z); }
  public Vector3D multiply(double scalar) { return new Vector3D(this.x * scalar, this.y * scalar, this.z * scalar); }
  public Vector3D divide(double scalar) { return new Vector3D(this.x / scalar, this.y / scalar, this.z / scalar); }

  public double magnitudeSq() { return x * x + y * y + z * z;}
  public double magnitude() { return Math.sqrt(this.magnitudeSq()); }
  
  public Vector3D normalize() {
    double mag = magnitude();
    return mag == 0 ? new Vector3D(0,0,0) : new Vector3D(x / mag, y / mag, z / mag);
  }

  // getters
  public double getX() { return this.x; }
  public double getY() { return this.y; }
  public double getZ() { return this.z; }

  // setters
  public void setX(double x) { this.x = x; }
  public void setY(double y) { this.y = y; }
  public void setZ(double z) { this.z = z; }

  public String asCoordinates() {
    return "(" + String.format("%e", this.x) + ", " + String.format("%e", this.y) + ", " + String.format("%e", this.z) + ")";
  }

  // 2D polar -> 3D (z = 0)
  public static Vector3D fromPolar(double magnitude, double angleRadians) {
    double x = magnitude * Math.cos(angleRadians);
    double y = magnitude * Math.sin(angleRadians);
    return new Vector3D(x, y, 0.0);
  }

  @Override
  public String toString() {
    return "Vector3D{ x: " + this.x + " y: " + this.y + " z: " + this.z +
           " magnitude: " + this.magnitude() + " Normalized Coords: " + this.normalize().asCoordinates() + " }";
  }
}
