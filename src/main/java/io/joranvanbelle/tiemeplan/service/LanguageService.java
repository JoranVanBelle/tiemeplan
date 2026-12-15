package io.joranvanbelle.tiemeplan.service;

import java.text.MessageFormat;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Arrays;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

public class LanguageService {
    public enum Language {
        EN(Locale.ENGLISH),
        NL(Locale.forLanguageTag("nl")),
        NO_BOK(Locale.forLanguageTag("nb"));

        private final Locale locale;

        Language(Locale locale) {
            this.locale = locale;
        }

        public Locale getLocale() {
            return locale;
        }
    }

    private static final String PREF_KEY = "language";
    private static final String BUNDLE_NAME = "i18n.tiemeplan";

    private final Preferences preferences = Preferences.userNodeForPackage(LanguageService.class);
    private Language currentLanguage = Language.EN;
    private final ObjectProperty<ResourceBundle> bundle = new SimpleObjectProperty<>(loadBundle(currentLanguage));

    public Language currentLanguage() {
        return currentLanguage;
    }

    public ObjectProperty<ResourceBundle> bundleProperty() {
        return bundle;
    }

    public String string(String key) {
        return bundle.get().getString(key);
    }

    public StringBinding text(String key) {
        return Bindings.createStringBinding(() -> string(key), bundle);
    }

    public StringBinding text(String key, Object... args) {
        return Bindings.createStringBinding(() -> MessageFormat.format(string(key), args), bundle);
    }

    public String dayOfWeekString(DayOfWeek dayOfWeek) {
        return dayOfWeek.getDisplayName(TextStyle.FULL, currentLanguage.getLocale());
    }

    public StringBinding dayOfWeek(DayOfWeek dayOfWeek) {
        return Bindings.createStringBinding(() -> dayOfWeek.getDisplayName(TextStyle.FULL, currentLanguage.getLocale()),
                bundle);
    }

    public StringBinding dayOfWeek(DayOfWeek dayOfWeek, LocalTime time) {
        return Bindings.createStringBinding(
                () -> dayOfWeek.getDisplayName(TextStyle.FULL, currentLanguage.getLocale()) + " " + time,
                bundle);
    }

    public StringBinding[] dayOfWeek(DayOfWeek... daysOfWeek) {
        return Arrays.stream(daysOfWeek)
                .map(dayOfWeek -> Bindings.createStringBinding(
                        () -> dayOfWeek.getDisplayName(TextStyle.FULL, currentLanguage.getLocale()), bundle))
                .toArray(StringBinding[]::new);
    }

    public void initialize() {
        apply(loadLanguage());
    }

    public void apply(Language language) {
        currentLanguage = language;

        bundle.set(loadBundle(language));

        saveLanguage(language);
    }

    private ResourceBundle loadBundle(Language language) {
        return ResourceBundle.getBundle(BUNDLE_NAME,
                language.getLocale());
    }

    private Language loadLanguage() {
        var language = preferences.get(PREF_KEY, Language.EN.name());
        try {
            return Language.valueOf(language);
        } catch (Exception e) {
            return Language.EN;
        }
    }

    private void saveLanguage(Language language) {
        preferences.put(PREF_KEY, language.name());
    }
}
