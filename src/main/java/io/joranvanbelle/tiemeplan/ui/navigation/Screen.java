package io.joranvanbelle.tiemeplan.ui.navigation;

public enum Screen {
    SETUP("navbar.setup"),
    COURSES("navbar.courses"),
    CONSTRAINTS("navbar.constraints"),
    TIMETABLE("navbar.timetable"),
    SCENARIO("navbar.scenario"),
    ABOUT("navbar.about");

    private final String title;

    Screen(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
