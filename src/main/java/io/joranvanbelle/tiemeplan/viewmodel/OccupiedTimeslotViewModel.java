package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.model.OccupiedTimeslotDto;
import io.joranvanbelle.tiemeplan.variables.OccupiedTimeslot;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.time.DayOfWeek;
import java.time.LocalTime;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;

public class OccupiedTimeslotViewModel {
    private final ObjectProperty<TimeslotViewModel> timeslot = new SimpleObjectProperty<>();
    private final IntegerProperty penalty = new SimpleIntegerProperty();

    public OccupiedTimeslotViewModel() {
    }

    public OccupiedTimeslotViewModel(TimeslotViewModel timeslot, int penalty) {
        this.timeslot.set(timeslot);
        this.penalty.set(penalty);
    }

    public static OccupiedTimeslotViewModel of(OccupiedTimeslotDto dto) {
        return new OccupiedTimeslotViewModel(TimeslotViewModel.of(dto.timeslot()), dto.penalty());
    }

    public static OccupiedTimeslotViewModel of(OccupiedTimeslot occupiedTimeslot) {
        return new OccupiedTimeslotViewModel(
                TimeslotViewModel.of(occupiedTimeslot.timeslot()), occupiedTimeslot.penalty());
    }

    public static OccupiedTimeslotViewModel of(DayOfWeek dayOfWeek, LocalTime startTime) {
        return of(dayOfWeek, startTime, OccupiedTimeslot.DEFAULT_PENALTY);
    }

    public static OccupiedTimeslotViewModel of(DayOfWeek dayOfWeek, LocalTime startTime, int penalty) {
        return new OccupiedTimeslotViewModel(new TimeslotViewModel(dayOfWeek, startTime),
                penalty);
    }

    public IntegerProperty penaltyProperty() {
        return penalty;
    }

    public int getPenalty() {
        return penalty.get();
    }

    public ObjectProperty<DayOfWeek> dayOfWeekProperty() {
        return timeslot.get().dayOfWeekProperty();
    }

    public DayOfWeek getDayOfWeek() {
        return timeslot.get().getDayOfWeek();
    }

    public void setDayOfWeek(DayOfWeek value) {
        timeslot.get().setDayOfWeek(value);
    }

    public ObjectProperty<LocalTime> startTimeProperty() {
        return timeslot.get().startTimeProperty();
    }

    public LocalTime getStartTime() {
        return timeslot.get().getStartTime();
    }

    public void setStartTime(LocalTime value) {
        timeslot.get().setStartTime(value);
    }

    public OccupiedTimeslot toDomain() {
        return new OccupiedTimeslot(timeslot.get().toDomain(), penalty.get());
    }

    public Timeslot toTimeslot() {
        return timeslot.get().toDomain();
    }

    public OccupiedTimeslotDto toDto() {
        return new OccupiedTimeslotDto(timeslot.get().toDto(), penalty.get());
    }
}
