package io.joranvanbelle.tiemeplan.service.converters;

import javafx.util.StringConverter;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class TimeStringConverter extends StringConverter<LocalTime> {

    private final DateTimeFormatter TIME_FMT;

    public TimeStringConverter(DateTimeFormatter timeFmt) {
        TIME_FMT = timeFmt;
    }

    @Override
    public String toString(LocalTime value) {
        return value == null ? "" : TIME_FMT.format(value);
    }

    @Override
    public LocalTime fromString(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(text.trim(), TIME_FMT);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
