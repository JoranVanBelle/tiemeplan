package io.joranvanbelle.tiemeplan.viewmodel;

import javafx.beans.binding.StringBinding;

public record ValidationIssue(String code, ValidationSeverity severity, ValidationArea area, StringBinding message) {
}
