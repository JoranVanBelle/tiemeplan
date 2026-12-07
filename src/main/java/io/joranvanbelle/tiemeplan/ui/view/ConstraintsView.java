package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.backtrack.BacktrackResult;
import io.joranvanbelle.tiemeplan.backtrack.ClassSchedule;
import io.joranvanbelle.tiemeplan.service.SolverService;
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
import javafx.util.StringConverter;

public class ConstraintsView implements ViewProvider {
    private final ScenarioViewModel scenarioViewModel;
    private final NavigationService navigationService;
    private final SolverService solverService;
    private final Consumer<BacktrackResult> resultConsumer;
    private final ValidationBanner validationBanner;
    private StackPane overlay;
    private Button solveButton;
    private boolean listenersRegistered;

    public ConstraintsView() {
        this(new ScenarioViewModel(), null);
    }

    public ConstraintsView(ScenarioViewModel scenarioViewModel) {
        this(scenarioViewModel, null);
    }

    public ConstraintsView(ScenarioViewModel scenarioViewModel, NavigationService navigationService) {
        this(scenarioViewModel, navigationService, new SolverService(), result -> {
        });
    }

    public ConstraintsView(
            ScenarioViewModel scenarioViewModel,
            NavigationService navigationService,
            SolverService solverService,
            Consumer<BacktrackResult> resultConsumer) {
        this.scenarioViewModel = scenarioViewModel;
        this.navigationService = navigationService;
        this.solverService = solverService;
        this.resultConsumer = resultConsumer;
        this.validationBanner = new ValidationBanner();
        updateValidation();
        this.validationBanner.setOnIssueClick(this::navigateForIssue);
    }

    @Override
    public Node getView() {
        updateValidation();
        VBox root = new VBox(24);
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(32));

        VBox header = new VBox(6);
        header.getStyleClass().add("screen-header");
        Label titleLabel = new Label("Constraints & Validation");
        titleLabel.getStyleClass().add("screen-title");
        Label subtitleLabel = new Label("Check scenario completeness and run the solver.");
        subtitleLabel.getStyleClass().add("screen-subtitle");
        header.getChildren().addAll(titleLabel, subtitleLabel);

        VBox resourcesCard = createCard("Resources", "Classrooms, teachers, subjects, student groups");
        VBox coursesCard = createCourseFollowUpCard();
        VBox timeslotsCard = createCard("Timeslots", "Available time slots");
        VBox blockedCard = createBlockedClassroomsCard();
        VBox blockedTeachersCard = createBlockedTeachersCard();

        Button solveButton = new Button("Solve");
        this.solveButton = solveButton;
        solveButton.getStyleClass().add("primary-button");
        solveButton.setDisable(hasErrors(scenarioViewModel));
        solveButton.setOnAction(e -> startSolve(solveButton));
        addListeners();

        HBox actions = new HBox(12);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button setupBtn = new Button("Go to Setup");
        setupBtn.getStyleClass().add("secondary-button");
        setupBtn.setOnAction(e -> navigateTo(Screen.SETUP));
        Button coursesBtn = new Button("Go to Courses");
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
        Label lbl = new Label("Solving...");
        lbl.getStyleClass().add("card-title");
        Button cancel = new Button("Cancel");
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
            Dialogs.error("Cannot start solving", Dialogs.messageOf(ex));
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
            Dialogs.error("Solving failed", Dialogs.messageOf(solverService.getException()));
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

    private VBox createCard(String title, String subtitle) {
        VBox card = new VBox(8);
        card.getStyleClass().add("card");
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        Label s = new Label(subtitle);
        s.getStyleClass().add("card-subtitle");
        card.getChildren().addAll(t, s);
        return card;
    }

    private VBox createCourseFollowUpCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label title = new Label("Course Constraints");
        title.getStyleClass().add("card-title");
        Label subtitle = new Label("Link courses that must be scheduled in consecutive timeslots.");
        subtitle.getStyleClass().add("card-subtitle");

        ComboBox<CourseViewModel> fromCourse = new ComboBox<>();
        fromCourse.setItems(FXCollections.observableArrayList());
        fromCourse.setPromptText("Course to follow");
        fromCourse.setMaxWidth(Double.MAX_VALUE);
        fromCourse.setConverter(courseConverter());
        ComboBox<CourseViewModel> toCourse = new ComboBox<>();
        toCourse.setItems(FXCollections.observableArrayList());
        toCourse.setPromptText("Next course");
        toCourse.setMaxWidth(Double.MAX_VALUE);
        toCourse.setConverter(courseConverter());

        Button linkButton = new Button("Add link");
        linkButton.getStyleClass().add("secondary-button");
        Label feedback = new Label();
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
                Label empty = new Label(courses.isEmpty() ? "Add courses before creating follow-up chains."
                        : "No follow-up chains yet.");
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
                            Label arrow = new Label("→");
                            arrow.getStyleClass().add("card-subtitle");
                            Button split = new Button("Split");
                            split.getStyleClass().add("ghost-button");
                            CourseViewModel predecessor = chain.get(i);
                            split.setAccessibleText("Split chain after " + predecessor.courseLabel());
                            split.setOnAction(event -> {
                                predecessor.nextCourseId(null);
                                feedback.setText("Chain split after " + predecessor.courseLabel() + ".");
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
            feedback.setText("Linked " + from.courseLabel() + " to " + to.courseLabel() + ".");
            fromCourse.setValue(null);
            toCourse.setValue(null);
            refreshRef[0].run();
        });
        fromCourse.valueProperty().addListener((obs, oldValue, newValue) -> refreshRef[0].run());
        toCourse.valueProperty().addListener((obs, oldValue, newValue) -> refreshRef[0].run());
        HBox editor = new HBox(8, fromCourse, toCourse, linkButton);
        editor.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(fromCourse, javafx.scene.layout.Priority.ALWAYS);
        HBox.setHgrow(toCourse, javafx.scene.layout.Priority.ALWAYS);
        Label sectionTitle = new Label("Follow-up chains");
        sectionTitle.getStyleClass().add("card-title");
        card.getChildren().addAll(title, subtitle, editor, feedback, new Separator(), sectionTitle, chains);
        refreshRef[0].run();

        return card;
    }

    private StringConverter<CourseViewModel> courseConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(CourseViewModel course) {
                return course == null ? "" : course.courseLabel();
            }

            @Override
            public CourseViewModel fromString(String value) {
                return null;
            }
        };
    }

    private VBox createBlockedClassroomsCard() {
        VBox card = new VBox(12);
        card.getStyleClass().add("card");
        Label title = new Label("Blocked Classrooms");
        title.getStyleClass().add("card-title");
        Label subtitle = new Label("Mark specific timeslots as unavailable for a classroom.");
        subtitle.getStyleClass().add("card-subtitle");

        ComboBox<ClassroomViewModel> roomCombo = new ComboBox<>();
        roomCombo.setItems(scenarioViewModel.classrooms());
        roomCombo.setPromptText("Select classroom");
        roomCombo.setPrefWidth(220);
        roomCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ClassroomViewModel object) {
                return object == null ? "" : object.getName();
            }

            @Override
            public ClassroomViewModel fromString(String string) {
                return null;
            }
        });

        ComboBox<TimeslotViewModel> slotCombo = new ComboBox<>();
        slotCombo.setItems(scenarioViewModel.timeslots());
        slotCombo.setPromptText("Select timeslot");
        slotCombo.setPrefWidth(220);
        slotCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TimeslotViewModel object) {
                return object == null ? "" : object.getDayOfWeek() + " " + object.getStartTime();
            }

            @Override
            public TimeslotViewModel fromString(String string) {
                return null;
            }
        });

        Button addBlock = new Button("Block Timeslot");
        addBlock.getStyleClass().add("secondary-button");
        addBlock.setOnAction(e -> {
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

        Button removeBlock = new Button("Remove Selected");
        removeBlock.getStyleClass().add("ghost-button");
        removeBlock.setOnAction(e -> {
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
        Label title = new Label("Unavailable Teachers");
        title.getStyleClass().add("card-title");
        Label subtitle = new Label("Mark specific timeslots as unavailable for a teacher.");
        subtitle.getStyleClass().add("card-subtitle");

        ComboBox<String> teacherCombo = new ComboBox<>(scenarioViewModel.teachers());
        teacherCombo.setPromptText("Select teacher");
        teacherCombo.setPrefWidth(220);

        ComboBox<TimeslotViewModel> slotCombo = new ComboBox<>();
        slotCombo.setItems(scenarioViewModel.timeslots());
        slotCombo.setPromptText("Select timeslot");
        slotCombo.setPrefWidth(220);
        slotCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TimeslotViewModel object) {
                return object == null ? "" : object.getDayOfWeek() + " " + object.getStartTime();
            }

            @Override
            public TimeslotViewModel fromString(String string) {
                return null;
            }
        });

        Spinner<Integer> importance = new Spinner<>();
        importance.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 10));
        importance.setEditable(true);
        importance.setPrefWidth(85);
        importance.setAccessibleText("Importance of teacher unavailability, from 0 to 10");
        Label importanceLabel = new Label("Importance (0–10)");

        Button addBlock = new Button("Block Timeslot");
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
        blockedList.setPlaceholder(new Label("No unavailable timeslots for the selected teacher."));
        blockedList.setCellFactory(_ -> new ListCell<>() {
            private OccupiedTimeslotViewModel boundItem;
            private javafx.beans.property.ObjectProperty<Integer> boundPenalty;
            private final Label timeslot = new Label();
            private final Spinner<Integer> itemImportance = new Spinner<>();
            private final HBox row = new HBox(12, timeslot, new Label("Importance"), itemImportance);

            {
                row.setAlignment(Pos.CENTER_LEFT);
                itemImportance.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10, 10));
                itemImportance.setEditable(true);
                itemImportance.setPrefWidth(85);
                itemImportance.setAccessibleText("Importance of teacher unavailability, from 0 to 10");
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
                    timeslot.setText(item.getDayOfWeek() + " " + item.getStartTime());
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

        Button removeBlock = new Button("Remove Selected");
        removeBlock.getStyleClass().add("ghost-button");
        removeBlock.disableProperty().bind(blockedList.getSelectionModel().selectedItemProperty().isNull());
        removeBlock.setOnAction(e -> {
            OccupiedTimeslotViewModel selected = blockedList.getSelectionModel().getSelectedItem();
            if (selected != null && blockedList.getItems() != null) {
                blockedList.getItems().remove(selected);
            }
        });

        card.getChildren().addAll(title, subtitle, form,
                new InfoLabel("10 marks a high priority and 0 a low priority. The score is saved with the scenario."),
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
        List<ValidationIssue> issues = ScenarioValidator.validate(scenarioViewModel);
        validationBanner.setIssues(issues);
    }

    private boolean hasErrors(ScenarioViewModel vm) {
        return ScenarioValidator.validate(vm).stream()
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
