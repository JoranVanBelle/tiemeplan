package io.joranvanbelle.tiemeplan.ui.component;

import javafx.scene.control.Label;

public class InfoLabel extends Label {

    public InfoLabel(String text) {
        super(text);
        getStyleClass().add("info-label");
    }

}
