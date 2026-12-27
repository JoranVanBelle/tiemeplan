package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.backtrack.BacktrackResult;
import io.joranvanbelle.tiemeplan.backtrack.ClassSchedule;
import io.joranvanbelle.tiemeplan.backtrack.ScheduledCourse;
import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.export.ExportException;
import io.joranvanbelle.tiemeplan.service.export.ExportFileNames;
import io.joranvanbelle.tiemeplan.service.export.ExportResult;
import io.joranvanbelle.tiemeplan.service.export.ExportService;
import io.joranvanbelle.tiemeplan.service.export.ExportTheme;
import io.joranvanbelle.tiemeplan.service.export.ScenarioSnapshot;
import io.joranvanbelle.tiemeplan.service.export.TimetableExportRequest;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.dialog.Dialogs;
import io.joranvanbelle.tiemeplan.ui.dialog.TimetableExportDialog;
import io.joranvanbelle.tiemeplan.ui.navigation.NavigationService;
import io.joranvanbelle.tiemeplan.ui.navigation.Screen;
import io.joranvanbelle.tiemeplan.ui.navigation.ViewProvider;
import io.joranvanbelle.tiemeplan.variables.Classroom;
import io.joranvanbelle.tiemeplan.variables.StudentGroup;
import io.joranvanbelle.tiemeplan.variables.Timeslot;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.prefs.Preferences;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class TimetableView implements ViewProvider {

    private static final String LAST_DIRECTORY_KEY = "lastExportDirectory";

    private final NavigationService navigationService;
    private final ScenarioViewModel scenarioViewModel;
    private final Supplier<BacktrackResult> resultSupplier;
    private final ExportService exportService;
    private final Supplier<ExportTheme> exportThemeSupplier;
    private final Preferences preferences = Preferences.userNodeForPackage(TimetableView.class);
    private final LanguageService languageService;

    private Button exportButton;
    private Label statusLabel;
    private ProgressIndicator progressIndicator;
    private Button cancelExportButton;
    private Task<ExportResult> activeTask;

    public TimetableView(
            NavigationService navigationService,
            ScenarioViewModel scenarioViewModel,
            Supplier<BacktrackResult> resultSupplier,
            ExportService exportService,
            Supplier<ExportTheme> exportThemeSupplier,
            LanguageService languageService) {
        this.navigationService = navigationService;
        this.scenarioViewModel = scenarioViewModel;
        this.resultSupplier = resultSupplier;
        this.exportService = exportService;
        this.exportThemeSupplier = exportThemeSupplier;
        this.languageService = languageService;
    }

    @Override
    public Node getView() {
        abortExport();
        VBox root = new VBox(16);
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(24));

        VBox headerText = new VBox(4);
        headerText.getStyleClass().add("screen-header");
        Label titleLabel = new Label();
        titleLabel.getStyleClass().add("screen-title");
        titleLabel.textProperty().bind(languageService.text("timetable.title"));
        InfoLabel subtitleLabel = new InfoLabel();
        subtitleLabel.getStyleClass().add("screen-subtitle");
        subtitleLabel.textProperty().bind(languageService.text("timetable.subtitle"));
        headerText.getChildren().addAll(titleLabel, subtitleLabel);

        BacktrackResult result = resultSupplier.get();
        switch (result) {
            case BacktrackResult.Success(ClassSchedule solution) -> {
                exportButton = new Button();
                exportButton.getStyleClass().add("primary-button");
                exportButton.textProperty().bind(languageService.text("timetable.button.export"));
                var exportBtnTooltip = new Tooltip();
                exportBtnTooltip.textProperty().bind(languageService.text("timetable.button.export.tooltip"));
                exportButton.setTooltip(exportBtnTooltip);
                exportButton.accessibleTextProperty()
                        .bind(languageService.text("timetable.button.export.accessible-text"));
                exportButton.setOnAction(_ -> openExportDialog(solution));
                root.getChildren().addAll(headerWithAction(headerText, exportButton), createStatusRow(),
                        createGrid(solution));
                return root;
            }
            case BacktrackResult.NoSolutionFound _ -> {
                root.getChildren().addAll(header(headerText), noSolutionCard());
                return root;
            }
            case BacktrackResult.Cancelled _ -> {
                root.getChildren().addAll(header(headerText), cancelledCard());
                return root;
            }
            case null, default -> {
                root.getChildren().addAll(header(headerText), noTimetableCard());
                return root;
            }
        }
    }

    private HBox header(VBox headerText) {
        HBox header = new HBox(12, headerText);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox headerWithAction(VBox headerText, Button action) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, headerText, spacer, action);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private HBox createStatusRow() {
        statusLabel = new Label();
        statusLabel.getStyleClass().add("export-status");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        progressIndicator = new ProgressIndicator();
        progressIndicator.setPrefSize(18, 18);
        progressIndicator.setMaxSize(18, 18);
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);

        cancelExportButton = new Button();
        cancelExportButton.textProperty().bind(languageService.text("timetable.button.cancel-export"));
        cancelExportButton.getStyleClass().add("ghost-button");
        cancelExportButton.setVisible(false);
        cancelExportButton.setManaged(false);
        cancelExportButton.setOnAction(event -> {
            if (activeTask != null) {
                activeTask.cancel();
            }
        });

        HBox row = new HBox(10, progressIndicator, statusLabel, cancelExportButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox noSolutionCard() {
        return card(languageService.text("timetable.no-solution.title"),
                languageService.text("timetable.no-solution.message"),
                true);
    }

    private VBox cancelledCard() {
        return card(languageService.text("timetable.canceled.title"),
                languageService.text("timetable.canceled.message"),
                false);
    }

    private VBox noTimetableCard() {
        return card(languageService.text("timetable.no-timetable.title"),
                languageService.text("timetable.no-timetable.message"),
                true);
    }

    private VBox card(StringBinding titleBinding, StringBinding messageBinding, boolean withNavigationActions) {
        var card = new VBox(12);
        card.getStyleClass().add("card");
        var titleLabel = new Label();
        titleLabel.textProperty().bind(titleBinding);
        titleLabel.getStyleClass().add("card-title");
        var messageLabel = new InfoLabel();
        messageLabel.textProperty().bind(messageBinding);
        messageLabel.getStyleClass().add("card-subtitle");
        messageLabel.setWrapText(true);
        card.getChildren().addAll(titleLabel, messageLabel);
        if (withNavigationActions) {
            card.getChildren().add(navigationActions());
        }
        return card;
    }

    private HBox navigationActions() {
        var actions = new HBox(10);
        var setup = new Button();
        setup.textProperty().bind(languageService.text("timetable.button.navigation.setup"));
        setup.getStyleClass().add("secondary-button");
        setup.setOnAction(_ -> navigate(Screen.SETUP));
        var courses = new Button();
        courses.textProperty().bind(languageService.text("timetable.button.navigation.courses"));
        courses.getStyleClass().add("secondary-button");
        courses.setOnAction(_ -> navigate(Screen.COURSES));
        var constraints = new Button();
        constraints.textProperty().bind(languageService.text("timetable.button.navigation.constraints"));
        constraints.getStyleClass().add("primary-button");
        constraints.setOnAction(_ -> navigate(Screen.CONSTRAINTS));
        actions.getChildren().addAll(setup, courses, constraints);
        return actions;
    }

    private Node createGrid(ClassSchedule schedule) {
        List<Timeslot> timeslots = schedule.assignedCourses().stream()
                .map(ScheduledCourse::timeslot)
                .distinct()
                .sorted(Comparator.comparing(Timeslot::dayOfWeek).thenComparing(Timeslot::startTime))
                .toList();
        List<Classroom> classrooms = schedule.assignedCourses().stream()
                .map(ScheduledCourse::classroom)
                .distinct()
                .sorted(Comparator.comparing(Classroom::name))
                .toList();

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);

        var timeslotLbl = new Label();
        timeslotLbl.textProperty().bind(languageService.text("timetable.result.column.timeslot"));
        grid.add(timeslotLbl, 0, 0);
        for (int c = 0; c < classrooms.size(); c++) {
            Label cl = new Label(classrooms.get(c).name());
            cl.getStyleClass().add("card-title");
            grid.add(cl, c + 1, 0);
        }

        for (int r = 0; r < timeslots.size(); r++) {
            Timeslot ts = timeslots.get(r);
            VBox timeBox = new VBox(2);
            Label day = new Label(ts.dayOfWeek().toString());
            Label time = new Label(ts.startTime().toString());
            day.getStyleClass().add("timetable-time-day");
            time.getStyleClass().add("timetable-time");
            timeBox.getChildren().addAll(day, time);
            timeBox.getStyleClass().add("timetable-time-cell");
            grid.add(timeBox, 0, r + 1);
            for (int c = 0; c < classrooms.size(); c++) {
                Classroom cr = classrooms.get(c);
                Node cell = createCell(schedule, ts, cr);
                grid.add(cell, c + 1, r + 1);
            }
        }

        ScrollPane sp = new ScrollPane(grid);
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        sp.getStyleClass().add("timetable-scroll");
        return sp;
    }

    private Node createCell(ClassSchedule schedule, Timeslot ts, Classroom cr) {
        for (ScheduledCourse sc : schedule.assignedCourses()) {
            if (sc.timeslot().equals(ts) && sc.classroom().equals(cr)) {
                VBox cell = new VBox(4);
                cell.getStyleClass().add("timetable-cell");
                Label subject = new Label(sc.course().subject().value());
                subject.getStyleClass().add("timetable-subject");
                Label teacher = new Label(sc.course().teacher().value());
                teacher.getStyleClass().add("timetable-teacher");
                String groups = sc.course().studentGroups().stream()
                        .map(StudentGroup::value)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("");
                if (!groups.isEmpty()) {
                    Label grp = new Label(groups);
                    grp.getStyleClass().add("timetable-groups");
                    grp.setWrapText(true);
                    cell.getChildren().addAll(subject, teacher, grp);
                } else {
                    cell.getChildren().addAll(subject, teacher);
                }
                return cell;
            }
        }
        Label empty = new Label("");
        empty.getStyleClass().add("timetable-cell-empty");
        return empty;
    }

    private void openExportDialog(ClassSchedule schedule) {
        ScenarioSnapshot snapshot = ScenarioSnapshot.from(scenarioViewModel);
        TimetableExportDialog dialog = new TimetableExportDialog(snapshot);
        Optional<TimetableExportRequest> request = dialog.showAndWait(window());
        if (request.isEmpty()) {
            return;
        }
        Path target = chooseTarget(request.get());
        if (target == null) {
            return;
        }
        startExport(snapshot, schedule, request.get(), target);
    }

    private Path chooseTarget(TimetableExportRequest request) {
        FileChooser chooser = new FileChooser();
        chooser.titleProperty().bind(languageService.text("timetable.result.export"));
        chooser.setInitialFileName(ExportFileNames.suggest(request, Instant.now(), ZoneId.systemDefault()));
        chooser.getExtensionFilters().add(extensionFilter(request));
        String lastDirectory = preferences.get(LAST_DIRECTORY_KEY, null);
        if (lastDirectory != null) {
            File directory = new File(lastDirectory);
            if (directory.isDirectory()) {
                chooser.setInitialDirectory(directory);
            }
        }
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return null;
        }
        if (file.getParentFile() != null) {
            preferences.put(LAST_DIRECTORY_KEY, file.getParentFile().getAbsolutePath());
        }
        Path target = ExportFileNames.ensureExtension(file.toPath(), ExportFileNames.extension(request));
        if (Files.exists(target) && !confirmOverwrite(target)) {
            return null;
        }
        return target;
    }

    private FileChooser.ExtensionFilter extensionFilter(TimetableExportRequest request) {
        return switch (request.format()) {
            case PDF -> new FileChooser.ExtensionFilter(languageService.string("timetable.result.export.pdf"), "*.pdf");
            case CSV -> new FileChooser.ExtensionFilter(languageService.string("timetable.result.export.csv"), "*.csv");
            case PNG -> request.isBulkPng()
                    ? new FileChooser.ExtensionFilter(languageService.string("timetable.result.export.zip"), "*.zip")
                    : new FileChooser.ExtensionFilter(languageService.string("timetable.result.export.png"), "*.png");
        };
    }

    private boolean confirmOverwrite(Path target) {
        return Dialogs.confirm(window(),
                languageService.text("timetable.export.overwrite.title"),
                languageService.text("timetable.export.overwrite.header"),
                languageService.text("timetable.export.overwrite.message", target.getFileName()));
    }

    private void startExport(
            ScenarioSnapshot snapshot,
            ClassSchedule schedule,
            TimetableExportRequest request,
            Path target) {
        Locale locale = Locale.getDefault(Locale.Category.FORMAT);
        ExportTheme theme = exportThemeSupplier.get();
        Task<ExportResult> task = exportService.exportTask(snapshot, schedule, request, target, locale,
                theme == null ? ExportTheme.LIGHT : theme);
        activeTask = task;

        exportButton.setDisable(true);
        statusLabel.getStyleClass().removeAll("export-status-success", "export-status-error");
        statusLabel.textProperty().bind(languageService.text("timetable.result.export.preparing"));
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        progressIndicator.setVisible(true);
        progressIndicator.setManaged(true);
        progressIndicator.progressProperty().bind(task.progressProperty());
        cancelExportButton.setVisible(true);
        cancelExportButton.setManaged(true);

        task.messageProperty().addListener((_, _, newValue) -> {
            if (newValue != null && !newValue.isBlank()) {
                statusLabel.setText(newValue);
            }
        });
        task.setOnSucceeded(_ -> {
            ExportResult result = task.getValue();
            statusLabel.textProperty()
                    .bind(languageService.text("timetable.result.export.saved", result.path().getFileName()));
            statusLabel.getStyleClass().add("export-status-success");
            finishExport();
        });
        task.setOnCancelled(_ -> {
            statusLabel.textProperty().bind(languageService.text("timetable.result.export.canceled"));
            finishExport();
        });
        task.setOnFailed(_ -> {
            Throwable error = task.getException();
            var message = userMessage(error);
            statusLabel.textProperty().bind(languageService.text("timetable.result.export.failed", message));
            statusLabel.getStyleClass().add("export-status-error");
            finishExport();
            showExportError(message);
        });

        Thread thread = new Thread(task, "timetable-export");
        thread.setDaemon(true);
        thread.start();
    }

    private void finishExport() {
        progressIndicator.progressProperty().unbind();
        progressIndicator.setProgress(0);
        progressIndicator.setVisible(false);
        progressIndicator.setManaged(false);
        cancelExportButton.setVisible(false);
        cancelExportButton.setManaged(false);
        exportButton.setDisable(false);
        activeTask = null;
    }

    private StringBinding userMessage(Throwable error) {
        if (error == null) {
            return languageService.text("general.unknown-error");
        }
        if (error instanceof ExportException && error.getMessage() != null) {
            return Bindings.createStringBinding(error::getMessage);
        }
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return languageService.text("timetable.result.export.could-not-be-written");
        }
        return Bindings.createStringBinding(() -> message);
    }

    private void showExportError(StringBinding message) {
        Dialogs.error(window(),
                languageService.text("timetable.result.export.failed"), message);
    }

    private void abortExport() {
        if (activeTask == null) {
            return;
        }
        Task<ExportResult> task = activeTask;
        activeTask = null;
        task.setOnSucceeded(null);
        task.setOnCancelled(null);
        task.setOnFailed(null);
        task.cancel();
        if (progressIndicator != null && progressIndicator.progressProperty().isBound()) {
            progressIndicator.progressProperty().unbind();
        }
    }

    private Window window() {
        if (exportButton != null && exportButton.getScene() != null) {
            return exportButton.getScene().getWindow();
        }
        return null;
    }

    private void navigate(Screen screen) {
        if (navigationService != null) {
            navigationService.navigateTo(screen);
        }
    }
}
