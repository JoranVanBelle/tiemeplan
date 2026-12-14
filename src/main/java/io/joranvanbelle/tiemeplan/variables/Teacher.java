package io.joranvanbelle.tiemeplan.variables;

import java.util.List;

public record Teacher(String value, List<OccupiedTimeslot> occupiedTimeslots) implements Blockable {

    public Teacher {
        occupiedTimeslots = occupiedTimeslots == null ? List.of() : List.copyOf(occupiedTimeslots);
    }

    public Teacher(String value) {
        this(value, List.of());
    }

    @Override
    public List<OccupiedTimeslot> occupiedTimeslots() {
        return List.copyOf(occupiedTimeslots);
    }
}
