package com.jasondreamsofcode.viewmodel;

import com.jasondreamsofcode.App;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;

public class SimulationSpeedController {
  @FXML private Slider speedSlider;
  @FXML private Label speedValueLabel;

  @FXML
  public void initialize() {
    // initialize slider to current simulator speed
    double currentSpeed = App.getSimulator().getTimeScaleFactor();
    speedSlider.setValue(1.0);
    speedValueLabel.setText(String.format("%.2fx", 1.0));

    // listen for changes and update simulator
    speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
      double referenceSpeed = App.getSimulator().getTimeScaleFactor() / oldVal.doubleValue();
      System.out.println("referenceSpeed: " + referenceSpeed);
      double v = newVal.doubleValue();
      App.getSimulator().setTimeScaleFactor(v * referenceSpeed);
      System.out.println("New speed: " + (v * referenceSpeed));
      speedValueLabel.setText(String.format("%.2fx", v));
    });
  }
}
