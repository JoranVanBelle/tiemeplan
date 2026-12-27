package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.backtrack.BacktrackResult;
import io.joranvanbelle.tiemeplan.backtrack.ClassSchedule;
import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.SolverService;
import io.joranvanbelle.tiemeplan.service.converters.ClassroomStringConverter;
import io.joranvanbelle.tiemeplan.service.converters.CourseStringConverter;
import io.joranvanbelle.tiemeplan.service.converters.TimeslotStringConverter;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.component.ValidationBanner;
import io.joranvanbelle.tiemeplan.ui.dialog.Dialogs;
import io.joranvanbelle.tiemeplan.ui.navigation.NavigationService;
import io.joranvanbelle.tiemeplan.ui.navigation.Screen;
import io.joranvanbelle.tiemeplan.ui.navigation.ViewProvider;
import io.joranvanbelle.tiemeplan.viewmodel.ClassroomViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.CourseViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.OccupiedTimeslotViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioValidator;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.TeacherViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.TimeslotViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.ValidationArea;
import io.joranvanbelle.tiemeplan.viewmodel.ValidationIssue;
import io.joranvanbelle.tiemeplan.viewmodel.ValidationSeverity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.beans.binding.StringBinding;
import javafx.collections.FXCollections;
import javafx.concurrent.Worker;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ConstraintsView implements ViewProvider {
    private final ScenarioViewModel scenarioViewModel;
    private final NavigationService navigationService;
    private final SolverService solverService;
    private final Consumer<BacktrackResult> resultConsumer;
    private final ValidationBanner validationBanner;
    private StackPane overlay;
    private Button solveButton;
    private boolean listenersRegistered;
    private final LanguageService languageService;
    private final ScenarioValidator scenarioValidator;

    public ConstraintsView(
            ScenarioViewModel scenarioViewModel,
            NavigationService navigationService,
            SolverService solverService,
            Consumer<BacktrackResult> resultConsumer,
            LanguageService languageService) {
        this.scenarioViewModel = scenarioViewModel;
        this.navigationService = navigationService;
        this.solverService = solverService;
        this.resultConsumer = resultConsumer;
        this.validationBanner = new ValidationBanner();
        updateValidation();
        this.validationBanner.setOnIssueClick(this::navigateForIssue);
        this.languageService = languageService;
        this.scenarioValidator = new ScenarioValidator(languageService);
    }

    @Override
    public Node getView() {
        updateValidation();
        VBox root = new VBox(24);
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(32));

        VBox header = new VBox(6);
        header.getStyleClass().add("screen-header");
        Label titleLabel = new Label();
        titleLabel.textProperty().bind(languageService.text("constraints.title"));
        titleLabel.getStyleClass().add("screen-title");
        InfoLabel subtitleLabel = new InfoLabel();
        subtitleLabel.textProperty().bind(languageService.text("constraints.subtitle"));
        subtitleLabel.getStyleClass().add("screen-subtitle");
        header.getChildren().addAll(titleLabel, subtitleLabel);

        VBox resourcesCard = createCard(
                languageService.text("constraints.card.resources.title"),
                languageService.text("constraints.card.resources.subtitle"));
        VBox coursesCard = createCourseFollowUpCard();
        VBox timeslotsCard = createCard(
                languageService.text("constraints.card.timeslots.title"),
                languageService.text("constraints.card.timeslots.subtitle"));
        VBox blockedCard = createBlockedClassroomsCard();
        VBox blockedTeachersCard = createBlockedTeachersCard();

        Button solveButton = new Button();
        solveButton.textProperty().bind(languageService.text("constraints.button.solve"));
        this.solveButton = solveButton;
        solveButton.getStyleClass().add("primary-button");
        solveButton.setDisable(hasErrors(scenarioViewModel));
        solveButton.setOnAction(e -> startSolve(solveButton));
        addListeners();

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button setupBtn = new Button();
        setupBtn.textProperty().bind(languageService.text("constraints.button.to-setup"));
        setupBtn.getStyleClass().add("secondary-button");
        setupBtn.setOnAction(e -> navigateTo(Screen.SETUP));
        Button coursesBtn = new Button();
        coursesBtn.textProperty().bind(languageService.text("constraints.button.to-courses"));
        coursesBtn.getStyleClass().add("secondary-button");
        coursesBtn.setOnAction(e -> navigateTo(Screen.COURSES));
        actions.getChildren().addAll(solveButton, setupBtn, coursesBtn);

        VBox content = new VBox(16);
        content.getChildren().addAll(resourcesCard, coursesCard, timeslotsCard, blockedCard, blockedTeachersCard,
                validationBanner, actions);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        VBox main = new VBox(24);
        main.getChildren().addAll(header, scrollPane);

        StackPane stack = new StackPane();
        stack.getChildren().add(main);
        overlay = createOverlay();
        overlay.setVisible(false);
        stack.getChildren().add(overlay);
        return stack;
    }

    private StackPane createOverlay() {
        StackPane overlayPane = new StackPane();
        overlayPane.getStyleClass().add("solve-overlay");
        VBox box = new VBox(12);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("card");
        box.setMaxWidth(280);
        ProgressIndicator pi = new ProgressIndicator();
        Label lbl = new Label("");
        lbl.textProperty().bind(languageService.text("constraints.output.solving"));
        lbl.getStyleClass().add("card-title");
        Button cancel = new Button();
        cancel.textProperty().bind(languageService.text("constraints.output.button.cancel"));
        cancel.getStyleClass().add("ghost-button");
        cancel.setOnAction(_ -> solverService.requestCancel());
        box.getChildren().addAll(pi, lbl, cancel);
        overlayPane.getChildren().add(box);
        return overlayPane;
    }

    private void startSolve(Button solveButton) {
        updateValidation();
        if (hasErrors(scenarioViewModel)) {
            solveButton.setDisable(true);
            return;
        }
        if (solverService.getState() == Worker.State.RUNNING || solverService.getState() == Worker.State.SCHEDULED) {
            return;
        }
        try {
            solverService.setCourses(scenarioViewModel.toDomainCourses());
            solverService.setClassrooms(scenarioViewModel.toDomainClassrooms());
            solverService.setTimeslots(scenarioViewModel.toDomainTimeslots());
        } catch (RuntimeException ex) {
            Dialogs.error(languageService.text("constraints.output.begin.error"), Dialogs.textOf(ex, languageService));
            return;
        }
        overlay.setVisible(true);
        solveButton.setDisable(true);
        solverService.setOnSucceeded(_ -> {
            overlay.setVisible(false);
            solveButton.setDisable(hasErrors(scenarioViewModel));
            BacktrackResult result = solverService.getValue();
            resultConsumer.accept(result);
            if (navigationService != null) {
                navigationService.navigateTo(Screen.TIMETABLE);
            }
        });
        solverService.setOnFailed(_ -> {
            overlay.setVisible(false);
            solveButton.setDisable(hasErrors(scenarioViewModel));
            Dialogs.error(languageService.text("constraints.output.result.error"),
                    Dialogs.textOf(solverService.getException(), languageService));
        });
        solverService.setOnCancelled(_ -> {
            overlay.setVisible(false);
            solveButton.setDisable(hasErrors(scenarioViewModel));
            resultConsumer.accept(new BacktrackResult.Cancelled(ClassSchedule.empty()));
            if (navigationService != null) {
                navigationService.navigateTo(Screen.TIMETABLE);
            }
        });
        solverService.restart();
    }

    private VBox createCard(StringBinding title, StringBinding subtitle) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        Label t = new Label();
        t.textProperty().bind(title);
        t.getStyleClass().add("card-title");
        InfoLabel s = new InfoLabel();
        s.textProperty().bind(subtitle);
        s.getStyleClass().add("card-subtitle");
        card.getChildren().addAll(t, s);
        return card;
    }

    private VBox createCourseFollowUpCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label title = new Label();
        title.textProperty().bind(languageService.text("constraints.card.courses.title"));
        title.getStyleClass().add("card-title");
        InfoLabel subtitle = new InfoLabel();
        subtitle.textProperty().bind(languageService.text("constraints.card.courses.subtitle"));
        subtitle.getStyleClass().add("card-subtitle");

        var courseConverter = new CourseStringConverter();
        ComboBox<CourseViewModel> fromCourse = new ComboBox<>();
        fromCourse.setItems(FXCollections.observableArrayList());
        fromCourse.promptTextProperty().bind(languageService.text("constraints.card.courses.first-course.prompt"));
        fromCourse.setMaxWidth(Double.MAX_VALUE);
        fromCourse.setConverter(courseConverter);
        ComboBox<CourseViewModel> toCourse = new ComboBox<>();
        toCourse.setItems(FXCollections.observableArrayList());
        toCourse.promptTextProperty().bind(languageService.text("constraints.card.courses.next-course.prompt"));
        toCourse.setMaxWidth(Double.MAX_VALUE);
        toCourse.setConverter(courseConverter);

        Button linkButton = new Button();
        linkButton.textProperty().bind(languageService.text("constraints.card.courses.button.link"));
        linkButton.getStyleClass().add("secondary-button");
        InfoLabel feedback = new InfoLabel();
        feedback.getStyleClass().add("card-subtitle");
        VBox chains = new VBox(8);
        Runnable[] refreshRef = new Runnable[1];
        refreshRef[0] = () -> {
            List<CourseViewModel> courses = scenarioViewModel.courses();

            Set<String> hasPredecessor = courses.stream()
                    .map(CourseViewModel::nextCourseId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            CourseViewModel selectedFrom = fromCourse.getValue();
            CourseViewModel selectedTo = toCourse.getValue();
            fromCourse.getItems().setAll(courses.stream()
                    .filter(c -> !c.hasNextCourseId() && c != selectedTo)
                    .toList());
            toCourse.getItems().setAll(courses.stream()
                    .filter(c -> !hasPredecessor.contains(c.id()) && c != selectedFrom)
                    .toList());

            if (!fromCourse.getItems().contains(fromCourse.getValue())) {
                fromCourse.setValue(null);
            }
            if (!toCourse.getItems().contains(toCourse.getValue())) {
                toCourse.setValue(null);
            }
            linkButton.setDisable(fromCourse.getItems().isEmpty() || toCourse.getItems().isEmpty()
                    || (selectedFrom != null && selectedFrom == selectedTo));

            chains.getChildren().clear();
            Map<String, CourseViewModel> byId = courses.stream()
                    .collect(Collectors.toMap(
                            CourseViewModel::id, Function.identity(), (a, _) -> a));

            Set<String> visited = new HashSet<>();
            List<List<CourseViewModel>> linkedChains = new ArrayList<>();
            for (CourseViewModel start : courses) {
                if (hasPredecessor.contains(start.id()) || visited.contains(start.id())) {
                    continue;
                }
                List<CourseViewModel> chain = new ArrayList<>();
                CourseViewModel current = start;
                while (current != null && visited.add(current.id())) {
                    chain.add(current);
                    current = byId.get(current.nextCourseId());
                }
                if (chain.size() > 1) {
                    linkedChains.add(chain);
                }
            }
            if (linkedChains.isEmpty()) {
                InfoLabel empty = new InfoLabel();
                empty.textProperty().bind(courses.isEmpty() ? languageService.text("constrains.card.courses.no-courses")
                        : languageService.text("constraints.card.courses.no-links"));
                empty.getStyleClass().add("card-subtitle");
                chains.getChildren().add(empty);
            } else {
                for (List<CourseViewModel> chain : linkedChains) {
                    HBox row = new HBox(6);
                    row.setAlignment(Pos.CENTER_LEFT);
                    for (int i = 0; i < chain.size(); i++) {
                        Label courseLabel = new Label(chain.get(i).courseLabel());
                        courseLabel.setWrapText(true);
                        row.getChildren().add(courseLabel);
                        if (i < chain.size() - 1) {
                            InfoLabel arrow = new InfoLabel("→");
                            arrow.getStyleClass().add("card-subtitle");
                            Button split = new Button();
                            split.textProperty()
                                    .bind(languageService.text("constraints.card.courses.link.button.split"));
                            split.getStyleClass().add("ghost-button");
                            CourseViewModel predecessor = chain.get(i);
                            split.accessibleTextProperty().bind(languageService
                                    .text("constraints.card.courses.link.split-after", predecessor.courseLabel()));
                            split.setOnAction(_ -> {
                                predecessor.nextCourseId(null);
                                feedback.textProperty().bind(languageService
                                        .text("constraints.card.courses.link.split-after", predecessor.courseLabel()));
                                refreshRef[0].run();
                            });
                            row.getChildren().addAll(arrow, split);
                        }
                    }
                    chains.getChildren().add(row);
                }
            }
        };
        linkButton.setOnAction(_ -> {
            CourseViewModel from = fromCourse.getValue();
            CourseViewModel to = toCourse.getValue();
            if (from == null || to == null || from == to)
                return;
            from.nextCourseId(to.id());
            feedback.textProperty().bind(
                    languageService.text("constraints.card.courses.link.linked", from.courseLabel(), to.courseLabel()));
            fromCourse.setValue(null);
            toCourse.setValue(null);
            refreshRef[0].run();
        });
        fromCourse.valueProperty().addListener((_, _, _) -> refreshRef[0].run());
        toCourse.valueProperty().addListener((_, _, _) -> refreshRef[0].run());
        HBox editor = new HBox(8, fromCourse, toCourse, linkButton);
        editor.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(fromCourse, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(toCourse, javafx.scene.layout.Priority.ALWAYS);
        Label sectionTitle = new Label();
        sectionTitle.textProperty().bind(languageService.text("constraints.card.courses.link.follow-up"));
        sectionTitle.getStyleClass().add("card-title");
        card.getChildren().addAll(title, subtitle, editor, feedback, new Separator(), sectionTitle, chains);
        refreshRef[0].run();

        return card;
    }

    private VBox createBlockedClassroomsCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label title = new Label();
        title.textProperty().bind(languageService.text("constraints.card.classrooms.title"));
        title.getStyleClass().add("card-title");
        InfoLabel subtitle = new InfoLabel();
        subtitle.textProperty().bind(languageService.text("constraints.card.classrooms.subtitle"));
        subtitle.getStyleClass().add("card-subtitle");

        ComboBox<ClassroomViewModel> roomCombo = new ComboBox<>();
        roomCombo.setItems(scenarioViewModel.classrooms());
        roomCombo.promptTextProperty().bind(languageService.text("constraints.card.classrooms.select"));
        roomCombo.setPrefWidth(220);
        roomCombo.setConverter(new ClassroomStringConverter());

        ComboBox<TimeslotViewModel> slotCombo = new ComboBox<>();
        slotCombo.setItems(scenarioViewModel.timeslots());
        slotCombo.setPromptText("Select timeslot");
        slotCombo.promptTextProperty().bind(languageService.text("constraints.card.classrooms.timeslot.prompt"));
        slotCombo.setPrefWidth(220);
        slotCombo.setConverter(new TimeslotStringConverter());

        Button addBlock = new Button();
        addBlock.textProperty().bind(languageService.text("constraints.card.classrooms.button.block"));
        addBlock.getStyleClass().add("secondary-button");
        addBlock.setOnAction(_ -> {
            ClassroomViewModel room = roomCombo.getValue();
            TimeslotViewModel slot = slotCombo.getValue();
            if (room == null || slot == null) {
                return;
            }
            room.block(slot.getDayOfWeek(), slot.getStartTime());
        });

        HBox form = new HBox(10);
        form.setAlignment(Pos.CENTER_LEFT);
        form.getChildren().addAll(roomCombo, slotCombo, addBlock);

        ListView<OccupiedTimeslotViewModel> blockedList = new ListView<>();
        blockedList.setPrefHeight(120);
        blockedList.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(OccupiedTimeslotViewModel item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getDayOfWeek() + " " + item.getStartTime());
                }
            }
        });

        roomCombo.valueProperty().addListener((_, _, newv) -> {
            blockedList.setItems(newv == null ? null : newv.occupiedTimeslots());
        });
        if (roomCombo.getValue() != null) {
            blockedList.setItems(roomCombo.getValue().occupiedTimeslots());
        }

        Button removeBlock = new Button();
        removeBlock.textProperty().bind(languageService.text("constraints.card.classrooms.blocked.button.remove"));
        removeBlock.getStyleClass().add("ghost-button");
        removeBlock.setOnAction(_ -> {
            ClassroomViewModel room = roomCombo.getValue();
            OccupiedTimeslotViewModel selected = blockedList.getSelectionModel().getSelectedItem();
            if (room == null || selected == null) {
                return;
            }
            room.occupiedTimeslots().remove(selected);
        });

        card.getChildren().addAll(title, subtitle, form, new InfoLabel("Blocked for selected classroom"), blockedList,
                removeBlock);
        return card;
    }

    private VBox createBlockedTeachersCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label title = new Label();
        title.textProperty().bind(languageService.text("constraints.card.teachers.title"));
        title.getStyleClass().add("card-title");
        InfoLabel subtitle = new InfoLabel();
        subtitle.textProperty().bind(languageService.text("constraints.card.teachers.subtitle"));
        subtitle.getStyleClass().add("card-subtitle");

        ComboBox<String> teacherCombo = new ComboBox<>(scenarioViewModel.teachers());
        teacherCombo.promptTextProperty().bind(languageService.text("constraints.card.teachers.select.prompt"));
        teacherCombo.setPrefWidth(220);

        ComboBox<TimeslotViewModel> slotCombo = new ComboBox<>();
        slotCombo.setItems(scenarioViewModel.timeslots());
        slotCombo.promptTextProperty().bind(languageService.text("constraints.card.teachers.timeslot.prompt"));
        slotCombo.setPrefWidth(220);
        slotCombo.setConverter(new TimeslotStringConverter());

        Spinner<Integer> importance = new Spinner<>();
        importance.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 10));
        importance.setEditable(true);
        importance.setPrefWidth(85);
        importance.accessibleTextProperty().bind(languageService.text("constraints.card.teachers.importance"));
        Label importanceLabel = new Label();
        importanceLabel.accessibleTextProperty()
                .bind(languageService.text("constraints.card.teachers.importance.label"));

        Button addBlock = new Button();
        addBlock.textProperty().bind(languageService.text("constraints.card.teachers.button.block"));
        addBlock.getStyleClass().add("secondary-button");
        addBlock.disableProperty().bind(teacherCombo.valueProperty().isNull().or(slotCombo.valueProperty().isNull()));
        addBlock.setOnAction(e -> {
            TimeslotViewModel slot = slotCombo.getValue();
            if (slot == null) {
                return;
            }
            scenarioViewModel.teacher(teacherCombo.getValue())
                    .ifPresent(
                            teacher -> teacher.block(slot.getDayOfWeek(), slot.getStartTime(), importance.getValue()));
        });

        HBox form = new HBox(10);
        form.setAlignment(Pos.CENTER_LEFT);
        form.getChildren().addAll(teacherCombo, slotCombo, importanceLabel, importance, addBlock);

        ListView<OccupiedTimeslotViewModel> blockedList = new ListView<>();
        blockedList.setPrefHeight(120);
        var emptyLbl = new Label();
        emptyLbl.accessibleTextProperty().bind(languageService.text("constraints.card.teachers.timeslots.empty"));
        blockedList.setPlaceholder(emptyLbl);
        var importanceLbl = new Label();
        importanceLbl.textProperty().bind(languageService.text("constraints.card.teachers.blocked.importance.label"));
        blockedList.setCellFactory(_ -> new ListCell<>() {
            private OccupiedTimeslotViewModel boundItem;
            private javafx.beans.property.ObjectProperty<Integer> boundPenalty;
            private final Label timeslot = new Label();
            private final Spinner<Integer> itemImportance = new Spinner<>();
            private final HBox row = new HBox(12, timeslot, importanceLbl, itemImportance);

            {
                row.setAlignment(Pos.CENTER_LEFT);
                itemImportance.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 10));
                itemImportance.setEditable(true);
                itemImportance.setPrefWidth(85);
                itemImportance.accessibleTextProperty()
                        .bind(languageService.text("constraints.card.teachers.blocked.importance.accessible-text"));
            }

            @Override
            protected void updateItem(OccupiedTimeslotViewModel item, boolean empty) {
                super.updateItem(item, empty);
                if (boundItem != null) {
                    itemImportance.getValueFactory().valueProperty().unbindBidirectional(boundPenalty);
                    boundItem = null;
                    boundPenalty = null;
                }
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    setText(null);
                    timeslot.textProperty().bind(languageService.dayOfWeek(item.getDayOfWeek(), item.getStartTime()));
                    itemImportance.getValueFactory().setValue(item.getPenalty());
                    boundPenalty = item.penaltyProperty().asObject();
                    itemImportance.getValueFactory().valueProperty().bindBidirectional(boundPenalty);
                    boundItem = item;
                    setGraphic(row);
                }
            }
        });

        Runnable showSelectedTeacher = () -> blockedList.setItems(scenarioViewModel.teacher(teacherCombo.getValue())
                .map(TeacherViewModel::occupiedTimeslots)
                .orElse(null));
        teacherCombo.valueProperty().addListener((_, _, _) -> showSelectedTeacher.run());
        javafx.beans.InvalidationListener teachersChanged = _ -> {
            if (teacherCombo.getValue() != null && !scenarioViewModel.teachers().contains(teacherCombo.getValue())) {
                teacherCombo.setValue(null);
            }
            showSelectedTeacher.run();
        };
        // the card holds the listener strongly; the scenario only weakly, so discarded
        // views can be collected
        card.getProperties().put("teachersListener", teachersChanged);
        scenarioViewModel.teachers().addListener(new javafx.beans.WeakInvalidationListener(teachersChanged));
        showSelectedTeacher.run();

        Button removeBlock = new Button();
        removeBlock.textProperty().bind(languageService.text("constraints.card.teachers.blocked.button.remove"));
        removeBlock.getStyleClass().add("ghost-button");
        removeBlock.disableProperty().bind(blockedList.getSelectionModel().selectedItemProperty().isNull());
        removeBlock.setOnAction(e -> {
            OccupiedTimeslotViewModel selected = blockedList.getSelectionModel().getSelectedItem();
            if (selected != null && blockedList.getItems() != null) {
                blockedList.getItems().remove(selected);
            }
        });

        card.getChildren().addAll(title, subtitle, form,
                new InfoLabel().textProperty(languageService.text("constraints.card.teachers.importance.info")),
                blockedList, removeBlock);
        return card;
    }

    private void addListeners() {
        if (listenersRegistered) {
            return;
        }
        listenersRegistered = true;
        javafx.beans.InvalidationListener l = _ -> {
            updateValidation();
            if (solveButton != null) {
                solveButton.setDisable(solverService.getState() == Worker.State.RUNNING
                        || hasErrors(scenarioViewModel));
            }
        };
        scenarioViewModel.courses().addListener(l);
        scenarioViewModel.classrooms().addListener(l);
        scenarioViewModel.timeslots().addListener(l);
        scenarioViewModel.teachers().addListener(l);
        scenarioViewModel.subjects().addListener(l);
        scenarioViewModel.studentGroups().addListener(l);
    }

    private void updateValidation() {
        if (scenarioValidator != null) {
            List<ValidationIssue> issues = scenarioValidator.validate(scenarioViewModel);
            validationBanner.setIssues(issues);
        }
    }

    private boolean hasErrors(ScenarioViewModel vm) {
        return scenarioValidator.validate(vm).stream()
                .anyMatch(i -> i.severity() == ValidationSeverity.ERROR);
    }

    private void navigateForIssue(ValidationIssue issue) {
        if (issue == null || issue.area() == null) {
            return;
        }
        navigateTo(issue.area() == ValidationArea.COURSES ? Screen.COURSES : Screen.SETUP);
    }

    private void navigateTo(Screen screen) {
        if (navigationService != null) {
            navigationService.navigateTo(screen);
        }
    }
}
