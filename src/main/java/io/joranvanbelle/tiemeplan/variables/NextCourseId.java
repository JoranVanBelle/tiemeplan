package io.joranvanbelle.tiemeplan.variables;

import java.util.Objects;
import java.util.Optional;
import java.util.StringJoiner;

public class NextCourseId {
    private String value;

    private NextCourseId() {
        this(null);
    }

    public NextCourseId(String value) {
        this.value = value;
    }

    public static NextCourseId none() {
        return new NextCourseId();
    }

    public void value(String value) {
        this.value = value;
    }

    public Optional<String> value() {
        return Optional.ofNullable(value);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof NextCourseId that))
            return false;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public String toString() {
        return new StringJoiner(", ", NextCourseId.class.getSimpleName() + "[", "]")
                .add("value='" + value + "'")
                .toString();
    }
}
