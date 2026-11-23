package com.jasondreamsofcode.viewmodel;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;

import com.jasondreamsofcode.App;
import com.jasondreamsofcode.model.CelestialBody;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.StringConverter;


public class CelestialTableController {
  // Removed: @FXML private HBox mainHBox;
  @FXML private TableView<CelestialBody> celestialTable;
  @FXML private TableColumn<CelestialBody, Boolean> includeInCalcColumn;
  @FXML private TableColumn<CelestialBody, Boolean> shouldRenderColumn;
  @FXML private TableColumn<CelestialBody, Color> colorColumn;
  @FXML private TableColumn<CelestialBody, String> nameColumn;
  @FXML private TableColumn<CelestialBody, Double> massColumn;
  @FXML private Pagination pagination;

  private final Dialog<Map<String, Object>> addBodyDialog = new Dialog<>();

  // 4 significant figures converter (scientific notation -> 1 digit before decimal + 3 after)
  private final StringConverter<Double> sig4Converter = new StringConverter<>() {
    @Override public String toString(Double value) {
      if (value == null) return "";
      if (value.isNaN() || value.isInfinite()) return value.toString();
      return String.format("%.3e", value); // 4 sig figs total
    }
    @Override public Double fromString(String text) {
      if (text == null || text.trim().isEmpty()) return null;
      return Double.parseDouble(text.trim());
    }
  };

  // Called by PrimaryController after load
  public void setMainHBox(javafx.scene.layout.HBox mainHBox) {
    celestialTable.minWidthProperty().bind(mainHBox.widthProperty().multiply(0.25)); // 25%
  }

  @FXML
  private void initialize() throws IOException {
    celestialTable.setEditable(true);
    // removed: reference to mainHBox (not available here)
    // celestialTable.minWidthProperty().bind(mainHBox.widthProperty().multiply(0.25));
    celestialTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
 
    nameColumn.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
    massColumn.setCellValueFactory(cellData -> cellData.getValue().massProperty().asObject());
    includeInCalcColumn.setCellValueFactory(cd -> cd.getValue().includeInCalcProperty());
    includeInCalcColumn.setCellFactory(CheckBoxTableCell.forTableColumn(includeInCalcColumn));
    shouldRenderColumn.setCellValueFactory(cd -> cd.getValue().shouldRenderProperty());
    shouldRenderColumn.setCellFactory(CheckBoxTableCell.forTableColumn(shouldRenderColumn));
    colorColumn.setCellValueFactory(cd -> cd.getValue().colorProperty());
    colorColumn.setCellFactory(col -> new TableCell<CelestialBody, Color>() {
      private final ColorPicker picker = new ColorPicker();

      {
        // style to only show the color square, not the dropdown arrow
        picker.getStyleClass().add("button"); 
        picker.setBackground(null);
        picker.setBorder(null);

        picker.setOnAction(e -> {
          CelestialBody b = getTableView().getItems().get(getIndex());
          if (b != null) b.setColor(picker.getValue());
        });
      }

      @Override
      protected void updateItem(Color value, boolean empty) {
        super.updateItem(value, empty);
        if (empty) {
          setGraphic(null);
        } else {
          picker.setValue(value != null ? value : Color.WHITE);
          setGraphic(picker);
        }
      }
    });

    // make "mass" column editable with 4 sig-fig formatted display
    massColumn.setCellFactory(TextFieldTableCell.forTableColumn(sig4Converter));
    massColumn.setOnEditCommit(event -> {
      CelestialBody body = event.getRowValue();
      Double newVal = event.getNewValue();
      if (newVal != null) body.setMass(newVal);
  
      Platform.runLater(this::autoSizeColumns);
    });

    celestialTable.setItems(App.getSimulator().bodies);

    // make non-name columns fixed to content; name column fills the rest
    // - lock widths for include/render/color/mass
    // - allow name to be the only resizable/flexible column
    Platform.runLater(() -> {
      autoSizeColumns();
      // keep widths fresh when data changes (add/remove)
      App.getSimulator().bodies.addListener((javafx.collections.ListChangeListener.Change<? extends CelestialBody> c) -> {
          autoSizeColumns();
      });
    });

    autoSizeColumns();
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

  // --- auto-sizing helpers ---

  private void autoSizeColumns() {
    // calculate content/header widths
    double includeW = headerWidth(includeInCalcColumn) + 12; // checkbox fits; header usually wider
    double renderW  = headerWidth(shouldRenderColumn) + 12;

    // colorPicker preferred width (computed)
    ColorPicker probe = new ColorPicker();
    double colorPickerW = probe.prefWidth(-1);
    double colorW = Math.max(headerWidth(colorColumn), colorPickerW) + 12;

    // mass column max string width with 4-sig-fig formatter across all rows
    double massContentW = measureMaxMassWidth();
    double massW = Math.max(headerWidth(massColumn), massContentW) + 16;

    // apply fixed widths to non-name columns
    lockWidth(includeInCalcColumn, includeW);
    lockWidth(shouldRenderColumn, renderW);
    lockWidth(colorColumn, colorW);
    lockWidth(massColumn, massW);

    // name column fills remaining space
    nameColumn.setResizable(true);
    nameColumn.setMinWidth(headerWidth(nameColumn) + 16);
    nameColumn.setPrefWidth(nameColumn.getMinWidth());
    nameColumn.setMaxWidth(Double.MAX_VALUE);
  }

  private double headerWidth(TableColumn<?, ?> col) {
    return textWidth(col.getText());
  }

  private double measureMaxMassWidth() {
    double max = 0.0;
    for (CelestialBody b : celestialTable.getItems()) {
        String s = sig4Converter.toString(b.getMass());
        max = Math.max(max, textWidth(s));
    }
    // if table is empty, ensure some reasonable width for editable cell
    if (max == 0.0) max = textWidth(sig4Converter.toString(0.0));
    return max;
  }

  private double textWidth(String s) {
    if (s == null) s = "";
    Text t = new Text(s);
    t.setFont(Font.getDefault());
    // small buffer for padding/graphics is added by caller
    return Math.ceil(t.getLayoutBounds().getWidth());
  }

  private void lockWidth(TableColumn<?, ?> col, double w) {
    col.setResizable(false);
    col.setMinWidth(w);
    col.setPrefWidth(w);
    col.setMaxWidth(w);
  }
}