package io.joranvanbelle.tiemeplan.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.joranvanbelle.tiemeplan.variables.OccupiedTimeslot;

public record OccupiedTimeslotDto(
        @JsonUnwrapped TimeslotDto timeslot,
        int penalty) {

    @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
    public OccupiedTimeslotDto(
            @JsonUnwrapped @JsonProperty("timeslot") TimeslotDto timeslot,
            @JsonProperty("penalty") Integer penalty) {
        this(timeslot, penalty != null ? penalty : OccupiedTimeslot.DEFAULT_PENALTY);
    }

    public static OccupiedTimeslotDto of(TimeslotDto timeslot) {
        return new OccupiedTimeslotDto(timeslot, OccupiedTimeslot.DEFAULT_PENALTY);
    }
}
