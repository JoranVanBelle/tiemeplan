package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.model.ScenarioDto;
import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.ScenarioPersistenceService;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.dialog.Dialogs;
import io.joranvanbelle.tiemeplan.ui.navigation.ViewProvider;
import io.joranvanbelle.tiemeplan.util.ApplicationLogger;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.beans.binding.StringBinding;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class ScenarioManagerView implements ViewProvider {

    private static final ApplicationLogger LOGGER = ApplicationLogger.getLogger(ScenarioManagerView.class);

    private final ScenarioViewModel viewModel;
    private final ScenarioPersistenceService persistenceService;
    private final List<Button> actionButtons = new ArrayList<>();
    private VBox root;
    private Label statusLabel;
    private Task<?> activeTask;
    private final LanguageService languageService;

    public ScenarioManagerView(ScenarioViewModel viewModel,
            ScenarioPersistenceService persistenceService,
            LanguageService languageService) {
        this.viewModel = viewModel;
        this.persistenceService = persistenceService;
        this.languageService = languageService;
    }

    @Override
    public Node getView() {
        abortTask();
        actionButtons.clear();
        root = new VBox(24);
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(32));

        var header = new VBox(6);
        header.getStyleClass().add("screen-header");
        var titleLabel = new Label();
        titleLabel.textProperty().bind(languageService.text("scenario.title"));
        titleLabel.getStyleClass().add("screen-title");
        var subtitleLabel = new InfoLabel();
        subtitleLabel.textProperty().bind(languageService.text("scenario.subtitle"));
        subtitleLabel.getStyleClass().add("screen-subtitle");
        header.getChildren().addAll(titleLabel, subtitleLabel);

        statusLabel = new Label();
        statusLabel.getStyleClass().add("export-status");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        var exportCard = new VBox(12);
        exportCard.getStyleClass().add("card");
        var exportTitle = new Label();
        exportTitle.textProperty().bind(languageService.text("scenario.export.title"));
        exportTitle.getStyleClass().add("card-title");
        var exportSub = new InfoLabel();
        exportSub.textProperty().bind(languageService.text("scenario.export.subtitle"));
        exportSub.getStyleClass().add("card-subtitle");
        var exportActions = new HBox(10);
        exportActions.setAlignment(Pos.CENTER_LEFT);
        var exportJson = createButton(
                languageService.text("scenario.button.export.json"),
                "primary-button",
                () -> exportScenario(true));
        var exportYaml = createButton(
                languageService.text("scenario.button.export.yaml"),
                "secondary-button",
                () -> exportScenario(false));
        exportActions.getChildren().addAll(exportJson, exportYaml);
        exportCard.getChildren().addAll(exportTitle, exportSub, exportActions);

        var importCard = new VBox(12);
        importCard.getStyleClass().add("card");
        var importTitle = new Label();
        importTitle.textProperty().bind(languageService.text("scenario.import.title"));
        importTitle.getStyleClass().add("card-title");
        var importSub = new InfoLabel();
        importSub.textProperty().bind(languageService.text("scenario.import.subtitle"));
        importSub.getStyleClass().add("card-subtitle");
        var importActions = new HBox(10);
        importActions.setAlignment(Pos.CENTER_LEFT);
        var importJson = createButton(
                languageService.text("scenario.button.import.json"),
                "primary-button",
                () -> importScenario(true));
        var importYaml = createButton(
                languageService.text("scenario.button.import.yaml"),
                "secondary-button",
                () -> importScenario(false));
        importActions.getChildren().addAll(importJson, importYaml);
        importCard.getChildren().addAll(importTitle, importSub, importActions);

        root.getChildren().addAll(header, statusLabel, exportCard, importCard);
        return root;
    }

    private Button createButton(StringBinding StringBinding, String styleClass, Runnable action) {
        Button button = new Button();
        button.textProperty().bind(StringBinding);
        button.getStyleClass().add(styleClass);
        button.setOnAction(_ -> action.run());
        actionButtons.add(button);
        return button;
    }

    private void exportScenario(boolean json) {
        File file = chooseSaveFile(json);
        if (file == null) {
            return;
        }
        ScenarioDto dto = viewModel.toDto();
        runTask(languageService.text("scenario.export.running"), () -> {
            if (json) {
                persistenceService.saveJson(dto, file);
            } else {
                persistenceService.saveYaml(dto, file);
            }
            return null;
        }, ignored -> Dialogs.info(owner(),
                languageService.text("scenario.export.success"),
                languageService.text("scenario.export.filename", file.getName())),
                error -> {
                    LOGGER.error(languageService.string("scenario.export.failure"), error);
                    Dialogs.error(owner(), languageService.text("scenario.export.failure"),
                            Dialogs.textOf(error, languageService));
                });
    }

    private void importScenario(boolean json) {
        File file = chooseOpenFile(json);
        if (file == null) {
            return;
        }
        runTask(languageService.text("scenario.import.running"), () -> json ? persistenceService.readJson(file)
                : persistenceService.readYaml(file), dto -> {
                    viewModel.loadFrom(dto);
                    Dialogs.info(owner(),
                            languageService.text("scenario.import.success"),
                            languageService.text("scenario.import.filename", file.getName()));
                }, error -> {
                    LOGGER.error(languageService.string("scenario.import.failure"), error);
                    Dialogs.error(owner(), languageService.text("scenario.import.failure"),
                            Dialogs.textOf(error, languageService));
                });
    }

    private <T> void runTask(
            StringBinding message,
            Callable<T> work,
            Consumer<T> onSuccess,
            Consumer<Throwable> onFailure) {
        setBusy(true);
        statusLabel.textProperty().bind(message);
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        activeTask = task;
        task.setOnSucceeded(_ -> {
            finishTask();
            onSuccess.accept(task.getValue());
        });
        task.setOnFailed(_ -> {
            finishTask();
            onFailure.accept(task.getException());
        });
        task.setOnCancelled(_ -> finishTask());
        Thread thread = new Thread(task, "scenario-io");
        thread.setDaemon(true);
        thread.start();
    }

    private void finishTask() {
        activeTask = null;
        setBusy(false);
        statusLabel.setText("");
    }

    private void setBusy(boolean busy) {
        for (Button button : actionButtons) {
            button.setDisable(busy);
        }
        statusLabel.setVisible(busy);
        statusLabel.setManaged(busy);
    }

    private void abortTask() {
        if (activeTask == null) {
            return;
        }
        Task<?> task = activeTask;
        activeTask = null;
        task.setOnSucceeded(null);
        task.setOnFailed(null);
        task.setOnCancelled(null);
        task.cancel();
    }

    private File chooseSaveFile(boolean json) {
        FileChooser chooser = new FileChooser();
        chooser.titleProperty().bind(json ? languageService.text("scenario.export.file-chooser.json")
                : languageService.text("scenario.export.file-chooser.yaml"));

        chooser.setInitialFileName(json ? "tiemeplan-scenario.json" : "tiemeplan-scenario.yaml");

        chooser.getExtensionFilters().add(json
                ? new FileChooser.ExtensionFilter(
                        languageService.string("scenario.export.file-chooser.extension.json"),
                        "*.json")
                : new FileChooser.ExtensionFilter(
                        languageService.string("scenario.export.file-chooser.extension.yaml"),
                        "*.yaml", "*.yml"));

        File file = chooser.showSaveDialog(owner());
        if (file == null) {
            return null;
        }
        File target = ensureExtension(file, json ? ".json" : ".yaml");
        if (Files.exists(target.toPath()) && !Dialogs.confirm(owner(),
                languageService.text("scenario.export.overwrite.title"),
                languageService.text("scenario.export.overwrite.header"),
                languageService.text("scenario.export.overwrite.message", target.getName()))) {
            return null;
        }
        return target;
    }

    private File chooseOpenFile(boolean json) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(json ? "Import Scenario (JSON)" : "Import Scenario (YAML)");
        chooser.titleProperty().bind(json ? languageService.text("scenario.import.file-chooser.json")
                : languageService.text("scenario.import.file-chooser.yaml"));
        chooser.getExtensionFilters().add(json
                ? new FileChooser.ExtensionFilter(
                        languageService.string("scenario.import.file-chooser.extension.json"),
                        "*.json")
                : new FileChooser.ExtensionFilter(
                        languageService.string("scenario.import.file-chooser.extension.yaml"),
                        "*.yaml", "*.yml"));
        return chooser.showOpenDialog(owner());
    }

    private File ensureExtension(File file, String extension) {
        if (file.getName().toLowerCase().endsWith(extension)) {
            return file;
        }
        return new File(file.getParentFile(), file.getName() + extension);
    }

    private Window owner() {
        if (root == null || root.getScene() == null) {
            return null;
        }
        return root.getScene().getWindow();
    }
}
