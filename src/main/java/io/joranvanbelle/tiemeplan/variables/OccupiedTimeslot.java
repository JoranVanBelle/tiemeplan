package io.joranvanbelle.tiemeplan.variables;

public record OccupiedTimeslot(Timeslot timeslot, int penalty) {

    public static final int DEFAULT_PENALTY = 10;

    public static OccupiedTimeslot of(Timeslot timeslot) {
        return new OccupiedTimeslot(timeslot, DEFAULT_PENALTY);
    }

}
