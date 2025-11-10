package com.jasondreamsofcode.viewmodel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;

public class AddCelestialBodyDialogController {

  @FXML private TextField nameField;
  @FXML private TextField massField;
  @FXML private TextField positionFieldX;
  @FXML private TextField positionFieldY;
  @FXML private TextField positionFieldZ;
  @FXML private TextField velocityFieldX;
  @FXML private TextField velocityFieldY;
  @FXML private TextField velocityFieldZ;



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

    positionFieldX.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    positionFieldY.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    positionFieldZ.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    
    velocityFieldX.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    velocityFieldY.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
    velocityFieldZ.textProperty().addListener((obs, oldVal, newVal) -> validationCallback.accept(areAnyFieldsEmpty()));
  }

  private boolean areAnyFieldsEmpty() {
    return nameField.getText().isEmpty() || massField.getText().isEmpty() ||
      positionFieldX.getText().isEmpty() || positionFieldY.getText().isEmpty() ||
      positionFieldZ.getText().isEmpty() || velocityFieldX.getText().isEmpty() || 
      velocityFieldY.getText().isEmpty() || velocityFieldZ.getText().isEmpty();
  }   

  public Map<String, Object> getInputValues() {
    Map<String, Object> values = new HashMap<>();
    try {
        values.put("name", nameField.getText());
        values.put("mass", Double.valueOf(massField.getText()));
        values.put("positionX", Double.valueOf(positionFieldX.getText()));
        values.put("positionY", Double.valueOf(positionFieldY.getText()));
        values.put("positionZ", Double.valueOf(positionFieldZ.getText()));
        values.put("velocityX", Double.valueOf(velocityFieldX.getText()));
        values.put("velocityY", Double.valueOf(velocityFieldY.getText()));
        values.put("velocityZ", Double.valueOf(velocityFieldZ.getText()));
    } catch (NumberFormatException e) {
        e.printStackTrace(); // Or show an error to the user
    }
    return values;
  }
}
