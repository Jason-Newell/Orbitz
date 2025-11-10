package com.jasondreamsofcode;

import java.io.IOException;

import com.jasondreamsofcode.model.UniversalGravitySimulator;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX App
 */
public class App extends Application {
  private static final UniversalGravitySimulator simulator = new UniversalGravitySimulator();
  private static Scene scene;
 
  @Override
  public void start(Stage stage) throws IOException {
      scene = new Scene(loadFXML("view/primary"), 1800, 1000);
      stage.setScene(scene);
      stage.show();

 
  }

  public static void setRoot(String fxml) throws IOException {
      scene.setRoot(loadFXML(fxml));
  }

  public static Parent loadFXML(String fxml) throws IOException {
      FXMLLoader fxmlLoader = new FXMLLoader(App.class.getResource(fxml + ".fxml"));
      return fxmlLoader.load();
  }

  public static UniversalGravitySimulator getSimulator() { return simulator; }

  public static void main(String[] args) {
      launch();
  }

}