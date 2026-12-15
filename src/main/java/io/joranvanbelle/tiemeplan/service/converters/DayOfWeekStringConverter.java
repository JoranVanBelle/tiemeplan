package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.service.LanguageService;

import java.time.DayOfWeek;
import javafx.util.StringConverter;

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
