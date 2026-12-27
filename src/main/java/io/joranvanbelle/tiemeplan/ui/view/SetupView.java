package io.joranvanbelle.tiemeplan.ui.view;

import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.service.converters.DayOfWeekStringConverter;
import io.joranvanbelle.tiemeplan.service.converters.TimeStringConverter;
import io.joranvanbelle.tiemeplan.ui.component.InfoLabel;
import io.joranvanbelle.tiemeplan.ui.component.NamedSizeTableSection;
import io.joranvanbelle.tiemeplan.ui.component.StringListSection;
import io.joranvanbelle.tiemeplan.ui.dialog.Dialogs;
import io.joranvanbelle.tiemeplan.ui.navigation.ViewProvider;
import io.joranvanbelle.tiemeplan.viewmodel.ClassroomViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.ScenarioViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.StudentGroupViewModel;
import io.joranvanbelle.tiemeplan.viewmodel.TimeslotViewModel;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.beans.binding.StringBinding;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public class SetupView implements ViewProvider {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final StringConverter<LocalTime> TIME_CONVERTER = new TimeStringConverter(TIME_FMT);

    private final ScenarioViewModel scenarioViewModel;
    private final LanguageService languageService;

    public SetupView(ScenarioViewModel scenarioViewModel, LanguageService languageService) {
        this.scenarioViewModel = scenarioViewModel;
        this.languageService = languageService;
    }

    @Override
    public Node getView() {
        VBox root = new VBox(16);
        root.getStyleClass().add("screen");
        root.setPadding(new Insets(24));

        VBox header = new VBox(4);
        header.getStyleClass().add("screen-header");
        Label titleLabel = new InfoLabel();
        titleLabel.textProperty().bind(languageService.text("setup.title"));
        titleLabel.getStyleClass().add("screen-title");
        InfoLabel subtitleLabel = new InfoLabel();
        subtitleLabel.textProperty().bind(languageService.text("setup.subtitle"));
        subtitleLabel.getStyleClass().add("screen-subtitle");
        header.getChildren().addAll(titleLabel, subtitleLabel);

        SplitPane split = new SplitPane();
        split.setDividerPositions(0.5);

        VBox leftContent = new VBox(12);
        leftContent.setPadding(new Insets(0, 12, 0, 0));
        leftContent.getChildren().addAll(createClassroomsSection(), createTimeslotsSection());
        VBox.setVgrow(leftContent, Priority.ALWAYS);

        ScrollPane leftScroll = createScrollPane(leftContent);

        VBox rightContent = new VBox(12);
        rightContent.setPadding(new Insets(0, 0, 0, 12));
        rightContent.getChildren().addAll(createTeachersSection(), createSubjectsSection(),
                createStudentGroupsSection());
        VBox.setVgrow(rightContent, Priority.ALWAYS);

        ScrollPane rightScroll = createScrollPane(rightContent);

        split.getItems().addAll(leftScroll, rightScroll);
        VBox.setVgrow(split, Priority.ALWAYS);

        root.getChildren().addAll(header, split);
        return root;
    }

    private ScrollPane createScrollPane(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("scroll-pane");
        return scroll;
    }

    private TitledPane section(StringBinding title, Node content) {
        TitledPane pane = new TitledPane();
        pane.textProperty().bind(title);
        pane.setContent(content);
        pane.setCollapsible(true);
        pane.setExpanded(true);
        return pane;
    }

    private TitledPane createClassroomsSection() {
        return section(languageService.text("setup.section.classrooms.title"), new NamedSizeTableSection<>(
                languageService.text("general.name"),
                languageService.text("setup.section.classrooms.input.label"),
                languageService.text("setup.section.classrooms.input.placeholder"),
                languageService.text("setup.section.classrooms.existing.name.label"),
                languageService.text("setup.section.classrooms.existing.capacity.label"),
                1, 1000, 30, scenarioViewModel.classrooms(),
                ClassroomViewModel::nameProperty, ClassroomViewModel::capacityProperty,
                ClassroomViewModel::new,
                languageService.text("setup.section.classrooms.existing.duplicate.title"),
                languageService.text("setup.section.classrooms.existing.duplicate.message"),
                languageService.text("general.button.remove-selected"),
                languageService.text("setup.section.classrooms.existing.empty")));
    }

    private TitledPane createStudentGroupsSection() {
        return section(languageService.text("setup.section.student-groups.title"), new NamedSizeTableSection<>(
                languageService.text("general.name"),
                languageService.text("setup.section.student-groups.input.label"),
                languageService.text("setup.section.student-groups.input.placeholder"),
                languageService.text("setup.section.student-groups.existing.name.label"),
                languageService.text("setup.section.student-groups.existing.size.label"),
                1, 500, 20, scenarioViewModel.studentGroups(),
                StudentGroupViewModel::nameProperty, StudentGroupViewModel::sizeProperty,
                StudentGroupViewModel::new,
                languageService.text("setup.section.student-groups.existing.duplicate.title"),
                languageService.text("setup.section.student-groups.existing.duplicate.message"),
                languageService.text("general.button.remove-selected"),
                languageService.text("setup.section.student-groups.existing.empty")));
    }

    private TitledPane createTeachersSection() {
        return section(languageService.text("setup.section.teachers.title"), new StringListSection(
                languageService.text("setup.section.teachers.input.label"),
                languageService.text("setup.section.teachers.input.placeholder"),
                languageService.text("setup.section.teachers.existing.name.label"),
                scenarioViewModel.teachers(),
                languageService.text("setup.section.teachers.existing.duplicate.title"),
                languageService.text("setup.section.teachers.existing.duplicate.message"),
                languageService.text("general.button.remove-selected"),
                languageService.text("setup.section.teachers.existing.empty")));
    }

    private TitledPane createSubjectsSection() {
        return section(languageService.text("setup.section.subjects.title"), new StringListSection(
                languageService.text("setup.section.subjects.input.label"),
                languageService.text("setup.section.subjects.input.placeholder"),
                languageService.text("setup.section.subjects.existing.name.label"),
                scenarioViewModel.subjects(),
                languageService.text("setup.section.subjects.existing.duplicate.title"),
                languageService.text("setup.section.subjects.existing.duplicate.message"),
                languageService.text("general.button.remove-selected"),
                languageService.text("setup.section.subjects.existing.empty")));
    }

    private TitledPane createTimeslotsSection() {
        VBox box = new VBox(10);
        box.setPadding(new Insets(8));

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        form.getColumnConstraints().addAll(c1, c2);

        ComboBox<DayOfWeek> dayCombo = new ComboBox<>();
        dayCombo.getItems().addAll(DayOfWeek.values());
        var dayOfWeekStringConverter = new DayOfWeekStringConverter(languageService);
        dayCombo.setConverter(dayOfWeekStringConverter);
        dayCombo.setValue(DayOfWeek.MONDAY);
        dayCombo.setMaxWidth(Double.MAX_VALUE);

        languageService.bundleProperty().addListener(
                (_, _, _) -> {
                    var selected = dayCombo.getValue();

                    dayCombo.setConverter(null);
                    dayCombo.setConverter(dayOfWeekStringConverter);

                    dayCombo.setValue(null);
                    dayCombo.setValue(selected);
                });

        TextField timeField = new TextField();
        timeField.textProperty().bind(languageService.text("setup.section.timeslots.input.time.placeholder"));
        timeField.promptTextProperty()
                .bind(languageService.text("setup.section.timeslots.input.time.placeholder.unit"));

        var dayLabel = new InfoLabel();
        dayLabel.textProperty().bind(languageService.text("setup.section.timeslots.input.day.label"));
        form.add(dayLabel, 0, 0);
        form.add(dayCombo, 1, 0);

        var startTimeLabel = new InfoLabel();
        startTimeLabel.textProperty().bind(languageService.text("setup.section.timeslots.input.start-time.label"));
        form.add(startTimeLabel, 0, 1);
        form.add(timeField, 1, 1);

        Button addBtn = new Button();
        addBtn.textProperty().bind(languageService.text("setup.section.timeslots.input.label"));
        addBtn.getStyleClass().add("secondary-button");
        addBtn.setOnAction(e -> {
            try {
                LocalTime time = LocalTime.parse(timeField.getText().trim(), TIME_FMT);
                DayOfWeek day = dayCombo.getValue();
                if (day == null) {
                    return;
                }
                boolean exists = scenarioViewModel.timeslots().stream()
                        .anyMatch(t -> t.getDayOfWeek() == day && time.equals(t.getStartTime()));
                if (exists) {
                    Dialogs.warning(
                            languageService.text("setup.section.timeslots.existing.duplicate.title"),
                            languageService.text("setup.section.timeslots.existing.duplicate.message"));
                    timeField.requestFocus();
                    timeField.selectAll();
                    return;
                }
                scenarioViewModel.timeslots().add(new TimeslotViewModel(day, time));
            } catch (DateTimeParseException ex) {
                Dialogs.warning(
                        languageService.text("setup.section.timeslots.existing.invalid.title"),
                        languageService.text("setup.section.timeslots.existing.invalid.message"));
                timeField.requestFocus();
                timeField.selectAll();
            }
        });

        HBox formActions = new HBox(addBtn);
        formActions.setAlignment(Pos.CENTER_RIGHT);

        TableView<TimeslotViewModel> table = new TableView<>(scenarioViewModel.timeslots());
        var emptyLabel = new InfoLabel();
        emptyLabel.textProperty().bind(languageService.text("setup.section.timeslots.existing.empty"));
        table.setPlaceholder(emptyLabel);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPrefHeight(200);
        table.setMinHeight(160);

        TableColumn<TimeslotViewModel, DayOfWeek> dayCol = new TableColumn<>();
        dayCol.textProperty().bind(languageService.text("setup.section.timeslots.existing.column.day"));
        dayCol.setCellValueFactory(c -> c.getValue().dayOfWeekProperty());
        dayCol.setCellFactory(ComboBoxTableCell.forTableColumn(dayOfWeekStringConverter, DayOfWeek.values()));
        dayCol.setOnEditCommit(
                e -> e.getTableView().getItems().get(e.getTablePosition().getRow()).setDayOfWeek(e.getNewValue()));

        languageService.bundleProperty().addListener(
                (_, _, _) -> table.refresh());
        TableColumn<TimeslotViewModel, LocalTime> timeCol = new TableColumn<>();
        timeCol.textProperty().bind(languageService.text("setup.section.timeslots.existing.column.start-time"));
        timeCol.setCellValueFactory(c -> c.getValue().startTimeProperty());
        timeCol.setCellFactory(TextFieldTableCell.forTableColumn(TIME_CONVERTER));
        timeCol.setOnEditCommit(e -> {
            TimeslotViewModel item = e.getTableView().getItems().get(e.getTablePosition().getRow());
            LocalTime newTime = e.getNewValue();
            if (newTime == null) {
                Dialogs.warning(
                        languageService.text("setup.section.timeslots.existing.invalid.title"),
                        languageService.text("setup.section.timeslots.existing.invalid.message"));
                return;
            }
            item.setStartTime(newTime);
        });
        timeCol.setMaxWidth(140);

        table.getColumns().addAll(dayCol, timeCol);

        Button removeBtn = new Button();
        removeBtn.textProperty().bind(languageService.text("general.button.remove-selected"));
        removeBtn.getStyleClass().add("ghost-button");
        removeBtn.setOnAction(e -> {
            var selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                scenarioViewModel.timeslots().remove(selected);
            }
        });

        var addTimeslotLabel = new InfoLabel();
        addTimeslotLabel.textProperty().bind(languageService.text("setup.section.timeslots.input.label"));
        Label existingTimeslotsLabel = new InfoLabel();
        existingTimeslotsLabel.textProperty().bind(languageService.text("setup.section.timeslots.existing.name.label"));
        box.getChildren().addAll(addTimeslotLabel, form, formActions, existingTimeslotsLabel, table,
                removeBtn);
        return section(languageService.text("setup.section.timeslots.title"), box);
    }
}
