package sams.model;

/**
 * Stores the marks scored by a student in an examination.
 */
public class ExamResult {
    private final String examId;
    private final String studentId;
    private final double marksObtained;

    public ExamResult(String examId, String studentId, double marksObtained) {
        this.examId = examId;
        this.studentId = studentId;
        this.marksObtained = marksObtained;
    }

    public String getExamId() {
        return examId;
    }

    public String getStudentId() {
        return studentId;
    }

    public double getMarksObtained() {
        return marksObtained;
    }

    @Override
    public String toString() {
        return String.format("Exam: %s | Student: %s | Marks: %.1f", examId, studentId, marksObtained);
    }
}

