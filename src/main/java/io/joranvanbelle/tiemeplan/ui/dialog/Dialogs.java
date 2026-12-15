package io.joranvanbelle.tiemeplan.ui.dialog;

import io.joranvanbelle.tiemeplan.service.LanguageService;

import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.StringProperty;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

public final class Dialogs {

    private Dialogs() {
    }

    public static void info(StringBinding title, StringBinding message) {
        info(null, title, message);
    }

    public static void info(Window owner, StringBinding title, StringBinding message) {
        show(Alert.AlertType.INFORMATION, owner, title, null, message);
    }

    public static void warning(StringBinding title, StringBinding message) {
        warning(null, title, message);
    }

    public static void warning(Window owner, StringBinding title, StringBinding message) {
        show(Alert.AlertType.WARNING, owner, title, null, message);
    }

    public static void error(StringBinding title, StringBinding message) {
        error(null, title, message);
    }

    public static void error(Window owner, StringBinding title, StringBinding message) {
        show(Alert.AlertType.ERROR, owner, title, null, message);
    }

    public static boolean confirm(StringBinding title, StringBinding header, StringBinding message) {
        return confirm(null, title, header, message);
    }

    public static boolean confirm(Window owner, StringBinding title, StringBinding header, StringBinding message) {
        Alert alert = create(Alert.AlertType.CONFIRMATION, owner, title, header, message);
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    public static String messageOf(Throwable error) {
        if (error == null) {
            return "Unknown error.";
        }
        String message = error.getMessage();
        return message == null || message.isBlank() ? "Unknown error." : message;
    }

    public static StringBinding textOf(Throwable error, LanguageService languageService) {
        if (error == null) {
            return languageService.text("general.unknown-error");
        }
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return languageService.text("general.unknown-error");
        }
        return Bindings.createStringBinding(() -> message, languageService.bundleProperty());
    }

    private static void show(Alert.AlertType type, Window owner, StringBinding title, StringBinding header,
            StringBinding message) {
        create(type, owner, title, header, message).showAndWait();
    }

    private static Alert create(Alert.AlertType type, Window owner, StringBinding title, StringBinding header,
            StringBinding message) {
        Objects.requireNonNull(title, "Dialog title cannot be null");
        Objects.requireNonNull(message, "Dialog message cannot be null");

        Alert alert = new Alert(type);

        bind(alert.titleProperty(), title);
        bind(alert.headerTextProperty(), header);
        bind(alert.contentTextProperty(), message);

        Window resolvedOwner = owner != null ? owner : defaultOwner();
        if (resolvedOwner != null) {
            alert.initOwner(resolvedOwner);
        }

        alert.setOnHidden(_ -> {
            alert.titleProperty().unbind();
            alert.headerTextProperty().unbind();
            alert.contentTextProperty().unbind();
        });
        return alert;
    }

    private static Window defaultOwner() {
        return Window.getWindows().stream()
                .filter(Window::isShowing)
                .filter(Window::isFocused)
                .findFirst()
                .orElseGet(() -> Window.getWindows().stream()
                        .filter(Window::isShowing)
                        .findFirst()
                        .orElse(null));
    }

    private static void bind(
            StringProperty property,
            StringBinding binding) {
        if (binding != null) {
            property.bind(binding);
        }
    }
}
