package sams.model;

/**
 * Represents an examination conducted for a specific course.
 */
public class Examination {
    private final String examId;
    private final String courseCode;
    private final String title;
    private final double maxMarks;

    public Examination(String examId, String courseCode, String title, double maxMarks) {
        this.examId = examId;
        this.courseCode = courseCode;
        this.title = title;
        this.maxMarks = maxMarks;
    }

    public String getExamId() {
        return examId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getTitle() {
        return title;
    }

    public double getMaxMarks() {
        return maxMarks;
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s) | Max Marks: %.1f", examId, title, courseCode, maxMarks);
    }
}

