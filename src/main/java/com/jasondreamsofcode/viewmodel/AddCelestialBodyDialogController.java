package com.jasondreamsofcode.viewmodel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;

public class AddCelestialBodyDialogController {

  @FXML private TextField nameField;
  @FXML private TextField massField;
  @FXML private TextField distanceField;
  @FXML private TextField angleField;
  @FXML private TextField velocityField;
  @FXML private TextField velocityAngleField;


  // Initialize method for additional setup after FXML loading
  @FXML
  public void initialize() {
    //addButton.setDisable(true);
    //addFieldValidation(disabled -> addButton.setDisable(disabled));
  }

  // Field validation for enabling/disabling the "Add" button
  public void addFieldValidation(Consumer<Boolean> validationCallback) {
    nameField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    massField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    distanceField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    angleField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    velocityField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    velocityAngleField.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
  }

  private boolean areAnyFieldsEmpty() {
    return nameField.getText().isEmpty() || massField.getText().isEmpty() ||
      distanceField.getText().isEmpty() || angleField.getText().isEmpty() ||
      velocityField.getText().isEmpty() || velocityAngleField.getText().isEmpty();
  }   

  public Map<String, Object> getInputValues() {
    Map<String, Object> values = new HashMap<>();
    try {
        values.put("name", nameField.getText());
        values.put("mass", Double.parseDouble(massField.getText()));
        values.put("distance", Double.parseDouble(distanceField.getText()));
        values.put("angle", Double.parseDouble(angleField.getText()));
        values.put("velocity", Double.parseDouble(velocityField.getText()));
        values.put("velocityAngle", Double.parseDouble(velocityAngleField.getText()));
    } catch (NumberFormatException e) {
        e.printStackTrace(); // Or show an error to the user
    }
    return values;
  }
}
