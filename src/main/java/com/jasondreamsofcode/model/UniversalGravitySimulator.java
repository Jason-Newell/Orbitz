package com.jasondreamsofcode.model;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

import javafx.animation.AnimationTimer;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.paint.Color;

public class UniversalGravitySimulator {
  // simulation listeners
  public interface AfterStepListener { void afterStep(long now, ObservableList<CelestialBody> bodies);}  // excecuted after each simulation step
  public interface AfterBodyCalculationListener { void afterBodyCalculation(CelestialBody body); } // executed after each body calculation during the simulation
  public interface AfterRemoveBodyListener { void afterRemoveBody(CelestialBody body); } // executed after a body is removed from the simulation

  private static final double DEFAULT_TIME_SCALE_FACTOR = 500000; // how much faster than real time the simulation runs by
  //private static final double DEFAULT_DELTA_TIME = 0.1;
  private final List<AfterStepListener> stepListeners = new ArrayList<>();
  private final List<AfterBodyCalculationListener> calculationListeners = new ArrayList<>();
  private final List<AfterRemoveBodyListener> removeBodyListeners = new ArrayList<>(); 

  public static final double GRAVITATIONAL_CONSTANT = 6.67430e-11;
  public static final double SOLAR_MASS = 1.989e30;
  public final ObservableList<CelestialBody> bodies = FXCollections.observableArrayList();  // the list of celestial bodies to include in the simulation
  
  //private final List<CelestialBody> bodiesQue = new ArrayList<>();  // a que to hold newly added bodies until it's (thread) safe to do so 
  private CelestialBody referenceBody;  // the sun
  //private final double deltaT; // time interval between steps (in seconds)
  
  //private double scaledDeltaT;
  private boolean simulationRunning = false;
  private AnimationTimer simulationTimer;
  private double timeScaleFactor; // how fast to speed the simulation up by
  private int counter = 0;
  private long lastStepTime;  //  the last time a simulation step was ran. used to calculate deltaT
  private double totalSimulatedSeconds = 0.0;
 
  public UniversalGravitySimulator(double timeScaleFactor) {
    //this.deltaT = deltaTime;
    this.timeScaleFactor = timeScaleFactor;
    /*
    this.referenceBody = new CelestialBody(  // TODO: allow custom reference body to be add during init
      "The Sun", 
      SOLAR_MASS, 
      new Vector3D(0.0, 0.0, 0.0),
      new Vector3D(0.0, 0.0, 0.0)
    );
    this.bodies.add(this.referenceBody);
    */
    this.referenceBody = null;
    // adding earth temporarily for testing
    CelestialBody earth = new CelestialBody(
      "Earth", 
      6.972e+24, 
      //5.972e+24, 
      new Vector3D(1.115650771154707E+11, 9.611227975130765E+10, 0.0),
      new Vector3D(-2.591533120721046E+04, 2.246478815407695E+04, 0.0 )
      //new Vector3D(-1.991533120721046E+04, 2.246478815407695E+04, 0.0 )
    );

    System.out.println(earth);
    //this.bodies.add(earth);

    // add temp earth (based on Horizons data) for testing
    /*this.addBodyCartesian(
      "Earth2", 
      5.972e+24, 
      96563926556.02923,
      111025121699.4993,
      13304343.6274156,
      -22958.82372782065,
      19419.54993735597,
      -0.4115315610713211
    );*/

    this.populateDefaultBodies();
    this.simulationTimer = initTimer();
    
  }

  public UniversalGravitySimulator() {
    this(DEFAULT_TIME_SCALE_FACTOR);
  }

  private void populateDefaultBodies() {
    String[] innerPlanets = { 
      "10", // Sun
      "199", // Mercury
      "299", // Venus
      "399", // Earth
      "499"  // Mars
    };

    HorizonsAPIClient apiClient = new HorizonsAPIClient();
    String startDT = java.time.LocalDateTime.now().toString();
    String stopDT = java.time.LocalDateTime.now().plusMinutes(1).toString();
    System.out.println(startDT);

    for (String planetCode : innerPlanets) {
      try {
        JSONObject result = apiClient.getEphemeris(
          planetCode,
          "500@0",  // center = solar system barycenter
          startDT,
          stopDT,
          "1"
        );

        JSONObject bodyData = HorizonsAPIClient.parseData(result.get("result").toString());
        System.out.println("Ephemeris for " + planetCode + ": " + bodyData.toString(2));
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
        String name = bodyInfo.getString("Target body name").trim();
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

        
      } catch (Exception e) {
        e.printStackTrace();
      }
    }
  }

  private AnimationTimer initTimer() {
    return new AnimationTimer() {
      
      @Override
      public void handle(long now) {
        // calculate deltaT based on user provided time scale factor and the time difference 
        // between now and last time the step happened
        if (lastStepTime > 0) {
          double deltaSeconds = (now - lastStepTime) / 1_000_000_000.0;
          double deltaT = timeScaleFactor * deltaSeconds; // real time scaled by time scale factor
          double maxDelta = 3600 * 8760; // cap deltaT to 1 year max to avoid large jumps
          if (deltaT > maxDelta) deltaT = maxDelta;
          step(deltaT); // perform calculations
          //System.out.println("stepped with deltaT: " + deltaT + " seconds");
        }
    
        lastStepTime = now;

        // run after step listeners
        for (AfterStepListener listener : stepListeners) {
          listener.afterStep(now, bodies);
        }
      }
    };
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

    // add new body to the que so it can be added at the beginning of the simulation loop (vs during the loop)
    /* depreciated.  now using animationTimer which runs on the application thread (no need to ensure thread safe-ness)
    synchronized (this.bodiesQue) {
        this.bodiesQue.add(newBody);
    }
    */

    this.bodies.add(newBody);
  }

  public void addBodyCartesian(String name, double m, double x, double y, double z, double vx, double vy, double vz) {
    Vector3D positionVector = new Vector3D(x, y, z);
    Vector3D velocityVector = new Vector3D(vx, vy, vz);
    CelestialBody newBody = new CelestialBody(name, m, positionVector, velocityVector);

    if (name.contains("Sun")) this.referenceBody = newBody; // set reference body if this is the sun
    newBody.setGraphicColor(Color.color(Math.random(), Math.random(), Math.random())); // set random color for graphic representation
    System.out.println(newBody);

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
    this.simulationTimer.start();
   
  }

  public void stop() {
    if (!this.simulationRunning) return;

    this.simulationRunning = false;
    this.simulationTimer.stop();
  }

  // not in use (keeping incase I change integration method or add options for another method)
  private void computeForces() {
    // reset all accelerations back to 0
    for (CelestialBody body : this.bodies) {
      body.physicsState.getAcceleration().setX(0);
      body.physicsState.getAcceleration().setY(0);
    }

    // now calculate forces between bodies
    int bodyCount = this.bodies.size(); 
    for (int i = 0; i < bodyCount; i++) {
      CelestialBody body1 = this.bodies.get(i);
      for (int j = i + 1; j < bodyCount; j++) {
        CelestialBody body2 = this.bodies.get(j);

        // calculate distance from each other based on x,y position
        Vector3D deltaR = body2.physicsState.getPosition().subtract(body1.physicsState.getPosition());  
        double r = deltaR.magnitude(); 

        // calculate gravitational force between the two bodies
        double gfm = (GRAVITATIONAL_CONSTANT * body1.getMass() * body2.getMass()) / (r * r);
        Vector3D gf = deltaR.normalize().multiply(gfm);

        // update accelerations based on computer force, but don't update the sun's  (a = F/M) 
        PhysicsState b1ps = body1.physicsState;
        PhysicsState b2ps = body2.physicsState;
        Vector3D b1AccelVector = b1ps.getAcceleration();
        Vector3D b2AccelVector = b2ps.getAcceleration();

        
        if (body1 != this.referenceBody) b1ps.setAcceleration(
          b1AccelVector.add(
            gf.divide(body1.getMass())
          )
        );

        if (body2 != this.referenceBody) b2ps.setAcceleration(
          b2AccelVector.add(
            gf.divide(body2.getMass())
          )
        );
      }
    }
  }

  public Vector3D computeForce(double mass1, Vector3D positionVector1, double mass2, Vector3D positionVector2) {
    double G = UniversalGravitySimulator.GRAVITATIONAL_CONSTANT;

    // calculate distance from each other based on x,y position
    Vector3D deltaR = positionVector2.subtract(positionVector1);  
    double r = deltaR.magnitude(); 

    if (r == 0) return new Vector3D(0.0, 0.0, 0.0);  // avoid divizion by zero

    // calculate gravitational force between the two bodies
    double gfm = (G * mass1 * mass2) / (r * r);
    
    return deltaR.normalize().multiply(gfm);
  }
  
  private Vector3D computeAcceleration(CelestialBody body, Vector3D position) {
    Vector3D a = new Vector3D(0, 0, 0);

    // calculate forces between all the bodies
    for (CelestialBody otherBody : bodies) {
      if (otherBody == body) continue;

      Vector3D gf = computeForce(body.getMass(), position, otherBody.getMass(), otherBody.physicsState.getPosition()); // get force as 3D Vector
      a = a.add(gf.divide(body.getMass())); // update acceleration based on computed force (a = F/M) 
    }

    return a;
  }

  private void step(double deltaT) {
    totalSimulatedSeconds += deltaT;

    // add any newly added bodies from the que into the bodies list
    /* depreciated.  now using animationTimer which runs on the application thread (no need to ensure thread safe-ness)
    synchronized (bodiesQue) {
        bodies.addAll(bodiesQue);
        bodiesQue.clear();
    }*/

    // loop through each body and calculate new position based on all the other bodies
    for (CelestialBody body : bodies) {
      //if (body == referenceBody) continue; // the reference body is stationary, so don't compute. 
      //System.out.println(body.getName() + " - " + counter);
      // using RK4 integration mehod: change in position = 1/6(k1 + 2k2 + 2k3 + k4)
      // before we start the k-orders, get the initial position/velocity to build upon
      Vector3D initPosition = body.physicsState.getPosition();
      Vector3D initVelocity = body.physicsState.getVelocity();
      Vector3D tempPosition, tempVelocity,
                k1v, k1p, k2v, k2p, k3v, k3p, k4v, k4p;
      double kScaler = 0.5;

      // k1
      k1v = computeAcceleration(body, initPosition).multiply(deltaT);
      k1p = initVelocity.multiply(deltaT);
      tempPosition = initPosition.add(k1p.multiply(kScaler));
      tempVelocity = initVelocity.add(k1v.multiply(kScaler));

      // k2
      k2v = computeAcceleration(body, tempPosition).multiply(deltaT);
      k2p = tempVelocity.multiply(deltaT);
      tempPosition = initPosition.add(k2p.multiply(kScaler));
      tempVelocity = initVelocity.add(k2v.multiply(kScaler));

      // k3
      k3v = computeAcceleration(body, tempPosition).multiply(deltaT);
      k3p = tempVelocity.multiply(deltaT);
      tempPosition = initPosition.add(k3p.multiply(kScaler));
      tempVelocity = initVelocity.add(k3v.multiply(kScaler));

      // k4
      k4v = computeAcceleration(body, tempPosition).multiply(deltaT);
      k4p = tempVelocity.multiply(deltaT);
      
      // update position and velocity: delta = 1/6(k1 + 2k2 + 2k3 + k4)
      Vector3D newPos = body.physicsState.getPosition().add(
        k1p.add(k2p.multiply(2))
        .add(k3p.multiply(2))
        .add(k4p)
        .multiply(1.0 / 6.0)
      );

      Vector3D newVel = body.physicsState.getVelocity().add(
        k1v.add(k2v.multiply(2))
        .add(k3v.multiply(2))
        .add(k4v)
        .multiply(1.0 / 6.0)
      );

      body.physicsState.setPosition(newPos);
      body.physicsState.setVelocity(newVel);

      // run after body calculation listeners
      for (AfterBodyCalculationListener listener : calculationListeners) {
        listener.afterBodyCalculation(body);
      }
      counter++;
    }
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
  public void RemoveRemoveBodyListener(AfterRemoveBodyListener listener) {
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
}
