package com.jasondreamsofcode.model;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class UniversalGravitySimulator {
  // available integration methods
  public enum IntegrationMethod { VELOCITY_VERLET, RK4 }

  // constants
  private static final double DEFAULT_TIME_SCALE_FACTOR = 500000;   // how much faster than real time the simulation runs by default
  public static final double GRAVITATIONAL_CONSTANT = 6.67430e-11;  // using Newtonian G 
  public static final double SOLAR_MASS = 1.989e30;
  // simulation listeners
  public interface AfterStepListener { void afterStep(long now, ObservableList<CelestialBody> bodies);}  // excecuted after each simulation step
  public interface AfterBodyCalculationListener { void afterBodyCalculation(CelestialBody body); } // executed after each body calculation during the simulation
  public interface AfterRemoveBodyListener { void afterRemoveBody(CelestialBody body); } // executed after a body is removed from the simulation
  private final List<AfterStepListener> stepListeners = new ArrayList<>();
  private final List<AfterBodyCalculationListener> calculationListeners = new ArrayList<>();
  private final List<AfterRemoveBodyListener> removeBodyListeners = new ArrayList<>(); 

  public final ObservableList<CelestialBody> bodies = FXCollections.observableArrayList(); // list of bodies in the simulation
  private final IntegrationMethod integrationMethod; // selected integration method   
  
  private CelestialBody referenceBody;  // the sun
  private boolean simulationRunning = false;
  private AnimationTimer simulationTimer;
  private double timeScaleFactor; // how fast to speed the simulation up by
  private long lastStepTime;  //  the last time a simulation step was ran. used to calculate deltaT
  private double totalSimulatedSeconds = 0.0; // total simulated time elapsed
  private int stepCount = 0;

  public UniversalGravitySimulator(IntegrationMethod method, double timeScaleFactor) {
    this.integrationMethod = method;
    this.timeScaleFactor = timeScaleFactor;
    this.referenceBody = null;
    this.populateDefaultBodies();
    this.simulationTimer = initTimer();
  }

  // convenience ctors 
  public UniversalGravitySimulator(double timeScaleFactor) { this(IntegrationMethod.VELOCITY_VERLET, timeScaleFactor); }
  public UniversalGravitySimulator(IntegrationMethod method) { this(method, DEFAULT_TIME_SCALE_FACTOR); }
  public UniversalGravitySimulator() { this(IntegrationMethod.VELOCITY_VERLET, DEFAULT_TIME_SCALE_FACTOR); }

  private void populateDefaultBodies() {
    // populate with solar system bodies from Horizons API
    PlanetCatalog[] planets = PlanetCatalog.values();
    HorizonsAPIClient apiClient = new HorizonsAPIClient();
    String startDT = java.time.LocalDateTime.now().toString();
    String stopDT = java.time.LocalDateTime.now().plusMinutes(1).toString();

    for (PlanetCatalog planet : planets) {
      try {
        JSONObject result = apiClient.getEphemeris(
          planet.getCode() + "",  // target as string
          "500@0",  // barycentric frame
          startDT,
          stopDT,
          "1"
        );

        JSONObject bodyData = HorizonsAPIClient.parseData(result.get("result").toString());
        //System.out.println("Ephemeris for " + planet.getName() + ": " + bodyData.toString(2));
        JSONObject bodyInfo = bodyData.getJSONObject("Ephemeris Information");
        JSONObject bodySOEs = bodyData.getJSONObject("$$SOE");
        JSONObject bodyProperties = bodyData.has("GEOPHYSICAL PROPERTIES") ? 
          bodyData.getJSONObject("GEOPHYSICAL PROPERTIES") : 
          bodyData.getJSONObject("PHYSICAL DATA");
        
        // get first key in bodyPhysics by iterating over keys in SOEs
        String firstSOEKey = "";
        java.util.Iterator<String> it = bodySOEs.keys();
        if (it.hasNext()) {
          firstSOEKey = it.next();
        }

        JSONObject bodyPhysics = bodySOEs.getJSONObject(firstSOEKey);
        String name = bodyInfo.getString("Target body name").split("\\(")[0].trim();
        Double gm = bodyProperties.has("GM, km^3/s^2") ? bodyProperties.getDouble("GM, km^3/s^2") * 1e9 : bodyProperties.getDouble("GM (km^3/s^2)") * 1e9;
        Double mass = gm / UniversalGravitySimulator.GRAVITATIONAL_CONSTANT;

        // create body and add to Celestial Bodies table
        this.addBodyCartesian(
          name,
          mass,
          bodyPhysics.getBigDecimal("X").doubleValue() * 1000,  // convert km to m
          bodyPhysics.getBigDecimal("Y").doubleValue() * 1000,  
          bodyPhysics.getBigDecimal("Z").doubleValue() * 1000, 
          bodyPhysics.getBigDecimal("VX").doubleValue() * 1000, // convert km/s to m/s
          bodyPhysics.getBigDecimal("VY").doubleValue() * 1000, 
          bodyPhysics.getBigDecimal("VZ").doubleValue() * 1000  
        );

        // get newly created body and set color and radius based on planet catalog
        this.bodies.get(this.bodies.size() - 1).setColor(planet.getDefaultColor());
        this.bodies.get(this.bodies.size() - 1).setRadius("Sun".equals(planet.getName()) ? 1 : planet.getDefaultRadius());

      } catch (Exception e) {
        e.printStackTrace();
      }
    }
  }

  public void addBodyCartesian(String name, double m, double x, double y, double z, double vx, double vy, double vz) {
    Vector3D positionVector = new Vector3D(x, y, z);
    Vector3D velocityVector = new Vector3D(vx, vy, vz);
    CelestialBody newBody = new CelestialBody(name, m, positionVector, velocityVector);

    if (name.contains("Sun")) this.referenceBody = newBody; // set reference body if this is the sun
    
    //System.out.println(newBody);

    this.bodies.add(newBody);
  }

  public void removeBody(CelestialBody body) {
    this.bodies.remove(body);
    // run after remove listeners
    for (AfterRemoveBodyListener listener : removeBodyListeners) {
      listener.afterRemoveBody(body);
    }
    
  }

  public void start() {
    if (this.simulationRunning) return;

    this.simulationRunning = true;
    this.lastStepTime = 0;
    this.stepCount = 0;
    this.simulationTimer.start();
  
  }

  public void stop() {
    if (!this.simulationRunning) return;

    this.simulationRunning = false;
    this.simulationTimer.stop();
  }

   private AnimationTimer initTimer() {
    return new AnimationTimer() {
      @Override
      public void handle(long now) {
        if (lastStepTime > 0) {
          // to make things simple (and stable), 1 second of simulated time = 1 second of real time
          // then, we use a scale factor to speed up the simulation 
          double deltaSeconds = (now - lastStepTime) / 1_000_000_000.0; // convert nanoseconds to seconds
          double simDelta = timeScaleFactor * deltaSeconds; // scale simulated time delta

          // for further stability, break large time steps into smaller sub-steps
          final double maxSubStep = 3600.0; // 1 hour simulated time per physics step
          int steps = (int)Math.ceil(simDelta / maxSubStep);
          if (steps < 1) steps = 1;
          double deltaTime = simDelta / steps;

          for (int i = 0; i < steps; i++) {
            step(deltaTime);

            // log energy to see how well it's conserved
            if (stepCount % 100 == 0) { System.out.println("Energy: " + computeTotalEnergy());}
          }
        }
        lastStepTime = now;

        // run after step listeners
        for (AfterStepListener listener : stepListeners) {
          listener.afterStep(now, bodies);
        }
      }
    };
  }

  private void step(double deltaT) {
    totalSimulatedSeconds += deltaT;
    switch (integrationMethod) {
      case RK4:
        stepRK4(deltaT);
        break;
      case VELOCITY_VERLET:
        stepVelocityVerlet(deltaT);
        break;
      default:
        throw new IllegalStateException("Unexpected integration method: " + integrationMethod);
    }
    this.stepCount++;
  }

  // Velocity Verlet integration method
  private void stepVelocityVerlet(double dt) {
    List<CelestialBody> includedBodies = this.getIncludedBodies();
    int bodyCount = includedBodies.size();
    Vector3D[] pos = new Vector3D[bodyCount];
    Vector3D[] vel = new Vector3D[bodyCount];

    // get current position and velocity for all bodies
    for (int i = 0; i < bodyCount; i++) {
      CelestialBody b = includedBodies.get(i);
    
      pos[i] = b.physicsState.getPosition();
      vel[i] = b.physicsState.getVelocity();
    }

    Vector3D[] acc = computeAccelerations(pos); // get current accelerations
    
    // set up arrays for new positions and half-step velocities 
    Vector3D[] newPos = new Vector3D[bodyCount];
    Vector3D[] halfVel = new Vector3D[bodyCount];

    // calculate new positions and half-step velocities
    for (int i = 0; i < bodyCount; i++) {
      newPos[i] = pos[i]
        .add(vel[i].multiply(dt))
        .add(acc[i].multiply(0.5 * dt * dt));
      halfVel[i] = vel[i].add(acc[i].multiply(0.5 * dt));
    }

    Vector3D[] newAcc = computeAccelerations(newPos); // compute new accelerations based on new positions

    // update bodies with new positions and velocities
    for (int i = 0; i < bodyCount; i++) {
      CelestialBody b = includedBodies.get(i);
      Vector3D vNext = halfVel[i].add(newAcc[i].multiply(0.5 * dt));

      b.physicsState.setPosition(newPos[i]);
      b.physicsState.setVelocity(vNext);

      for (AfterBodyCalculationListener listener : calculationListeners) listener.afterBodyCalculation(b);
    }
  }

  // RK4 integration method
  private void stepRK4(double dt) {
    // TODO: update method to skip bodies not included in calculations
    int n = bodies.size();
    Vector3D[] p = new Vector3D[n];
    Vector3D[] v = new Vector3D[n];
    for (int i = 0; i < n; i++) {
      p[i] = bodies.get(i).physicsState.getPosition();
      v[i] = bodies.get(i).physicsState.getVelocity();
    }

    // k1
    Vector3D[] a1 = computeAccelerations(p);
    Vector3D[] k1p = new Vector3D[n];
    Vector3D[] k1v = new Vector3D[n];
    for (int i = 0; i < n; i++) { k1p[i] = v[i]; k1v[i] = a1[i]; }

    // k2
    Vector3D[] p2 = new Vector3D[n];
    Vector3D[] v2 = new Vector3D[n];
    for (int i = 0; i < n; i++) {
      p2[i] = p[i].add(k1p[i].multiply(0.5 * dt));
      v2[i] = v[i].add(k1v[i].multiply(0.5 * dt));
    }
    Vector3D[] a2 = computeAccelerations(p2);
    Vector3D[] k2p = new Vector3D[n];
    Vector3D[] k2v = new Vector3D[n];
    for (int i = 0; i < n; i++) { k2p[i] = v2[i]; k2v[i] = a2[i]; }

    // k3
    Vector3D[] p3 = new Vector3D[n];
    Vector3D[] v3 = new Vector3D[n];
    for (int i = 0; i < n; i++) {
      p3[i] = p[i].add(k2p[i].multiply(0.5 * dt));
      v3[i] = v[i].add(k2v[i].multiply(0.5 * dt));
    }
    Vector3D[] a3 = computeAccelerations(p3);
    Vector3D[] k3p = new Vector3D[n];
    Vector3D[] k3v = new Vector3D[n];
    for (int i = 0; i < n; i++) { k3p[i] = v3[i]; k3v[i] = a3[i]; }

    // k4
    Vector3D[] p4 = new Vector3D[n];
    Vector3D[] v4 = new Vector3D[n];
    for (int i = 0; i < n; i++) {
      p4[i] = p[i].add(k3p[i].multiply(dt));
      v4[i] = v[i].add(k3v[i].multiply(dt));
    }
    Vector3D[] a4 = computeAccelerations(p4);
    Vector3D[] k4p = new Vector3D[n];
    Vector3D[] k4v = new Vector3D[n];
    for (int i = 0; i < n; i++) { k4p[i] = v4[i]; k4v[i] = a4[i]; }

    // Combine
    for (int i = 0; i < n; i++) {
      CelestialBody b = bodies.get(i);
      Vector3D newP = p[i]
        .add(k1p[i].multiply(dt / 6.0))
        .add(k2p[i].multiply(dt / 3.0))
        .add(k3p[i].multiply(dt / 3.0))
        .add(k4p[i].multiply(dt / 6.0));

      Vector3D newV = v[i]
        .add(k1v[i].multiply(dt / 6.0))
        .add(k2v[i].multiply(dt / 3.0))
        .add(k3v[i].multiply(dt / 3.0))
        .add(k4v[i].multiply(dt / 6.0));

      b.physicsState.setPosition(newP);
      b.physicsState.setVelocity(newV);

      for (AfterBodyCalculationListener listener : calculationListeners) listener.afterBodyCalculation(b);
    }
  }

  // computes accelerations for all bodies given a positions array 
  private Vector3D[] computeAccelerations(Vector3D[] positions) {
    List<CelestialBody> includedBodies = getIncludedBodies();
    int bodyCount = includedBodies.size();
    Vector3D[] accelArr = new Vector3D[bodyCount];

    for (int i = 0; i < bodyCount; i++) {
      accelArr[i] = new Vector3D(0, 0, 0);
      
      Vector3D pi = positions[i];
      Vector3D ai = accelArr[i];
      
      for (int j = 0; j < bodyCount; j++) {
        CelestialBody body = includedBodies.get(j);
        if (i == j) continue; // don't compute against itself
        
        Vector3D delta = positions[j].subtract(pi);
        double r = delta.magnitude();
        if (r == 0) continue;

        // apply Newton's law of universal gravitation in vector form (F = G * (m1*m2) / r^2 * r̂)
        ai = ai.add(delta.multiply(GRAVITATIONAL_CONSTANT * body.getMass() / (r * r * r)));
      }
      accelArr[i] = ai;
    }
    return accelArr;
  }

  public double computeTotalEnergy() {
    double ke = 0.0, pe = 0.0;

    // Kinetic energy: ½ m v²
    for (CelestialBody b : bodies) {
        double v2 = b.physicsState.getVelocity().magnitudeSq();
        ke += 0.5 * b.getMass() * v2;
    }

    // Potential energy: -G m1 m2 / r
    for (int i = 0; i < bodies.size(); i++) {
        for (int j = i + 1; j < bodies.size(); j++) {
            CelestialBody b1 = bodies.get(i);
            CelestialBody b2 = bodies.get(j);
            double r = b1.physicsState.getPosition()
                         .subtract(b2.physicsState.getPosition())
                         .magnitude();
            if (r > 1e6) {  // avoid division by zero
                pe -= GRAVITATIONAL_CONSTANT * b1.getMass() * b2.getMass() / r;
            }
        }
    }

    return ke + pe;
}

private List<CelestialBody> getIncludedBodies() {
    List<CelestialBody> includedBodies = new ArrayList<>();
    for (CelestialBody body : bodies) {
        if (body.isIncludeInCalc()) {
            includedBodies.add(body);
        }
    }
    return includedBodies;
  }

  public void addStepListener(AfterStepListener listener) {
    this.stepListeners.add(listener);
  }

  public void removeStepListener(AfterStepListener listener) {
    this.stepListeners.remove(listener);
  }

  public void addBodyCalculationListener(AfterBodyCalculationListener listener) {
    this.calculationListeners.add(listener);
  }

  public void removeBodyCalculationListener(AfterBodyCalculationListener listener) {
    this.calculationListeners.remove(listener);
  }

  public void addRemoveBodyListener(AfterRemoveBodyListener listener) {
    this.removeBodyListeners.add(listener);
  }

  // not fond of the name here
  public void removeRemoveBodyListener(AfterRemoveBodyListener listener) {
    this.removeBodyListeners.remove(listener);
  }

  // simulation speed control
  public double getTimeScaleFactor() {
    return this.timeScaleFactor;
  }

  public void setTimeScaleFactor(double timeScaleFactor) {
    if (timeScaleFactor <= 0) return; // ignore invalid values
    this.timeScaleFactor = timeScaleFactor;
  }

  public double getTotalSimulatedSeconds() {
    return this.totalSimulatedSeconds;
  }

  public void resetElapsedTime() {
    this.totalSimulatedSeconds = 0.0;
    this.lastStepTime = 0;
  }



  /* 
    currently not in use.  was original addBody method but switched to using vectors fully instead of
    using polar coordinats and converting them to vectors.  keeping incase I add polar coords as
    an option later.
  */
  public void addBodyPolar(String name, double m, double r, double v, double a, double va) {
    Vector3D angleVector = Vector3D.fromPolar(r, Math.toRadians(a));      // get vector based on distance and angle from the Sun
    Vector3D velocityVector = Vector3D.fromPolar(v, Math.toRadians(va));  // get vector based on velocity and angle of direction 

    System.out.println("Angle given: " + a + ", Vector calculated: " + angleVector);
    System.out.println("Velocity given: " + v + ", Velocity Angle given: " + va + ", Vector calculated: " + velocityVector);
    CelestialBody newBody = new CelestialBody(name, m, angleVector, velocityVector);

    this.bodies.add(newBody);
  }
}
