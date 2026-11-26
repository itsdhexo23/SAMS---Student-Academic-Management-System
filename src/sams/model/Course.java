package sams.model;

/**
 * Represents an academic course offered to students.
 */
public class Course {
    private final String courseCode;
    private final String title;
    private final int credits;

    public Course(String courseCode, String title, int credits) {
        this.courseCode = courseCode;
        this.title = title;
        this.credits = credits;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getTitle() {
        return title;
    }

    public int getCredits() {
        return credits;
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%d credits)", courseCode, title, credits);
    }
}

