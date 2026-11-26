package sams.model;

/**
 * Links a student to a course they are enrolled in.
 */
public class Enrollment {
    private final String studentId;
    private final String courseCode;

    public Enrollment(String studentId, String courseCode) {
        this.studentId = studentId;
        this.courseCode = courseCode;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    @Override
    public String toString() {
        return String.format("Student %s -> Course %s", studentId, courseCode);
    }
}

