package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.converters.StudentGroupStringConverter;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.navigation.ViewProvider;
import io.joranvanbelle.tiemeplan.viewmodel.CourseViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.StudentGroupViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.CheckBoxListCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class CoursesView implements ViewProvider {

    private final ScenarioViewModel scenarioViewModel;
    private final LanguageService languageService;

    public CoursesView(ScenarioViewModel scenarioViewModel, LanguageService languageService) {
        this.scenarioViewModel = scenarioViewModel;
        this.languageService = languageService;
    }

    @Override
    public Node getView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(24));

        VBox header = new VBox(4);
        header.getStyleClass().add("screen-header");
        Label titleLabel = new Label();
        titleLabel.textProperty().bind(languageService.text("courses.title"));
        titleLabel.getStyleClass().add("screen-title");
        InfoLabel subtitleLabel = new InfoLabel();
        subtitleLabel.textProperty().bind(languageService.text("courses.subtitle"));
        subtitleLabel.getStyleClass().add("screen-subtitle");
        header.getChildren().addAll(titleLabel, subtitleLabel);
        root.setTop(header);

        TableView<CourseViewModel> table = new TableView<>(scenarioViewModel.courses());
        var emptyLabel = new InfoLabel();
        emptyLabel.textProperty().bind(languageService.text("courses.overview.empty"));
        table.setPlaceholder(emptyLabel);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        TableColumn<CourseViewModel, String> orderCol = new TableColumn<>("#");
        orderCol.setMaxWidth(50);
        orderCol.setMinWidth(50);
        orderCol.setCellValueFactory(
                c -> new SimpleStringProperty(String.valueOf(table.getItems().indexOf(c.getValue()) + 1)));

        TableColumn<CourseViewModel, String> teacherCol = new TableColumn<>();
        teacherCol.textProperty().bind(languageService.text("courses.overview.teacher.column"));
        teacherCol.setCellValueFactory(c -> c.getValue().teacherProperty());

        TableColumn<CourseViewModel, String> subjectCol = new TableColumn<>();
        subjectCol.textProperty().bind(languageService.text("courses.overview.subject.column"));
        subjectCol.setCellValueFactory(c -> c.getValue().subjectProperty());

        TableColumn<CourseViewModel, String> groupsCol = new TableColumn<>();
        groupsCol.textProperty().bind(languageService.text("courses.overview.student-groups.column"));
        groupsCol.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> {
                    StringBuilder sb = new StringBuilder();
                    for (StudentGroupViewModel g : c.getValue().studentGroups()) {
                        if (!sb.isEmpty())
                            sb.append(", ");
                        sb.append(g.name());
                    }
                    return sb.toString();
                },
                c.getValue().studentGroups()));

        TableColumn<CourseViewModel, Number> countCol = new TableColumn<>();
        countCol.textProperty().bind(languageService.text("courses.overview.participants.column"));
        countCol.setCellValueFactory(c -> c.getValue().participantCountBinding());

        TableColumn<CourseViewModel, Void> reorderCol = new TableColumn<>();
        reorderCol.textProperty().bind(languageService.text("courses.overview.reorder.column"));
        reorderCol.setMaxWidth(120);
        reorderCol.setMinWidth(110);
        reorderCol.setCellFactory(_ -> new TableCell<>() {
            private final Button upBtn = new Button("↑");
            private final Button downBtn = new Button("↓");
            private final HBox box = new HBox(4, upBtn, downBtn);

            {
                upBtn.getStyleClass().add("ghost-button");
                downBtn.getStyleClass().add("ghost-button");

                var tooltipUpText = languageService.text("courses.overview.reorder.button-up.tool-tip");
                var tooltipDownText = languageService.text("courses.overview.reorder.button-down.tool-tip");

                upBtn.accessibleTextProperty().bind(tooltipUpText);
                downBtn.accessibleTextProperty().bind(tooltipDownText);
                var tooltipUp = new Tooltip();
                tooltipUp.textProperty().bind(tooltipUpText);
                upBtn.setTooltip(tooltipUp);

                var tooltipDown = new Tooltip();
                tooltipDown.textProperty().bind(tooltipDownText);
                downBtn.setTooltip(tooltipDown);

                upBtn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx > 0) {
                        moveCourse(table, idx, idx - 1);
                    }
                });
                downBtn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < scenarioViewModel.courses().size() - 1) {
                        moveCourse(table, idx, idx + 1);
                    }
                });
                box.setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    int idx = getIndex();
                    upBtn.setDisable(idx <= 0);
                    downBtn.setDisable(idx < 0 || idx >= scenarioViewModel.courses().size() - 1);
                    setGraphic(box);
                }
            }
        });

        table.getColumns().addAll(orderCol, teacherCol, subjectCol, groupsCol, countCol, reorderCol);

        table.setRowFactory(tv -> {
            TableRow<CourseViewModel> row = new TableRow<>();
            row.setOnDragDetected(event -> {
                if (!row.isEmpty()) {
                    var idx = row.getIndex();
                    Dragboard db = row.startDragAndDrop(TransferMode.MOVE);
                    ClipboardContent cc = new ClipboardContent();
                    cc.putString(String.valueOf(idx));
                    db.setContent(cc);
                    row.setOpacity(0.5);
                    event.consume();
                }
            });
            row.setOnDragDone(event -> {
                row.setOpacity(1.0);
                event.consume();
            });
            row.setOnDragOver(event -> {
                if (event.getGestureSource() != row && event.getDragboard().hasString()) {
                    event.acceptTransferModes(TransferMode.MOVE);
                }
                event.consume();
            });
            row.setOnDragDropped(event -> {
                Dragboard db = event.getDragboard();
                boolean success = false;
                if (db.hasString()) {
                    int draggedIdx = Integer.parseInt(db.getString());
                    int dropIdx = row.isEmpty() ? table.getItems().size() - 1 : row.getIndex();
                    if (draggedIdx >= 0 && draggedIdx < scenarioViewModel.courses().size()) {
                        if (dropIdx >= scenarioViewModel.courses().size()) {
                            dropIdx = scenarioViewModel.courses().size() - 1;
                        }
                        if (draggedIdx != dropIdx) {
                            moveCourse(table, draggedIdx, dropIdx);
                        }
                        success = true;
                    }
                }
                event.setDropCompleted(success);
                event.consume();
            });
            return row;
        });

        VBox tableBox = new VBox(12);
        tableBox.getChildren().add(table);
        VBox.setVgrow(table, Priority.ALWAYS);

        HBox actions = new HBox(8);
        Button addBtn = new Button();
        addBtn.textProperty().bind(languageService.text("courses.add.button"));
        addBtn.getStyleClass().add("primary-button");
        addBtn.setOnAction(_ -> showAddDialog());
        Button removeBtn = new Button();
        removeBtn.textProperty().bind(languageService.text("courses.remove.button"));
        removeBtn.getStyleClass().add("ghost-button");
        removeBtn.setOnAction(e -> {
            var sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                int idx = table.getSelectionModel().getSelectedIndex();
                scenarioViewModel.removeCourse(sel);
                if (idx >= 0 && idx < table.getItems().size()) {
                    table.getSelectionModel().select(idx);
                } else if (!table.getItems().isEmpty()) {
                    table.getSelectionModel().selectLast();
                }
            }
        });
        Button moveUp = new Button();
        moveUp.textProperty().bind(languageService.text("courses.overview.reorder.button-up"));
        moveUp.getStyleClass().add("secondary-button");
        moveUp.setOnAction(e -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx > 0) {
                moveCourse(table, idx, idx - 1);
            }
        });
        Button moveDown = new Button();
        moveDown.textProperty().bind(languageService.text("courses.overview.reorder.button-down"));
        moveDown.getStyleClass().add("secondary-button");
        moveDown.setOnAction(e -> {
            int idx = table.getSelectionModel().getSelectedIndex();
            if (idx >= 0 && idx < scenarioViewModel.courses().size() - 1) {
                moveCourse(table, idx, idx + 1);
            }
        });
        actions.getChildren().addAll(addBtn, moveUp, moveDown, removeBtn);
        tableBox.getChildren().add(actions);

        root.setCenter(tableBox);
        return root;
    }

    private void moveCourse(TableView<CourseViewModel> table, int from, int to) {
        scenarioViewModel.moveCourse(from, to);
        table.refresh();
        table.getSelectionModel().select(to);
    }

    private void showAddDialog() {
        Dialog<CourseViewModel> dialog = new Dialog<>();
        dialog.titleProperty().bind(languageService.text("courses.dialog.title"));
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));

        ComboBox<String> teacherCombo = new ComboBox<>(scenarioViewModel.teachers());
        teacherCombo.promptTextProperty().bind(languageService.text("courses.dialog.select.teacher"));
        ComboBox<String> subjectCombo = new ComboBox<>(scenarioViewModel.subjects());
        subjectCombo.promptTextProperty().bind(languageService.text("courses.dialog.select.subject"));

        Map<StudentGroupViewModel, BooleanProperty> selections = new HashMap<>();
        for (StudentGroupViewModel group : scenarioViewModel.studentGroups()) {
            selections.put(group, new SimpleBooleanProperty(false));
        }

        Label groupsLabel = new Label();
        groupsLabel.textProperty().bind(languageService.text("courses.dialog.select.student-groups"));
        ListView<StudentGroupViewModel> groupsList = new ListView<>(scenarioViewModel.studentGroups());
        groupsList.setCellFactory(CheckBoxListCell.forListView(selections::get, new StudentGroupStringConverter()));

        var teacherLabel = new Label();
        teacherLabel.textProperty().bind(languageService.text("courses.dialog.select.teacher.label"));
        var subjectLabel = new Label();
        subjectLabel.textProperty().bind(languageService.text("courses.dialog.select.subject.label"));

        content.getChildren().addAll(teacherLabel, teacherCombo, subjectLabel, subjectCombo,
                groupsLabel, groupsList);
        dialog.getDialogPane().setContent(content);

        Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
        List<Observable> dependencies = new ArrayList<>();
        dependencies.add(teacherCombo.valueProperty());
        dependencies.add(subjectCombo.valueProperty());
        dependencies.addAll(selections.values());
        okButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> teacherCombo.getValue() == null || subjectCombo.getValue() == null
                        || selections.values().stream().noneMatch(BooleanProperty::get),
                dependencies.toArray(Observable[]::new)));

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) {
                return null;
            }
            CourseViewModel course = new CourseViewModel(teacherCombo.getValue(), subjectCombo.getValue());
            selections.forEach((group, selected) -> {
                if (selected.get() && !course.studentGroups().contains(group)) {
                    course.studentGroups().add(group);
                }
            });
            return course;
        });

        dialog.showAndWait().ifPresent(course -> scenarioViewModel.courses().add(course));
    }
}
