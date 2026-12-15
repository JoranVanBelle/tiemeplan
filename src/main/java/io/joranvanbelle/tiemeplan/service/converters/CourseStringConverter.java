package io.joranvanbelle.tiemeplan.service.converters;

import io.joranvanbelle.tiemeplan.viewmodel.CourseViewModel;

import javafx.util.StringConverter;

public class CourseStringConverter extends StringConverter<CourseViewModel> {
    @Override
    public String toString(CourseViewModel course) {
        return course == null ? "" : course.courseLabel();
    }

    @Override
    public CourseViewModel fromString(String value) {
        return null;
    }
}
