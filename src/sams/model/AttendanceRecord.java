package sams.model;

/**
 * Stores a single attendance entry for a student in a course on a given date.
 */
public class AttendanceRecord {
    private final String studentId;
    private final String courseCode;
    private final String date;
    private final boolean present;

    public AttendanceRecord(String studentId, String courseCode, String date, boolean present) {
        this.studentId = studentId;
        this.courseCode = courseCode;
        this.date = date;
        this.present = present;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getDate() {
        return date;
    }

    public boolean isPresent() {
        return present;
    }

    @Override
    public String toString() {
        String status = present ? "Present" : "Absent";
        return String.format("%s | Student: %s | Course: %s | %s", date, studentId, courseCode, status);
    }
}

