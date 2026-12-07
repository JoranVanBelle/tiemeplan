package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.model.ClassroomDto;
import io.joranvanbelle.tiemeplan.variables.Classroom;

import java.time.DayOfWeek;
import java.time.LocalTime;
import javafx.beans.Observable;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class ClassroomViewModel {

    private final StringProperty name = new SimpleStringProperty("");
    private final IntegerProperty capacity = new SimpleIntegerProperty(0);
    private final ObservableList<OccupiedTimeslotViewModel> occupiedTimeslots = FXCollections.observableArrayList(
            timeslot -> new Observable[] { timeslot.dayOfWeekProperty(), timeslot.startTimeProperty(),
                    timeslot.penaltyProperty() });

    public ClassroomViewModel() {
    }

    public ClassroomViewModel(String name, int capacity) {
        this.name.set(name);
        this.capacity.set(capacity);
    }

    public static ClassroomViewModel of(Classroom classroom) {
        var viewModel = new ClassroomViewModel(classroom.name(), classroom.capacity());
        classroom.occupiedTimeslots().stream()
                .map(OccupiedTimeslotViewModel::of)
                .forEach(viewModel.occupiedTimeslots::add);
        return viewModel;
    }

    public static ClassroomViewModel of(ClassroomDto dto) {
        var viewModel = new ClassroomViewModel(dto.name(), dto.capacity());
        dto.occupiedTimeslots().stream()
                .map(OccupiedTimeslotViewModel::of)
                .forEach(viewModel.occupiedTimeslots::add);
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

    public IntegerProperty capacityProperty() {
        return capacity;
    }

    public int getCapacity() {
        return capacity.get();
    }

    public void setCapacity(int value) {
        capacity.set(value);
    }

    public ObservableList<OccupiedTimeslotViewModel> occupiedTimeslots() {
        return occupiedTimeslots;
    }

    public boolean isOccupied(DayOfWeek dayOfWeek, LocalTime startTime) {
        return occupiedTimeslots.stream()
                .anyMatch(timeslot -> timeslot.getDayOfWeek() == dayOfWeek
                        && timeslot.getStartTime().equals(startTime));
    }

    public boolean block(DayOfWeek dayOfWeek, LocalTime startTime) {
        if (isOccupied(dayOfWeek, startTime)) {
            return false;
        }
        return occupiedTimeslots.add(OccupiedTimeslotViewModel.of(dayOfWeek, startTime));
    }

    public Classroom toDomain() {
        return new Classroom(name.get(), capacity.get(),
                occupiedTimeslots.stream()
                        .map(OccupiedTimeslotViewModel::toDomain)
                        .toList());
    }

    public ClassroomDto toDto() {
        return new ClassroomDto(name.get(), capacity.get(),
                occupiedTimeslots.stream()
                        .map(OccupiedTimeslotViewModel::toDto)
                        .toList());
    }
}
