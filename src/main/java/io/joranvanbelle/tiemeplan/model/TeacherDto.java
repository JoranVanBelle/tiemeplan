package io.joranvanbelle.tiemeplan.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// spotless:off
public record TeacherDto(
        @JsonAlias({"name"}) @JsonProperty("value") String name,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) @JsonProperty("occupiedTimeslots") List<OccupiedTimeslotDto> occupiedTimeslots){
// spotless:on
    public TeacherDto {
        occupiedTimeslots = occupiedTimeslots == null ? List.of() : List.copyOf(occupiedTimeslots);
    }

    public TeacherDto(String name) {
        this(name, List.of());
    }

}
