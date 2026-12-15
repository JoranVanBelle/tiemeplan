package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.service.LanguageService;

import javafx.scene.control.ComboBox;
import javafx.util.StringConverter;

public class LanguageStringConverter extends StringConverter<LanguageService.Language> {

    private final ComboBox<LanguageService.Language> languageSelector;
    private final LanguageService languageService;

    public LanguageStringConverter(ComboBox<LanguageService.Language> languageSelector,
            LanguageService languageService) {
        this.languageSelector = languageSelector;
        this.languageService = languageService;
    }

    @Override
    public String toString(LanguageService.Language language) {
        return language == null ? "" : language.getLocale().getDisplayLanguage(language.getLocale());
    }

    @Override
    public LanguageService.Language fromString(String value) {
        return languageSelector.getItems().stream()
                .filter(language -> toString(language).equals(value))
                .findFirst()
                .orElse(languageService.currentLanguage());
    }
}
