package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.viewmodel.TimeslotViewModel;

import javafx.util.StringConverter;

public class TimeslotStringConverter extends StringConverter<TimeslotViewModel> {
    @Override
    public String toString(TimeslotViewModel object) {
        return object == null ? "" : object.getDayOfWeek() + " " + object.getStartTime();
    }

    @Override
    public TimeslotViewModel fromString(String string) {
        return null;
    }
}
