package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.CourseMother;
import io.joranvanbelle.tiemeplan.service.LanguageService;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ScenarioValidatorTest {

    ScenarioValidator scenarioValidator = new ScenarioValidator(new LanguageService());

    @Test
    void validScenarioHasNoIssues() {
        assertThat(scenarioValidator.validate(validScenario())).isEmpty();
    }

    @Test
    void reportsMissingSections() {
        // given
        ScenarioViewModel scenario = new ScenarioViewModel();

        // when
        var codes = errorCodes(scenario);

        // then
        assertThat(codes).contains("scenario.no-timeslots", "scenario.no-classrooms", "scenario.no-courses");
    }

    @Test
    void issuesIdentifyTheirNavigationArea() {
        // given
        ScenarioViewModel scenario = new ScenarioViewModel();

        // when
        var issues = scenarioValidator.validate(scenario);

        // then
        assertThat(issues).anyMatch(issue -> issue.code().equals("scenario.no-classrooms")
                && issue.area() == ValidationArea.SETUP);
        assertThat(issues).anyMatch(issue -> issue.code().equals("scenario.no-courses")
                && issue.area() == ValidationArea.COURSES);
    }

    @Test
    void detectsDuplicateNamesIgnoringCaseAndWhitespace() {
        // given
        var scenario = validScenario();
        scenario.teachers().add(" ms. smith ");

        // when
        List<String> actual = errorCodes(scenario);

        // then
        assertThat(actual).contains("teacher.duplicate");
    }

    @Test
    void detectsInvalidCapacitiesAndSizes() {
        // given
        var scenario = validScenario();
        scenario.classrooms().getFirst().setCapacity(0);
        scenario.studentGroups().getFirst().size(0);

        // when
        List<String> actual = errorCodes(scenario);

        // then
        assertThat(actual).contains("classroom.capacity", "studentGroup.size");
    }

    @Test
    void detectsIncompleteCourse() {
        // given
        var scenario = validScenario();
        var course = scenario.courses().getFirst();
        course.teacher(" ");
        course.subject("");
        course.studentGroups().clear();

        // when
        List<String> actual = errorCodes(scenario);

        // then
        assertThat(actual).contains("course.teacher-blank", "course.subject-blank", "course.no-groups");
    }

    @Test
    void detectsCourseThatFitsNoClassroom() {
        // given
        var scenario = validScenario();
        scenario.classrooms().getFirst().setCapacity(5);

        // when
        List<String> actual = errorCodes(scenario);

        // then
        assertThat(actual).contains("course.no-classroom-capacity");
    }

    @Test
    void detectsClassroomTimeslotThatIsNotDefined() {
        // given
        var scenario = validScenario();
        scenario.classrooms().getFirst().occupiedTimeslots()
                .add(OccupiedTimeslotViewModel.of(DayOfWeek.TUESDAY, LocalTime.of(10, 0)));

        // when
        List<String> actual = errorCodes(scenario);

        // then
        assertThat(actual).contains("classroom.unknown-timeslot");
    }

    @Test
    void warnsAboutUnusedPeople() {
        // given
        var scenario = validScenario();
        scenario.teachers().add("Mr. Unused");

        // when
        var codes = codes(scenario, ValidationSeverity.WARNING);

        // then
        assertThat(codes).contains("teacher.unused");
    }

    @Nested
    class CycleTests {

        @Test
        void validChain() {
            // given
            var scenario = new ScenarioViewModel();
            var courseA = CourseViewModel.of(CourseMother.newCourse()
                    .id("A")
                    .subject("Math")
                    .build());
            var courseB = CourseViewModel.of(CourseMother.newCourse()
                    .id("B")
                    .subject("English")
                    .nextCourseId(courseA.id())
                    .build());
            var courseC = CourseViewModel.of(CourseMother.newCourse()
                    .id("C")
                    .subject("French")
                    .nextCourseId(courseB.id())
                    .build());

            scenario.courses().addAll(List.of(courseA, courseB, courseC));
            scenario.timeslots().addAll(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(9, 0)),
                    new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(10, 0)),
                    new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(11, 0)));
            scenario.classrooms().addAll(new ClassroomViewModel("room1", 30), new ClassroomViewModel("room2", 30));

            // when
            List<String> actual = errorCodes(scenario);

            // then
            assertThat(actual).isEmpty();
        }

        @Test
        void referenceItselfAsNextCourse() {
            // given
            var scenario = new ScenarioViewModel();
            var courseA = CourseViewModel.of(CourseMother.newCourse()
                    .id("A")
                    .subject("Math")
                    .nextCourseId("A")
                    .build());

            scenario.courses().add(courseA);
            scenario.timeslots().add(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(9, 0)));
            scenario.classrooms().add(new ClassroomViewModel("room1", 30));

            // when
            List<String> actual = errorCodes(scenario);

            // then
            assertThat(actual).containsExactly("course.next-self");
        }

        @Test
        void referenceUnknownCourse() {
            // given
            var scenario = new ScenarioViewModel();
            var courseA = CourseViewModel.of(CourseMother.newCourse()
                    .id("A")
                    .subject("Math")
                    .nextCourseId("B")
                    .build());

            scenario.courses().add(courseA);
            scenario.timeslots().add(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(9, 0)));
            scenario.classrooms().add(new ClassroomViewModel("room1", 30));

            // when
            List<String> actual = errorCodes(scenario);

            // then
            assertThat(actual).containsExactly("course.next-unknown");
        }

        @Test
        void containsCycle() {
            // given
            var scenario = new ScenarioViewModel();
            var courseA = CourseViewModel.of(CourseMother.newCourse()
                    .id("A")
                    .subject("Math")
                    .nextCourseId("B")
                    .build());
            var courseB = CourseViewModel.of(CourseMother.newCourse()
                    .id("B")
                    .subject("English")
                    .nextCourseId("C")
                    .build());
            var courseC = CourseViewModel.of(CourseMother.newCourse()
                    .id("C")
                    .subject("French")
                    .nextCourseId("A")
                    .build());

            scenario.courses().addAll(List.of(courseA, courseB, courseC));
            scenario.timeslots().addAll(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(9, 0)),
                    new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(10, 0)),
                    new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(11, 0)));
            scenario.classrooms().addAll(new ClassroomViewModel("room1", 30), new ClassroomViewModel("room2", 30));

            // when
            List<String> actual = errorCodes(scenario);

            // then
            assertThat(actual).containsExactlyInAnyOrder("course.next-cycle", "course.next-longest-chain");
        }

        @Test
        void chainTooLong() {
            // given
            var scenario = new ScenarioViewModel();
            var courseA = CourseViewModel.of(CourseMother.newCourse()
                    .id("A")
                    .subject("Math")
                    .nextCourseId("B")
                    .build());
            var courseB = CourseViewModel.of(CourseMother.newCourse()
                    .id("B")
                    .subject("English")
                    .build());

            scenario.courses().addAll(List.of(courseA, courseB));
            scenario.timeslots().addAll(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(9, 0)));
            scenario.classrooms().addAll(new ClassroomViewModel("room1", 30));

            // when
            List<String> actual = errorCodes(scenario);

            // then
            assertThat(actual).containsExactlyInAnyOrder("course.next-longest-chain");
        }
    }

    private ScenarioViewModel validScenario() {
        var scenario = new ScenarioViewModel();
        scenario.timeslots().add(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(10, 0)));
        scenario.classrooms().add(new ClassroomViewModel("room1", 30));
        scenario.teachers().add("Ms. Smith");
        scenario.subjects().add("Math");
        scenario.studentGroups().add(new StudentGroupViewModel("1A", 10));

        var course = new CourseViewModel("Ms. Smith", "Math");
        course.studentGroups().add(new StudentGroupViewModel("1A", 10));
        scenario.courses().add(course);
        return scenario;
    }

    private List<String> errorCodes(ScenarioViewModel scenario) {
        return codes(scenario, ValidationSeverity.ERROR);
    }

    private List<String> codes(ScenarioViewModel scenario, ValidationSeverity severity) {
        return scenarioValidator.validate(scenario).stream()
                .filter(issue -> issue.severity() == severity)
                .map(ValidationIssue::code)
                .toList();
    }
}
