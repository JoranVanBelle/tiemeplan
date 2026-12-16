package io.joranvanbelle.tiemeplan.ui.component;

import javafx.beans.binding.StringBinding;
import javafx.scene.control.Label;

public class InfoLabel extends Label {

    public InfoLabel() {
        super();
        getStyleClass().add("info-label");
    }

    public InfoLabel(String text) {
        super(text);
        getStyleClass().add("info-label");
    }

    public InfoLabel textProperty(StringBinding value) {
        super.textProperty().bind(value);
        return this;
    }

}
