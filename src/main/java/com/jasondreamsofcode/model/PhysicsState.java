package com.jasondreamsofcode.model;

public class PhysicsState {
  public Vector3D position, velocity, acceleration;
  
  public PhysicsState(Vector3D position, Vector3D velocity) {
    this.position = position;
    this.velocity = velocity;
    this.acceleration = new Vector3D(0, 0, 0);

    }

    public Vector3D getPosition(){ return position; }
    public Vector3D getVelocity(){ return velocity; }
    public Vector3D getAcceleration(){ return acceleration; }

    public void setPosition(Vector3D position){ this.position = position; }
    public void setVelocity(Vector3D velocity){ this.velocity = velocity; }
    public void setAcceleration(Vector3D acceleration){ this.acceleration = acceleration; }
}
