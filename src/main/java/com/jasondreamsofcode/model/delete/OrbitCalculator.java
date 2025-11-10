package com.jasondreamsofcode.model.delete;

public class OrbitCalculator {

  public static void main(String[] args) {
    
  }

  public static double computeForce(double m1, double m2, double r) {
    double g = PhysicsConstants.GRAVITATIONAL_CONSTANT;

    return (g * m1 * m2)/(r * r);
  }

  public static double[] computeForceComponents(double f, double theta) {
    double[] fc = new double[2];

    fc[0] = f * Math.cos(theta);
    fc[1] = f * Math.sin(theta);

    return fc;
  }

  public static double computeAcceleration(double f, double m) {
    return f/m;
  }

  public static double[] computeAccelerationComponents(double[] fc, double m) {
    double[] ac = new double[2];

    ac[0] = fc[0]/m;
    ac[1] = fc[1]/m;

    return ac;
  }

  public static double[] computeVelocityComponents(double v, double theta) {
    double[] vc = new double[2];

    vc[0] = v * Math.cos(theta);
    vc[1] = v * Math.sin(theta);

    return vc;
  }

  public static double computeVelocity(double[] vc) {
    return Math.sqrt((vc[0] * vc[0]) + (vc[1] * vc[1]));
  }

  public static double[] computeDistanceComponents(double r, double theta) {
    double[] dc = new double[2];

    dc[0] = r * Math.cos(theta);
    dc[1] = r * Math.sin(theta);

    return dc;
  }

  public static double computeDistance(double[] dc) {
    return Math.sqrt((dc[0] * dc[0]) + (dc[1] * dc[1]));
  }

  public static double computeAngle(double[] dc) {
    return Math.atan2(dc[1], dc[0]);
  }

  
}

class PhysicsConstants {
  public static final double GRAVITATIONAL_CONSTANT = 6.67430e-11;
}
