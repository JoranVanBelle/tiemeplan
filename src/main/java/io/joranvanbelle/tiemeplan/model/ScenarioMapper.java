package io.joranvanbelle.tiemeplan.model;

import io.joranvanbelle.tiemeplan.variables.Classroom;
import io.joranvanbelle.tiemeplan.variables.Course;
import io.joranvanbelle.tiemeplan.variables.NextCourseId;
import io.joranvanbelle.tiemeplan.variables.OccupiedTimeslot;
import io.joranvanbelle.tiemeplan.variables.StudentGroup;
import io.joranvanbelle.tiemeplan.variables.Subject;
import io.joranvanbelle.tiemeplan.variables.Teacher;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.util.List;

public final class ScenarioMapper {

    private ScenarioMapper() {
    }

    public static Classroom toDomain(ClassroomDto dto) {
        return new Classroom(dto.name(), dto.capacity(),
                dto.occupiedTimeslots().stream()
                        .map(ScenarioMapper::toDomain)
                        .toList());
    }

    public static ClassroomDto toDto(Classroom classroom) {
        return new ClassroomDto(classroom.name(), classroom.capacity(),
                classroom.occupiedTimeslots().stream()
                        .map(ScenarioMapper::toDto)
                        .toList());
    }

    public static Course toDomain(CourseDto dto) {
        return new Course(dto.id(), toDomain(dto.teacher()), toDomain(dto.subject()),
                dto.studentGroups().stream().map(ScenarioMapper::toDomain).toList(),
                new NextCourseId(dto.nextCourseId()));
    }

    public static CourseDto toDto(Course course) {
        return new CourseDto(course.id(), toDto(course.teacher()), toDto(course.subject()),
                course.studentGroups().stream().map(ScenarioMapper::toDto).toList(),
                course.nextCourseId().value().orElse(null));
    }

    public static Timeslot toDomain(TimeslotDto dto) {
        return new Timeslot(dto.dayOfWeek(), dto.startTime());
    }

    public static TimeslotDto toDto(Timeslot timeslot) {
        return new TimeslotDto(timeslot.dayOfWeek(), timeslot.startTime());
    }

    public static OccupiedTimeslot toDomain(OccupiedTimeslotDto dto) {
        return new OccupiedTimeslot(toDomain(dto.timeslot()), dto.penalty());
    }

    public static OccupiedTimeslotDto toDto(OccupiedTimeslot occupiedTimeslot) {
        return new OccupiedTimeslotDto(toDto(occupiedTimeslot.timeslot()), occupiedTimeslot.penalty());
    }

    public static Teacher toDomain(TeacherDto dto) {
        return new Teacher(dto.name(), dto.occupiedTimeslots().stream()
                .map(ScenarioMapper::toDomain)
                .toList());
    }

    public static TeacherDto toDto(Teacher teacher) {
        return new TeacherDto(teacher.value(), teacher.occupiedTimeslots().stream()
                .map(ScenarioMapper::toDto)
                .toList());
    }

    public static Subject toDomain(SubjectDto dto) {
        return new Subject(dto.value());
    }

    public static SubjectDto toDto(Subject subject) {
        return new SubjectDto(subject.value());
    }

    public static StudentGroup toDomain(StudentGroupDto dto) {
        return new StudentGroup(dto.name(), dto.size());
    }

    public static StudentGroupDto toDto(StudentGroup studentGroup) {
        return new StudentGroupDto(studentGroup.value(), studentGroup.size());
    }

    public static List<Course> toDomainCourses(List<CourseDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }

    public static List<Classroom> toDomainClassrooms(List<ClassroomDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }

    public static List<Timeslot> toDomainTimeslots(List<TimeslotDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }

    public static List<Teacher> toDomainTeachers(List<TeacherDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }

    public static List<Subject> toDomainSubjects(List<SubjectDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }

    public static List<StudentGroup> toDomainStudentGroups(List<StudentGroupDto> dtos) {
        return dtos.stream().map(ScenarioMapper::toDomain).toList();
    }
}
