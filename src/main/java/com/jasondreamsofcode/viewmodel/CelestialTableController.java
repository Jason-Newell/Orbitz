package com.jasondreamsofcode.viewmodel;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

import com.jasondreamsofcode.App;
import com.jasondreamsofcode.model.CelestialBody;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.Callback;
import javafx.util.converter.DoubleStringConverter;

public class CelestialTableController {
    @FXML private TableView<CelestialBody> celestialTable;
    @FXML private TableColumn<CelestialBody, String> nameColumn;
    @FXML private TableColumn<CelestialBody, Double> massColumn;
    @FXML private TableColumn<CelestialBody, Double> distanceColumn;
    @FXML private TableColumn<CelestialBody, String> positionColumn;
    @FXML private TableColumn<CelestialBody, Double> velocityColumn;
    @FXML private Pagination pagination;

    private final Dialog<Map<String, Object>> addBodyDialog = new Dialog<>();

    @FXML
    private void initialize() throws IOException {
      nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
      massColumn.setCellValueFactory(cellData -> cellData.getValue().massProperty().asObject());
      distanceColumn.setCellValueFactory(cellData -> cellData.getValue().distanceProperty().asObject());
      positionColumn.setCellValueFactory(cellData -> cellData.getValue().positionProperty());
      velocityColumn.setCellValueFactory(cellData -> cellData.getValue().velocityProperty().asObject());

        // Making mass column editable
        massColumn.setCellFactory(TextFieldTableCell.forTableColumn(new DoubleStringConverter()));
        massColumn.setOnEditCommit(event -> {
            CelestialBody body = event.getRowValue();
            body.setMass(event.getNewValue());
        });

        // Formatting for double columns to match column width
        Callback<TableColumn<CelestialBody, Double>, TableCell<CelestialBody, Double>> formatFactory = col -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else {
                    // Format based on column width
                    setText(String.format("%." + (getWidth() > 100 ? 2 : 1) + "e", value));
                }
            }
        };
        massColumn.setCellFactory(formatFactory);
        distanceColumn.setCellFactory(formatFactory);
        velocityColumn.setCellFactory(formatFactory);

        celestialTable.setItems(App.getSimulator().bodies);


        initAddBodyDialog();

    }

    // since dialog is not a visual node itself and can't created in a fxml file, 
    // add the fmxml as the dialog's root pane
    private void initAddBodyDialog() throws IOException{
      FXMLLoader loader = new FXMLLoader(App.class.getResource("view/AddCelestialDialog.fxml"));     
      addBodyDialog.setDialogPane(loader.load());
      
      AddCelestialBodyDialogController controller = loader.getController();
      addBodyDialog.setResultConverter(button -> {
        if (button == ButtonType.OK) { 
          return controller.getInputValues(); 
        }

        return null;
      });
    }

    @FXML
    private void showAddPopup() {
        Optional<Map<String, Object>> result = addBodyDialog.showAndWait();

        result.ifPresent(values -> {
          App.getSimulator().addBodyCartesian(
            (String) values.get("name"),
            (double) values.get("mass"),
            (double) values.get("positionX"),
            (double) values.get("positionY"),
            (double) values.get("positionZ"),
            (double) values.get("velocityX"),
            (double) values.get("velocityY"),
            (double) values.get("velocityZ")
          );
        });
    }

    @FXML
    private void deleteSelected() {
        CelestialBody selected = celestialTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            App.getSimulator().removeBody(selected);
        }
    }
}