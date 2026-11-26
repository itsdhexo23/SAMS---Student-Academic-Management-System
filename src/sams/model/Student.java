package sams.model;

/**
 * Represents a student enrolled in the institution.
 */
public class Student {
    private final String studentId;
    private final String name;
    private final String program;

    public Student(String studentId, String name, String program) {
        this.studentId = studentId;
        this.name = name;
        this.program = program;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getName() {
        return name;
    }

    public String getProgram() {
        return program;
    }

    @Override
    public String toString() {
        return String.format("%s | %s (%s)", studentId, name, program);
    }
}

