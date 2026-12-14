package io.joranvanbelle.tiemeplan.service;

import io.joranvanbelle.tiemeplan.backtrack.BacktrackResult;
import io.joranvanbelle.tiemeplan.backtrack.Solver;
import io.joranvanbelle.tiemeplan.util.CancellationToken;
import io.joranvanbelle.tiemeplan.variables.Blockable;
import io.joranvanbelle.tiemeplan.variables.Classroom;
import io.joranvanbelle.tiemeplan.variables.Course;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.concurrent.Service;
import javafx.concurrent.Task;

public class SolverService extends Service<BacktrackResult> {

    private List<Classroom> classrooms;
    private List<Timeslot> timeslots;
    private List<Course> courses;
    private CancellationToken cancellationToken;

    public void setClassrooms(List<Classroom> classrooms) {
        this.classrooms = classrooms;
    }

    public void setTimeslots(List<Timeslot> timeslots) {
        this.timeslots = timeslots;
    }

    public void setCourses(List<Course> courses) {
        this.courses = courses;
    }

    public void reset(List<Classroom> classrooms, List<Timeslot> timeslots, List<Course> courses) {
        setClassrooms(classrooms);
        setTimeslots(timeslots);
        setCourses(courses);
    }

    public void requestCancel() {
        if (cancellationToken != null) {
            cancellationToken.cancel();
        }
        cancel();
    }

    @Override
    protected Task<BacktrackResult> createTask() {
        var solverClassrooms = classrooms == null ? List.<Classroom>of() : orderBySize(classrooms);
        var solverTimeslots = timeslots == null ? List.<Timeslot>of() : prepareTimeslots(timeslots);

        var solverCourses = courses == null ? List.<Course>of() : prepareCourses(courses);
        cancellationToken = new CancellationToken();

        return new Task<>() {
            @Override
            protected BacktrackResult call() {
                try {
                    return new Solver(solverClassrooms, solverTimeslots)
                            .solve(solverCourses, cancellationToken);
                } catch (CancellationToken.CancellationException e) {
                    return new BacktrackResult.Cancelled(
                            io.joranvanbelle.tiemeplan.backtrack.ClassSchedule.empty());
                }
            }
        };
    }

    private List<Timeslot> prepareTimeslots(List<Timeslot> timeslots) {
        return timeslots.stream()
                .sorted(Comparator.comparing(Timeslot::dayOfWeek)
                        .thenComparing(Timeslot::startTime))
                .toList();
    }

    private List<Course> prepareCourses(List<Course> courses) {
        var coursesById = courses.stream()
                .collect(Collectors.toMap(Course::id, Function.identity()));
        var sortedCourses = new LinkedHashSet<Course>();

        for (var course : courses) {
            if (!course.hasNextCourseId()) {
                continue;
            }

            var current = course;

            while (current != null && sortedCourses.add(current)) {
                var nextCourseId = current.nextCourseId().value().orElse(null);
                current = nextCourseId == null ? null : coursesById.get(nextCourseId);
            }
        }

        sortedCourses.addAll(courses);

        return List.copyOf(sortedCourses);
    }

    private <T extends Blockable> List<T> orderBySize(List<T> list) {
        return list.stream()
                .sorted(Comparator.comparingInt((Blockable b) -> b.occupiedTimeslots().size()).reversed())
                .toList();
    }
}
