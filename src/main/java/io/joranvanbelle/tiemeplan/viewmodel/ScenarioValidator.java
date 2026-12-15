package io.joranvanbelle.tiemeplan.viewmodel;

import io.joranvanbelle.tiemeplan.service.CourseChainLengthService;
import io.joranvanbelle.tiemeplan.service.CourseChainLengthService.CourseChainLengthResult.ChainTooLong;
import io.joranvanbelle.tiemeplan.service.CourseCycleDetectionService;
import io.joranvanbelle.tiemeplan.service.LanguageService;
import io.joranvanbelle.tiemeplan.util.ApplicationLogger;
import io.joranvanbelle.tiemeplan.util.StringUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.beans.binding.StringBinding;

import static org.apache.commons.lang3.StringUtils.isBlank;

public final class ScenarioValidator {

    private static final ApplicationLogger LOGGER = ApplicationLogger.getLogger(ScenarioValidator.class);

    private final LanguageService languageService;

    public ScenarioValidator(LanguageService languageService) {
        this.languageService = languageService;
    }

    public List<ValidationIssue> validate(ScenarioViewModel scenario) {
        var issues = new ArrayList<ValidationIssue>();

        if (scenario.timeslots().isEmpty()) {
            issues.add(
                    error(ValidationArea.SETUP,
                            "scenario.no-timeslots",
                            languageService.text("validation.scenario.no-timeslots")));
        }
        if (scenario.classrooms().isEmpty()) {
            issues.add(error(ValidationArea.SETUP,
                    "scenario.no-classrooms",
                    languageService.text("validation.scenario.no-classrooms")));
        }
        if (scenario.courses().isEmpty()) {
            issues.add(error(ValidationArea.COURSES,
                    "scenario.no-courses",
                    languageService.text("validation.scenario.no-courses")));
        }

        validateClassrooms(scenario, issues);
        validateTimeslots(scenario, issues);
        validateStudentGroups(scenario, issues);
        validateNames(scenario.teachers(), "teacher.duplicate", "validation.duplicate.teacher", ValidationArea.SETUP,
                issues);
        validateNames(scenario.subjects(), "subject.duplicate", "validation.duplicate.subject", ValidationArea.SETUP,
                issues);
        validateCourses(scenario, issues);
        validateUnused(scenario, issues);

        return List.copyOf(issues);
    }

    private void validateClassrooms(ScenarioViewModel scenario, List<ValidationIssue> issues) {
        validateNames(scenario.classrooms().stream().map(ClassroomViewModel::getName).toList(),
                "classroom.duplicate", "validation.duplicate.classroom", ValidationArea.SETUP, issues);

        var definedTimeslots = new HashSet<>(scenario.toDomainTimeslots());

        for (var classroom : scenario.classrooms()) {
            if (isBlank(classroom.getName())) {
                issues.add(error(ValidationArea.SETUP,
                        "classroom.name-blank",
                        languageService.text("validation.classroom.name-blank")));
            }
            if (classroom.getCapacity() <= 0) {
                issues.add(error(ValidationArea.SETUP,
                        "classroom.capacity",
                        languageService.text("validation.classroom.capacity", StringUtil.label(classroom.getName()))));
            }
            if (!definedTimeslots.isEmpty()) {
                classroom.occupiedTimeslots().stream()
                        .filter(timeslot -> !definedTimeslots.contains(timeslot.toTimeslot()))
                        .forEach(timeslot -> issues.add(
                                error(ValidationArea.SETUP,
                                        "classroom.unknown-timeslot",
                                        languageService.text("validation.classroom.unknown-timeslot",
                                                StringUtil.label(classroom.getName()), timeslot.getDayOfWeek(),
                                                timeslot.getStartTime()))));
            }
        }
    }

    private void validateTimeslots(ScenarioViewModel scenario, List<ValidationIssue> issues) {
        var seen = new HashSet<String>();
        for (var timeslot : scenario.timeslots()) {
            if (timeslot.getDayOfWeek() == null || timeslot.getStartTime() == null) {
                issues.add(error(ValidationArea.SETUP, "timeslot.incomplete",
                        languageService.text("validation.timeslot.incomplete")));
                continue;
            }
            var key = timeslot.getDayOfWeek() + "-" + timeslot.getStartTime();
            if (!seen.add(key)) {
                issues.add(error(ValidationArea.SETUP, "timeslot.duplicate",
                        languageService.text("validation.timeslot.duplicate", timeslot.getDayOfWeek(),
                                timeslot.getStartTime())));
            }
        }
    }

    private void validateStudentGroups(ScenarioViewModel scenario, List<ValidationIssue> issues) {
        validateNames(scenario.studentGroups().stream().map(StudentGroupViewModel::name).toList(),
                "studentGroup.duplicate",
                "validation.duplicate.student-group", ValidationArea.SETUP, issues);

        for (var group : scenario.studentGroups()) {
            validateStudentGroup(group, "studentGroup", ValidationArea.SETUP, issues);
        }
    }

    private void validateStudentGroup(StudentGroupViewModel group, String codePrefix, ValidationArea area,
            List<ValidationIssue> issues) {
        if (isBlank(group.name())) {
            issues.add(error(area,
                    codePrefix + ".name-blank",
                    languageService.text("validation.student-group.name-blank")));
        }
        if (group.size() <= 0) {
            issues.add(error(area, codePrefix + ".size",
                    languageService.text("validation.student-group.size", StringUtil.label(group.name()))));
        }
    }

    private void validateCourses(ScenarioViewModel scenario, List<ValidationIssue> issues) {
        var hasAnyClassroom = !scenario.classrooms().isEmpty();
        var courseCycle = new ArrayList<String>();
        var courseChainsTooLong = new ArrayList<String>();

        for (var course : scenario.courses()) {
            if (isBlank(course.teacher())) {
                issues.add(error(ValidationArea.COURSES,
                        "course.teacher-blank",
                        languageService.text("validation.course.teacher-blank")));
            }
            if (isBlank(course.subject())) {
                issues.add(error(ValidationArea.COURSES, "course.subject-blank",
                        languageService.text("validation.course.subject-blank")));

            }
            if (course.studentGroups().isEmpty()) {
                issues.add(error(ValidationArea.COURSES,
                        "course.no-groups",
                        languageService.text("validation.course.no-groups", course.courseLabel())));
            }

            for (var group : course.studentGroups()) {
                validateStudentGroup(group, "course.group", ValidationArea.COURSES, issues);
            }

            if (hasAnyClassroom) {
                var fitsAnyClassroom = scenario.classrooms().stream()
                        .anyMatch(classroom -> classroom.getCapacity() >= course.participantCount());
                if (!fitsAnyClassroom) {
                    issues.add(error(ValidationArea.COURSES,
                            "course.no-classroom-capacity",
                            languageService.text("validation.course.no-classroom-capacity", course.courseLabel(),
                                    course.participantCount())));
                }
            }

            if (course.hasNextCourseId()) {
                if (course.id().equals(course.nextCourseId())) {
                    issues.add(error(ValidationArea.COURSES, "course.next-self",
                            languageService.text("validation.course.next-self", course.courseLabel())));
                }

                if (scenario.courses().stream().noneMatch(c -> c.id().equals(course.nextCourseId()))) {
                    issues.add(error(ValidationArea.COURSES,
                            "course.next-unknown",
                            languageService.text("validation.course.next-unknown", course.courseLabel(),
                                    course.nextCourseId())));
                }

                var coursesById = scenario.courses().stream()
                        .collect(Collectors.toMap(CourseViewModel::id, Function.identity()));

                if (CourseCycleDetectionService.containsCycle(coursesById,
                        course) instanceof CourseCycleDetectionService.CycleDetectionResult.CycleDetected(var affectedCourseLabel)) {
                    courseCycle.add(affectedCourseLabel);
                }

                if (CourseChainLengthService.validate(coursesById, course,
                        scenario.timeslots().size()) instanceof ChainTooLong(var courseLabel,var _,var _)) {
                    courseChainsTooLong.add(courseLabel);
                }
            }

        }

        if (!courseCycle.isEmpty()) {
            issues.add(error(ValidationArea.COURSES, "course.next-cycle",
                    languageService.text("validation.course.next-cycle", String.join(", ", courseCycle))));
        }

        if (!courseChainsTooLong.isEmpty()) {
            issues.add(error(ValidationArea.COURSES,
                    "course.next-longest-chain",
                    languageService.text("validation.course.next-longest-chain",
                            String.join(", ", courseChainsTooLong))));
        }
    }

    private void validateUnused(ScenarioViewModel scenario, List<ValidationIssue> issues) {
        if (scenario.courses().isEmpty()) {
            return;
        }

        var usedTeachers = normalizedSet(scenario.courses().stream().map(CourseViewModel::teacher).toList());
        var usedSubjects = normalizedSet(scenario.courses().stream().map(CourseViewModel::subject).toList());
        var usedStudentGroups = normalizedSet(scenario.courses().stream()
                .flatMap(course -> course.studentGroups().stream())
                .map(StudentGroupViewModel::name)
                .toList());

        reportUnused(scenario.teachers(), usedTeachers, "teacher.unused", "validation.teacher.unused", issues);
        reportUnused(scenario.subjects(), usedSubjects, "subject.unused", "validation.subject.unused", issues);
        reportUnused(scenario.studentGroups().stream().map(StudentGroupViewModel::name).toList(), usedStudentGroups,
                "studentGroup.unused", "validation.student-group.unused", issues);
    }

    private void reportUnused(List<String> names, Set<String> used, String code, String unusedMessageKey,
            List<ValidationIssue> issues) {
        names.stream()
                .filter(name -> !isBlank(name) && !used.contains(StringUtil.normalize(name)))
                .forEach(name -> issues.add(warning(ValidationArea.SETUP, code,
                        languageService.text(unusedMessageKey, name.trim()))));
    }

    private void validateNames(List<String> names, String duplicateCode, String duplicateMessageKey,
            ValidationArea area, List<ValidationIssue> issues) {
        var counts = new HashMap<String, Integer>();
        names.stream()
                .filter(name -> !isBlank(name))
                .map(StringUtil::normalize)
                .forEach(name -> counts.merge(name, 1, Integer::sum));
        counts.entrySet().stream()
                .filter(entry -> entry.getValue() > 1)
                .forEach(entry -> issues.add(
                        error(area,
                                duplicateCode,
                                languageService.text(duplicateMessageKey, entry.getKey()))));
    }

    private static Set<String> normalizedSet(List<String> values) {
        var result = new HashSet<String>();
        values.stream().filter(value -> !isBlank(value)).map(StringUtil::normalize).forEach(result::add);
        return result;
    }

    private static ValidationIssue error(ValidationArea area, String code, StringBinding message) {
        return new ValidationIssue(code, ValidationSeverity.ERROR, area, message);
    }

    private static ValidationIssue warning(ValidationArea area, String code, StringBinding message) {
        return new ValidationIssue(code, ValidationSeverity.WARNING, area, message);
    }
}
