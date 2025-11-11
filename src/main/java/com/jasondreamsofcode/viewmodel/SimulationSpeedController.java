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
    speedSlider.setValue(currentSpeed);
    speedValueLabel.setText(String.format("%.2fx", currentSpeed));

    // listen for changes and update simulator
    speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
      double v = newVal.doubleValue();
      App.getSimulator().setTimeScaleFactor(v);
      speedValueLabel.setText(String.format("%.2fx", v));
    });
  }
}
