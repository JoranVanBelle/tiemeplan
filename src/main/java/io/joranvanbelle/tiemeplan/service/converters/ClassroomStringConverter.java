package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.viewmodel.ClassroomViewModel;

import javafx.util.StringConverter;

public class ClassroomStringConverter extends StringConverter<ClassroomViewModel> {
    @Override
    public String toString(ClassroomViewModel object) {
        return object == null ? "" : object.getName();
    }

    @Override
    public ClassroomViewModel fromString(String string) {
        return null;
    }
}
