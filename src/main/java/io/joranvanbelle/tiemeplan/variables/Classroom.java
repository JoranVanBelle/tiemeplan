package io.joranvanbelle.tiemeplan.variables;

import java.util.List;

public record Classroom(String name, int capacity, List<OccupiedTimeslot> occupiedTimeslots)
        implements
            Blockable {

    public boolean canHoldStudentGroup(int studentGroupSize) {
        return capacity >= studentGroupSize;
    }

    @Override
    public List<OccupiedTimeslot> occupiedTimeslots() {
        return List.copyOf(occupiedTimeslots);
    }
}
