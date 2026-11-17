package io.joranvanbelle.tiemeplan.service;

import io.joranvanbelle.tiemeplan.viewmodel.CourseViewModel;

import java.util.Map;

public class CourseCycleDetectionService {

    public static CycleDetectionResult containsCycle(Map<String, CourseViewModel> courses,
            CourseViewModel currentCourse) {
        var fastNode = currentCourse;
        var slowNode = currentCourse;

        do {

            slowNode = nextNode(slowNode, courses);
            fastNode = nextNode(nextNode(fastNode, courses), courses);

            if (slowNode == null || fastNode == null) {
                break;
            }

            if (slowNode.equals(fastNode)) {
                return new CycleDetectionResult.CycleDetected(currentCourse.courseLabel());
            }

        } while (true);

        return new CycleDetectionResult.NoCycleDetected();
    }

    public sealed interface CycleDetectionResult permits CycleDetectionResult.CycleDetected, CycleDetectionResult.NoCycleDetected {

        record CycleDetected(String nodeInCycle) implements CycleDetectionResult {
        }

        record NoCycleDetected() implements CycleDetectionResult {
        }

    }

    private static CourseViewModel nextNode(CourseViewModel node, Map<String, CourseViewModel> coursesById) {

        if (node == null || node.nextCourseId() == null || node.id().equals(node.nextCourseId())) {
            return null;
        }

        return coursesById.get(node.nextCourseId());
    }
}
