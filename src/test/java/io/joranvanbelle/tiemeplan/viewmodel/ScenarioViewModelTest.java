package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.model.ScenarioDto;
import io.joranvanbelle.tiemeplan.variables.OccupiedTimeslot;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScenarioViewModelTest {

    @Test
    void moveCourseReordersWithoutLosingEntries() {
        var scenario = scenarioWithCourses("A", "B", "C");

        scenario.moveCourse(0, 2);

        assertThat(courseSubjects(scenario)).containsExactly("B", "C", "A");
    }

    @Test
    void moveCourseUpAndDownRespectBoundaries() {
        var scenario = scenarioWithCourses("A", "B", "C");

        scenario.moveCourseUp(0);
        scenario.moveCourseDown(2);
        assertThat(courseSubjects(scenario)).containsExactly("A", "B", "C");

        scenario.moveCourseDown(0);
        assertThat(courseSubjects(scenario)).containsExactly("B", "A", "C");

        scenario.moveCourseUp(2);
        assertThat(courseSubjects(scenario)).containsExactly("B", "C", "A");
    }

    @Test
    void moveCourseRejectsOutOfBounds() {
        var scenario = scenarioWithCourses("A");

        assertThatThrownBy(() -> scenario.moveCourse(0, 1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> scenario.moveCourse(-1, 0)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    void changingBlockedTimeslotsNotifiesClassroomListListeners() {
        var scenario = new ScenarioViewModel();
        var classroom = new ClassroomViewModel("room1", 30);
        scenario.classrooms().add(classroom);

        var changes = new java.util.concurrent.atomic.AtomicInteger();
        scenario.classrooms().addListener((javafx.beans.InvalidationListener) _ -> changes.incrementAndGet());

        classroom.block(DayOfWeek.TUESDAY, LocalTime.of(10, 0));

        assertThat(changes.get()).isGreaterThan(0);
    }

    @Test
    void participantCountUpdatesWhenGroupSizeChanges() {
        var course = new CourseViewModel("Ms. Smith", "Math");
        var group = new StudentGroupViewModel("1A", 10);
        course.studentGroups().add(group);

        assertThat(course.participantCount()).isEqualTo(10);

        group.size(15);
        assertThat(course.participantCount()).isEqualTo(15);
    }

    @Test
    void dtoRoundTripPreservesCoursesOrderAndValues() {
        var scenario = scenarioWithCourses("A", "B", "C");
        scenario.timeslots().add(new TimeslotViewModel(DayOfWeek.MONDAY, LocalTime.of(10, 0)));
        scenario.teachers().add("Ms. Smith");
        scenario.subjects().addAll(List.of("A", "B", "C"));
        scenario.studentGroups().add(new StudentGroupViewModel("1A", 10));

        ScenarioDto dto = scenario.toDto();
        var reloaded = new ScenarioViewModel();
        reloaded.loadFrom(dto);

        assertThat(courseSubjects(reloaded)).containsExactly("A", "B", "C");
        assertThat(reloaded.toDto()).isEqualTo(dto);
    }

    @Test
    void teacherUnavailabilitySurvivesDtoRoundTrip() {
        var scenario = new ScenarioViewModel();
        scenario.teachers().addAll("Ms. Smith", "Mr. Jones");
        scenario.teacher("Ms. Smith").orElseThrow().block(DayOfWeek.MONDAY, LocalTime.of(10, 0));

        var reloaded = new ScenarioViewModel();
        reloaded.loadFrom(scenario.toDto());

        assertThat(reloaded.teacher("Ms. Smith").orElseThrow().isOccupied(DayOfWeek.MONDAY, LocalTime.of(10, 0)))
                .isTrue();
        assertThat(reloaded.teacher("Mr. Jones").orElseThrow().occupiedTimeslots()).isEmpty();
        assertThat(reloaded.toDto()).isEqualTo(scenario.toDto());
    }

    @Test
    void blockingTheSameTimeslotTwiceIsIgnored() {
        var teacher = new TeacherViewModel("Ms. Smith");

        assertThat(teacher.block(DayOfWeek.MONDAY, LocalTime.of(10, 0))).isTrue();
        assertThat(teacher.block(DayOfWeek.MONDAY, LocalTime.of(10, 0))).isFalse();
        assertThat(teacher.occupiedTimeslots()).hasSize(1);
    }

    @Test
    void renamingTeacherKeepsUnavailability() {
        var scenario = new ScenarioViewModel();
        scenario.teachers().add("Ms. Smith");
        scenario.teacher("Ms. Smith").orElseThrow().block(DayOfWeek.MONDAY, LocalTime.of(10, 0));

        scenario.teachers().set(0, "Mrs. Smith");

        assertThat(scenario.teacher("Ms. Smith")).isEmpty();
        var renamed = scenario.teacher("Mrs. Smith").orElseThrow();
        assertThat(renamed.getName()).isEqualTo("Mrs. Smith");
        assertThat(renamed.isOccupied(DayOfWeek.MONDAY, LocalTime.of(10, 0))).isTrue();
    }

    @Test
    void removingTeacherDropsUnavailability() {
        var scenario = new ScenarioViewModel();
        scenario.teachers().add("Ms. Smith");
        scenario.teacher("Ms. Smith").orElseThrow().block(DayOfWeek.MONDAY, LocalTime.of(10, 0));

        scenario.teachers().remove("Ms. Smith");
        scenario.teachers().add("Ms. Smith");

        assertThat(scenario.teacher("Ms. Smith").orElseThrow().occupiedTimeslots()).isEmpty();
    }

    @Test
    void domainCoursesCarryTeacherUnavailability() {
        var scenario = scenarioWithCourses("Math");
        scenario.teachers().add("Ms. Smith");
        scenario.teacher("Ms. Smith").orElseThrow().block(DayOfWeek.MONDAY, LocalTime.of(10, 0));

        var teacher = scenario.toDomainCourses().getFirst().teacher();

        assertThat(teacher.value()).isEqualTo("Ms. Smith");
        assertThat(teacher.occupiedTimeslots())
                .extracting(OccupiedTimeslot::timeslot)
                .containsExactly(new Timeslot(DayOfWeek.MONDAY, LocalTime.of(10, 0)));
    }

    private ScenarioViewModel scenarioWithCourses(String... subjects) {
        var scenario = new ScenarioViewModel();
        for (var subject : subjects) {
            var course = new CourseViewModel("Ms. Smith", subject);
            course.studentGroups().add(new StudentGroupViewModel("1A", 10));
            scenario.courses().add(course);
        }
        return scenario;
    }

    private List<String> courseSubjects(ScenarioViewModel scenario) {
        return scenario.courses().stream().map(CourseViewModel::subject).toList();
    }
}
