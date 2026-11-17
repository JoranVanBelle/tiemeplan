package io.joranvanbelle.tiemeplan.service;

import io.joranvanbelle.tiemeplan.viewmodel.CourseViewModel;

import java.util.Map;

public class CourseChainLengthService {

    public static CourseChainLengthResult validate(Map<String, CourseViewModel> courses, CourseViewModel currentCourse,
            int numberOfTimeslots) {
        var node = CourseNode.of(currentCourse);

        do {
            node = nextNode(node, courses);

            if (node == null) {
                break;
            }

            if (node.invalidCourseLength(numberOfTimeslots)) {
                return CourseChainLengthResult.ChainTooLong.newBuilder()
                        .courseLabel(currentCourse.courseLabel())
                        .chainLength(node.courseLength())
                        .numberOfTimeslots(numberOfTimeslots)
                        .build();
            }

        } while (true);

        return new CourseChainLengthResult.ValidChainLength();
    }

    public sealed interface CourseChainLengthResult permits CourseChainLengthResult.ChainTooLong, CourseChainLengthResult.ValidChainLength {

        record ChainTooLong(String courseLabel, int chainLength,
                int numberOfTimeslots) implements CourseChainLengthResult {

            private static Builder newBuilder() {
                return new Builder();
            }

            static class Builder {
                private String courseLabel;
                private int chainLength;
                private int numberOfTimeslots;

                public Builder courseLabel(String courseLabel) {
                    this.courseLabel = courseLabel;
                    return this;
                }

                public Builder chainLength(int chainLength) {
                    this.chainLength = chainLength;
                    return this;
                }

                public Builder numberOfTimeslots(int numberOfTimeslots) {
                    this.numberOfTimeslots = numberOfTimeslots;
                    return this;
                }

                public ChainTooLong build() {
                    return new ChainTooLong(courseLabel, chainLength, numberOfTimeslots);
                }
            }

        }

        record ValidChainLength() implements CourseChainLengthResult {
        }
    }

    private static CourseNode nextNode(CourseNode node, Map<String, CourseViewModel> coursesById) {

        if (node == null ||
                node.nextCourseId() == null ||
                node.model.id().equals(node.nextCourseId()) ||
                !coursesById.containsKey(node.nextCourseId())) {
            return null;
        }

        return node.next(coursesById.get(node.nextCourseId()));
    }

    private record CourseNode(CourseViewModel model, int courseLength) {

        public static CourseNode of(CourseViewModel model) {
            return new CourseNode(model, 1);
        }

        public CourseNode next(CourseViewModel model) {
            return new CourseNode(model, courseLength + 1);
        }

        public String nextCourseId() {
            return model.nextCourseId();
        }

        public boolean invalidCourseLength(int numberOfTimeslots) {
            return courseLength > numberOfTimeslots;
        }
    }
}
