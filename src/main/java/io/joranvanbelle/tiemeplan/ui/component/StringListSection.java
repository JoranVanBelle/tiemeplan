package io.joranvanbelle.tiemeplan.ui.component;

import io.joranvanbelle.tiemeplan.ui.dialog.Dialogs;

import javafx.beans.binding.StringBinding;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class StringListSection extends VBox {

    public StringListSection(
            StringBinding addLabelBinding,
            StringBinding promptBinding,
            StringBinding existingLabelBinding,
            ObservableList<String> items,
            StringBinding duplicateTitleBinding,
            StringBinding duplicateMessageBinding,
            StringBinding removeSelectedBinding,
            StringBinding emptyListBinding) {
        setSpacing(10);
        setPadding(new Insets(8));

        HBox form = new HBox(8);
        form.setAlignment(Pos.CENTER_LEFT);
        TextField field = new TextField();
        field.promptTextProperty().bind(promptBinding);
        HBox.setHgrow(field, Priority.ALWAYS);
        Button addBtn = new Button("Add");
        addBtn.getStyleClass().add("secondary-button");
        addBtn.setOnAction(e -> {
            String value = field.getText();
            if (value == null || value.trim().isEmpty()) {
                return;
            }
            String trimmed = value.trim();
            boolean exists = items.stream().anyMatch(item -> item.equalsIgnoreCase(trimmed));
            if (exists) {
                Dialogs.warning(duplicateTitleBinding, duplicateMessageBinding);
                field.requestFocus();
                field.selectAll();
                return;
            }
            items.add(trimmed);
            field.clear();
            field.requestFocus();
        });
        form.getChildren().addAll(field, addBtn);

        ListView<String> list = new ListView<>(items);
        var emptyLabel = new Label();
        emptyLabel.textProperty().bind(emptyListBinding);
        list.setPlaceholder(emptyLabel);
        list.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        list.setEditable(true);
        list.setCellFactory(TextFieldListCell.forListView());
        list.setPrefHeight(160);
        list.setMinHeight(140);

        list.setOnEditCommit(event -> {
            int index = event.getIndex();
            if (index < 0 || index >= items.size()) {
                return;
            }
            String oldName = items.get(index);
            String newName = event.getNewValue() == null ? "" : event.getNewValue().trim();
            if (newName.isEmpty()) {
                list.getItems().set(index, oldName);
                return;
            }
            boolean exists = items.stream()
                    .anyMatch(item -> !item.equals(oldName) && item.equalsIgnoreCase(newName));
            if (exists) {
                Dialogs.warning(duplicateTitleBinding, duplicateMessageBinding);
                list.getItems().set(index, oldName);
                return;
            }
            items.set(index, newName);
        });

        Button removeBtn = new Button();
        removeBtn.textProperty().bind(removeSelectedBinding);
        removeBtn.getStyleClass().add("ghost-button");
        removeBtn.setOnAction(e -> {
            String selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) {
                items.remove(selected);
            }
        });

        var addLabel = new Label();
        addLabel.textProperty().bind(addLabelBinding);
        var existingLabel = new Label();
        existingLabel.textProperty().bind(existingLabelBinding);
        getChildren().addAll(addLabel, form, existingLabel, list, removeBtn);
    }
}
