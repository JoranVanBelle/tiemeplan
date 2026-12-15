package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.viewmodel.StudentGroupViewModel;

import javafx.util.StringConverter;

public class StudentGroupStringConverter extends StringConverter<StudentGroupViewModel> {
    @Override
    public String toString(StudentGroupViewModel object) {
        if (object == null)
            return "";
        return object.name() + " (" + object.size() + ")";
    }

    @Override
    public StudentGroupViewModel fromString(String string) {
        return null;
    }
}
