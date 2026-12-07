package io.joranvanbelle.tiemeplan.model;

import tools.jackson.dataformat.yaml.YAMLMapper;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioDtoYamlTest {

    private final YAMLMapper mapper = YAMLMapper.builder().build();

    @Test
    void serializesWithFriendlyJsonPropertyNames() {
        var id = UUID.randomUUID().toString();
        var dto = new ScenarioDto(ScenarioDto.CURRENT_SCHEMA_VERSION,
                List.of(new CourseDto(id, new TeacherDto("Ms. Smith"), new SubjectDto("Math"),
                        List.of(new StudentGroupDto("1A", 10)), null)),
                List.of(new ClassroomDto("room1", 30,
                        List.of(OccupiedTimeslotDto.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0)))))),
                List.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0))),
                List.of(new TeacherDto("Ms. Smith")),
                List.of(new SubjectDto("Math")),
                List.of(new StudentGroupDto("1A", 10)));

        var yaml = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(dto);

        assertThat(yaml).isEqualToIgnoringWhitespace("""
                ---
                schemaVersion: 2
                appVersion: null
                courses:
                - id: "%s"
                  teacher:
                    value: "Ms. Smith"
                  subject:
                    value: "Math"
                  studentGroups:
                  - name: "1A"
                    size: 10
                  nextCourseId: null
                classrooms:
                - name: "room1"
                  capacity: 30
                  occupiedTimeslots:
                  - dayOfWeek: "MONDAY"
                    startTime: "10:00:00"
                    penalty: 10
                timeslots:
                - dayOfWeek: "MONDAY"
                  startTime: "10:00:00"
                teachers:
                - value: "Ms. Smith"
                subjects:
                - value: "Math"
                studentGroups:
                - name: "1A"
                  size: 10""".formatted(id));
        assertThat(mapper.readValue(yaml, ScenarioDto.class)).isEqualTo(dto);
    }

    @Test
    void supportV1Schema() {
        var dto = new ScenarioDto(1,
                List.of(new CourseDto(new TeacherDto("Ms. Smith"), new SubjectDto("Math"),
                        List.of(new StudentGroupDto("1A", 10)))),
                List.of(new ClassroomDto("room1", 30,
                        List.of(OccupiedTimeslotDto.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0)))))),
                List.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0))),
                List.of(new TeacherDto("Ms. Smith")),
                List.of(new SubjectDto("Math")),
                List.of(new StudentGroupDto("1A", 10)));

        var yaml = mapper.writeValueAsString(dto);

        assertThat(yaml).isEqualToIgnoringWhitespace("""
                ---
                schemaVersion: 1
                appVersion: null
                courses:
                - id: "%s"
                  teacher:
                    value: "Ms. Smith"
                  subject:
                    value: "Math"
                  studentGroups:
                  - name: "1A"
                    size: 10
                  nextCourseId: null
                classrooms:
                - name: "room1"
                  capacity: 30
                  occupiedTimeslots:
                  - dayOfWeek: "MONDAY"
                    startTime: "10:00:00"
                    penalty: 10
                timeslots:
                - dayOfWeek: "MONDAY"
                  startTime: "10:00:00"
                teachers:
                - value: "Ms. Smith"
                subjects:
                - value: "Math"
                studentGroups:
                - name: "1A"
                  size: 10""".formatted(dto.courses().getFirst().id()));
        assertThat(mapper.readValue(yaml, ScenarioDto.class)).isEqualTo(dto);
    }

    @Test
    void importYamlScenario() {
        // given
        var scenario = """
                ---
                schemaVersion: 1
                appVersion: null
                courses:
                - id: "e239bbae-153f-4eb9-999c-4558e177fef8"
                  teacher:
                    value: "Ms. Smith"
                  subject:
                    value: "Math"
                  studentGroups:
                  - name: "1A"
                    size: 10
                  nextCourseId: null
                classrooms:
                - name: "room1"
                  capacity: 30
                  occupiedTimeslots:
                  - dayOfWeek: "MONDAY"
                    startTime: "10:00:00"
                    penalty: 5
                timeslots:
                - dayOfWeek: "MONDAY"
                  startTime: "10:00:00"
                teachers:
                - value: "Ms. Smith"
                subjects:
                - value: "Math"
                studentGroups:
                - name: "1A"
                  size: 10""";

        // when
        var actual = mapper.readValue(scenario, ScenarioDto.class);

        // then
        var expected = new ScenarioDto(1,
                List.of(new CourseDto("e239bbae-153f-4eb9-999c-4558e177fef8", new TeacherDto("Ms. Smith"),
                        new SubjectDto("Math"),
                        List.of(new StudentGroupDto("1A", 10)), null)),
                List.of(new ClassroomDto("room1", 30,
                        List.of(new OccupiedTimeslotDto(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0)), 5)))),
                List.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0))),
                List.of(new TeacherDto("Ms. Smith")),
                List.of(new SubjectDto("Math")),
                List.of(new StudentGroupDto("1A", 10)));

        assertThat(actual)
                .usingRecursiveComparison()
                .isEqualTo(expected);
    }

    @Test
    void teacherOccupiedTimeslotsRoundTrip() {
        var dto = new ScenarioDto(ScenarioDto.CURRENT_SCHEMA_VERSION,
                List.of(),
                List.of(),
                List.of(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0))),
                List.of(new TeacherDto("Ms. Smith",
                        List.of(new OccupiedTimeslotDto(new TimeslotDto(DayOfWeek.MONDAY, LocalTime.of(10, 0)), 7))),
                        new TeacherDto("Mr. Jones")),
                List.of(),
                List.of());

        var yaml = mapper.writeValueAsString(dto);

        assertThat(yaml).containsIgnoringWhitespaces("""
                teachers:
                - value: "Ms. Smith"
                  occupiedTimeslots:
                  - dayOfWeek: "MONDAY"
                    startTime: "10:00:00"
                    penalty: 7
                - value: "Mr. Jones"
                """);
        assertThat(mapper.readValue(yaml, ScenarioDto.class)).isEqualTo(dto);
    }
}
