package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.model.TeacherDto;
import io.joranvanbelle.tiemeplan.variables.OccupiedTimeslot;
import io.joranvanbelle.tiemeplan.variables.Teacher;

import java.time.DayOfWeek;
import java.time.LocalTime;
import javafx.beans.Observable;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class TeacherViewModel {

    private final StringProperty name = new SimpleStringProperty("");
    private final ObservableList<OccupiedTimeslotViewModel> occupiedTimeslots = FXCollections.observableArrayList(
            timeslot -> new Observable[] { timeslot.dayOfWeekProperty(), timeslot.startTimeProperty(),
                    timeslot.penaltyProperty() });

    public TeacherViewModel() {
    }

    public TeacherViewModel(String name) {
        this.name.set(name);
    }

    public static TeacherViewModel of(Teacher teacher) {
        var viewModel = new TeacherViewModel(teacher.value());
        viewModel.occupiedTimeslots.addAll(teacher.occupiedTimeslots().stream()
                .map(OccupiedTimeslotViewModel::of)
                .toList());
        return viewModel;
    }

    public static TeacherViewModel of(TeacherDto dto) {
        var viewModel = new TeacherViewModel(dto.name());
        viewModel.occupiedTimeslots.addAll(dto.occupiedTimeslots().stream()
                .map(OccupiedTimeslotViewModel::of)
                .toList());
        return viewModel;
    }

    public StringProperty nameProperty() {
        return name;
    }

    public String getName() {
        return name.get();
    }

    public void setName(String value) {
        name.set(value);
    }

    public ObservableList<OccupiedTimeslotViewModel> occupiedTimeslots() {
        return occupiedTimeslots;
    }

    public boolean isOccupied(DayOfWeek dayOfWeek, LocalTime startTime) {
        return occupiedTimeslots.stream()
                .anyMatch(slot -> slot.getDayOfWeek() == dayOfWeek && slot.getStartTime().equals(startTime));
    }

    public boolean block(DayOfWeek dayOfWeek, LocalTime startTime) {
        return block(dayOfWeek, startTime, OccupiedTimeslot.DEFAULT_PENALTY);
    }

    public boolean block(DayOfWeek dayOfWeek, LocalTime startTime, int penalty) {
        if (isOccupied(dayOfWeek, startTime)) {
            return false;
        }
        return occupiedTimeslots.add(OccupiedTimeslotViewModel.of(dayOfWeek, startTime, penalty));
    }

    public Teacher toDomain() {
        return new Teacher(name.get(), occupiedTimeslots.stream()
                .map(OccupiedTimeslotViewModel::toDomain)
                .toList());
    }

    public TeacherDto toDto() {
        return new TeacherDto(name.get(), occupiedTimeslots.stream()
                .map(OccupiedTimeslotViewModel::toDto)
                .toList());
    }
}
