package io.joranvanbelle.tiemeplan.backtrack;

import io.joranvanbelle.tiemeplan.variables.Classroom;
import io.joranvanbelle.tiemeplan.variables.Course;
import io.joranvanbelle.tiemeplan.variables.StudentGroup;
import io.joranvanbelle.tiemeplan.variables.Teacher;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ClassSchedule {

    private final List<ScheduledCourse> assignedCourses;
    private final Map<String, ScheduledCourse> assignedCoursesById;
    private final Map<String, List<ScheduledCourse>> assignedCoursesByNextCourseId;
    private final List<Timeslot> timeslots;

    private final Map<Classroom, List<Timeslot>> assignedClassRooms;
    private final Map<Teacher, List<Timeslot>> assignedTeachers;
    private final Map<StudentGroup, List<Timeslot>> assignedStudentGroups;

    private ClassSchedule() {
        this.assignedCourses = new ArrayList<>();
        this.assignedCoursesById = new HashMap<>();
        this.assignedCoursesByNextCourseId = new HashMap<>();
        this.timeslots = new ArrayList<>();
        this.assignedClassRooms = new HashMap<>();
        this.assignedTeachers = new HashMap<>();
        this.assignedStudentGroups = new HashMap<>();
    }

    public static ClassSchedule empty() {
        return new ClassSchedule();
    }

    public ClassSchedule addUnavailability(List<Classroom> classrooms) {
        classrooms.forEach(unavailableClassroom -> this.assignedClassRooms
                .computeIfAbsent(unavailableClassroom, _ -> new ArrayList<>())
                .addAll(unavailableClassroom.occupiedTimeslots()));

        return this;
    }

    public ClassSchedule withTimeslots(List<Timeslot> timeslots) {
        this.timeslots.addAll(timeslots);
        return this;
    }

    public boolean isValid(Classroom classroom, Timeslot timeslot, Course course) {
        if (isRoomOccupied(classroom, timeslot) || !classroom.canHoldStudentGroup(course.numberOfParticipant())) {
            return false;
        }
        if (isTeacherOccupied(timeslot, course)) {
            return false;
        }
        if (isStudentGroupOccupied(timeslot, course)) {
            return false;
        }

        return respectsFollowUpConstraints(timeslot, course);
    }

    private boolean respectsFollowUpConstraints(Timeslot timeslot, Course course) {
        var nextCourseId = nextCourseIdOf(course);
        if (nextCourseId.isPresent()) {
            var successor = assignedCoursesById.get(nextCourseId.get());
            if (successor != null) {
                if (!successor.timeslot().equals(timeslotAfter(timeslot).orElse(null))) {
                    return false;
                }
            } else if (timeslotAfter(timeslot).isEmpty()) {
                return false;
            }
        }

        var predecessors = assignedCoursesByNextCourseId.getOrDefault(course.id(), Collections.emptyList());
        return predecessors.stream()
                .allMatch(predecessor -> timeslotAfter(predecessor.timeslot())
                        .map(timeslot::equals)
                        .orElse(false));
    }

    private Optional<Timeslot> timeslotAfter(Timeslot timeslot) {
        return timeslots.stream()
                .filter(candidate -> candidate.dayOfWeek() == timeslot.dayOfWeek())
                .filter(candidate -> candidate.startTime().isAfter(timeslot.startTime()))
                .min(Comparator.comparing(Timeslot::startTime));
    }

    private static Optional<String> nextCourseIdOf(Course course) {
        return course.nextCourseId() == null ? Optional.empty() : course.nextCourseId().value();
    }

    private boolean isRoomOccupied(Classroom classroom, Timeslot timeslot) {
        return this.assignedClassRooms.getOrDefault(classroom, Collections.emptyList()).contains(timeslot);
    }

    private boolean isTeacherOccupied(Timeslot timeslot, Course course) {
        return this.assignedTeachers.getOrDefault(course.teacher(), Collections.emptyList()).contains(timeslot);
    }

    private boolean isStudentGroupOccupied(Timeslot timeslot, Course course) {
        return course.studentGroups().stream()
                .anyMatch(studentGroup -> this.assignedStudentGroups.getOrDefault(studentGroup, Collections.emptyList())
                        .contains(timeslot));
    }

    public ClassSchedule assign(Classroom classroom, Timeslot timeslot, Course course) {
        var scheduledCourse = new ScheduledCourse(classroom, timeslot, course);

        this.assignedCourses.add(scheduledCourse);
        this.assignedCoursesById.put(course.id(), scheduledCourse);
        nextCourseIdOf(course).ifPresent(nextCourseId -> this.assignedCoursesByNextCourseId
                .computeIfAbsent(nextCourseId, _ -> new ArrayList<>()).add(scheduledCourse));

        this.assignedClassRooms.computeIfAbsent(classroom, _ -> new ArrayList<>()).add(timeslot);
        this.assignedTeachers.computeIfAbsent(course.teacher(), _ -> new ArrayList<>()).add(timeslot);
        course.studentGroups().forEach(studentGroup -> this.assignedStudentGroups
                .computeIfAbsent(studentGroup, _ -> new ArrayList<>()).add(timeslot));

        return this;
    }

    public ClassSchedule unassign(Classroom classroom, Timeslot timeslot, Course course) {
        var scheduledCourse = assignedCourses.removeLast();

        this.assignedCoursesById.remove(course.id());
        nextCourseIdOf(course).ifPresent(nextCourseId -> {
            var predecessors = this.assignedCoursesByNextCourseId.get(nextCourseId);
            predecessors.remove(scheduledCourse);
            if (predecessors.isEmpty()) {
                this.assignedCoursesByNextCourseId.remove(nextCourseId);
            }
        });

        this.assignedClassRooms.get(classroom).remove(timeslot);
        this.assignedTeachers.get(course.teacher()).remove(timeslot);
        course.studentGroups().forEach(studentGroup -> this.assignedStudentGroups.get(studentGroup).remove(timeslot));

        return this;
    }

    public List<ScheduledCourse> assignedCourses() {
        return assignedCourses;
    }
}
