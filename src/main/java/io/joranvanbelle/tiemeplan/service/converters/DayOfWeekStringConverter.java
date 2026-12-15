package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.service.LanguageService;
import javafx.util.StringConverter;

import java.time.DayOfWeek;

public class DayOfWeekStringConverter extends StringConverter<DayOfWeek> {

    private final LanguageService languageService;

    public DayOfWeekStringConverter(LanguageService languageService) {
        this.languageService = languageService;
    }

    @Override
    public String toString(DayOfWeek object) {
        return object == null ? "" : languageService.dayOfWeekString(object);
    }

    @Override
    public DayOfWeek fromString(String string) {
        return null;
    }
}
