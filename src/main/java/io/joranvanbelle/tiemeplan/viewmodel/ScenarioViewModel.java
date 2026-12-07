package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.model.ScenarioDto;
import io.joranvanbelle.tiemeplan.model.ScenarioMapper;
import io.joranvanbelle.tiemeplan.model.SubjectDto;
import io.joranvanbelle.tiemeplan.model.TeacherDto;
import io.joranvanbelle.tiemeplan.util.ApplicationLogger;
import io.joranvanbelle.tiemeplan.variables.Classroom;
import io.joranvanbelle.tiemeplan.variables.Course;
import io.joranvanbelle.tiemeplan.variables.StudentGroup;
import io.joranvanbelle.tiemeplan.variables.Subject;
import io.joranvanbelle.tiemeplan.variables.Teacher;
import io.joranvanbelle.tiemeplan.variables.Timeslot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.beans.Observable;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;

public class ScenarioViewModel {

    private static final ApplicationLogger LOGGER = ApplicationLogger.getLogger(ScenarioViewModel.class);

    private final ObservableList<ClassroomViewModel> classrooms = FXCollections.observableArrayList(
            classroom -> new Observable[] { classroom.nameProperty(), classroom.capacityProperty(),
                    classroom.occupiedTimeslots() });
    private final ObservableList<TimeslotViewModel> timeslots = FXCollections.observableArrayList(
            timeslot -> new Observable[] { timeslot.dayOfWeekProperty(), timeslot.startTimeProperty() });
    private final ObservableList<CourseViewModel> courses = FXCollections.observableArrayList(
            course -> new Observable[] { course.teacherProperty(), course.subjectProperty(), course.studentGroups() });
    private final ObservableList<String> teachers = FXCollections.observableArrayList();
    private final Map<String, TeacherViewModel> teacherDetails = new HashMap<>();
    private final ObservableList<String> subjects = FXCollections.observableArrayList();
    private final ObservableList<StudentGroupViewModel> studentGroups = FXCollections.observableArrayList(
            group -> new Observable[] { group.nameProperty(), group.sizeProperty() });

    private int schemaVersion = ScenarioDto.CURRENT_SCHEMA_VERSION;

    public ScenarioViewModel() {
        teachers.addListener(this::syncTeacherDetails);
    }

    public ObservableList<ClassroomViewModel> classrooms() {
        return classrooms;
    }

    public ObservableList<TimeslotViewModel> timeslots() {
        return timeslots;
    }

    public ObservableList<CourseViewModel> courses() {
        return courses;
    }

    public void removeCourse(CourseViewModel model) {
        courses.remove(model);
        courses.forEach(course -> {
            if (model.id().equals(course.nextCourseId())) {
                LOGGER.debug(
                        "Removing link between removed course %s and course %s".formatted(model.id(), course.id()));
                course.nextCourseId(null);
            }
        });
    }

    public ObservableList<String> teachers() {
        return teachers;
    }

    public Optional<TeacherViewModel> teacher(String name) {
        return Optional.ofNullable(name).map(teacherDetails::get);
    }

    private TeacherViewModel teacherDetailsOf(String name) {
        return teacherDetails.computeIfAbsent(name, TeacherViewModel::new);
    }

    private void syncTeacherDetails(ListChangeListener.Change<? extends String> change) {
        while (change.next()) {
            if (change.wasReplaced() && change.getRemovedSize() == change.getAddedSize()) {
                for (int i = 0; i < change.getAddedSize(); i++) {
                    renameTeacher(change.getRemoved().get(i), change.getAddedSubList().get(i));
                }
                continue;
            }
            change.getRemoved().stream()
                    .filter(name -> !teachers.contains(name))
                    .forEach(teacherDetails::remove);
            change.getAddedSubList().forEach(this::teacherDetailsOf);
        }
    }

    private void renameTeacher(String oldName, String newName) {
        if (oldName.equals(newName)) {
            return;
        }
        var details = teachers.contains(oldName) ? null : teacherDetails.remove(oldName);
        if (details != null && !teacherDetails.containsKey(newName)) {
            details.setName(newName);
            teacherDetails.put(newName, details);
        } else {
            teacherDetailsOf(newName);
        }
    }

    public ObservableList<String> subjects() {
        return subjects;
    }

    public ObservableList<StudentGroupViewModel> studentGroups() {
        return studentGroups;
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public void moveCourse(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= courses.size() || toIndex < 0 || toIndex >= courses.size()) {
            throw new IndexOutOfBoundsException(
                    "Cannot move course from %d to %d (size %d)".formatted(fromIndex, toIndex, courses.size()));
        }
        if (fromIndex != toIndex) {
            var course = courses.remove(fromIndex);
            courses.add(toIndex, course);
        }
    }

    public void moveCourseUp(int index) {
        if (index > 0) {
            moveCourse(index, index - 1);
        }
    }

    public void moveCourseDown(int index) {
        if (index < courses.size() - 1) {
            moveCourse(index, index + 1);
        }
    }

    public ScenarioDto toDto() {
        return new ScenarioDto(schemaVersion,
                io.joranvanbelle.tiemeplan.util.AppInfo.getVersion(),
                courses.stream().map(c -> ScenarioMapper.toDto(c.toDomain())).toList(),
                classrooms.stream().map(c -> ScenarioMapper.toDto(c.toDomain())).toList(),
                timeslots.stream().map(t -> ScenarioMapper.toDto(t.toDomain())).toList(),
                teachers.stream().map(t -> teacherDetailsOf(t).toDto()).toList(),
                subjects.stream().map(s -> ScenarioMapper.toDto(new Subject(s))).toList(),
                studentGroups.stream().map(g -> ScenarioMapper.toDto(g.toDomain())).toList());
    }

    public void loadFrom(ScenarioDto dto) {
        schemaVersion = dto.schemaVersion();
        teachers.setAll(dto.teachers().stream().map(TeacherDto::name).toList());
        teacherDetails.clear();
        dto.teachers().forEach(teacher -> teacherDetails.put(teacher.name(), TeacherViewModel.of(teacher)));
        subjects.setAll(dto.subjects().stream().map(SubjectDto::value).toList());
        studentGroups.setAll(dto.studentGroups().stream().map(StudentGroupViewModel::of).toList());
        timeslots.setAll(dto.timeslots().stream().map(TimeslotViewModel::of).toList());
        classrooms.setAll(dto.classrooms().stream().map(ClassroomViewModel::of).toList());
        courses.setAll(dto.courses().stream().map(CourseViewModel::of).toList());
    }

    public List<Course> toDomainCourses() {
        return courses.stream()
                .map(CourseViewModel::toDomain)
                .map(this::withTeacherDetails)
                .toList();
    }

    private Course withTeacherDetails(Course course) {
        return teacher(course.teacher().value())
                .map(TeacherViewModel::toDomain)
                .map(teacher -> new Course(course.id(), teacher, course.subject(), course.studentGroups(),
                        course.nextCourseId()))
                .orElse(course);
    }

    public List<Classroom> toDomainClassrooms() {
        return classrooms.stream().map(ClassroomViewModel::toDomain).toList();
    }

    public List<Timeslot> toDomainTimeslots() {
        return timeslots.stream().map(TimeslotViewModel::toDomain).toList();
    }

    public List<Teacher> toDomainTeachers() {
        return teachers.stream().map(t -> teacherDetailsOf(t).toDomain()).toList();
    }

    public List<Subject> toDomainSubjects() {
        return subjects.stream().map(Subject::new).toList();
    }

    public List<StudentGroup> toDomainStudentGroups() {
        return studentGroups.stream().map(StudentGroupViewModel::toDomain).toList();
    }
}
