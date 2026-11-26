package sams.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import sams.db.DatabaseManager;
import sams.exception.SamsException;
import sams.model.AttendanceRecord;
import sams.model.Course;
import sams.model.Enrollment;
import sams.model.Examination;
import sams.model.Student;

/**
 * Persists academic records in MySQL via JDBC and enforces validation rules for SAMS.
 */
public class AcademicService {
    private final DatabaseManager dbManager;

    public AcademicService() throws SamsException {
        this(new DatabaseManager());
    }

    public AcademicService(DatabaseManager dbManager) throws SamsException {
        this.dbManager = dbManager;
        this.dbManager.initializeSchema();
        seedSampleDataIfEmpty();
    }

    public String getDatabaseName() {
        return dbManager.getDatabaseName();
    }

    public void addStudent(String studentId, String name, String program) throws SamsException {
        String id = normalizeId(studentId, "Student ID");
        String cleanName = requireText(name, "Student name");
        String cleanProgram = requireText(program, "Program");

        String sql = "INSERT INTO students (student_id, name, program) VALUES (?, ?, ?)";
        try (Connection conn = dbManager.getConnection()) {
            if (exists(conn, "SELECT 1 FROM students WHERE student_id = ?", id)) {
                throw new SamsException("A student with ID '" + id + "' already exists.");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, cleanName);
                ps.setString(3, cleanProgram);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("A student with ID '" + id + "' already exists.");
        } catch (SQLException e) {
            throw new SamsException("Database error while adding student: " + e.getMessage());
        }
    }

    public List<Student> getAllStudents() throws SamsException {
        String sql = "SELECT student_id, name, program FROM students ORDER BY student_id";
        List<Student> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Student(
                        rs.getString("student_id"),
                        rs.getString("name"),
                        rs.getString("program")));
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching students: " + e.getMessage());
        }
    }

    public void addCourse(String courseCode, String title, int credits) throws SamsException {
        String code = normalizeId(courseCode, "Course code");
        String cleanTitle = requireText(title, "Course title");
        if (credits <= 0) {
            throw new SamsException("Course credits must be greater than zero.");
        }

        String sql = "INSERT INTO courses (course_code, title, credits) VALUES (?, ?, ?)";
        try (Connection conn = dbManager.getConnection()) {
            if (exists(conn, "SELECT 1 FROM courses WHERE course_code = ?", code)) {
                throw new SamsException("A course with code '" + code + "' already exists.");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, code);
                ps.setString(2, cleanTitle);
                ps.setInt(3, credits);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("A course with code '" + code + "' already exists.");
        } catch (SQLException e) {
            throw new SamsException("Database error while adding course: " + e.getMessage());
        }
    }

    public List<Course> getAllCourses() throws SamsException {
        String sql = "SELECT course_code, title, credits FROM courses ORDER BY course_code";
        List<Course> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Course(
                        rs.getString("course_code"),
                        rs.getString("title"),
                        rs.getInt("credits")));
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching courses: " + e.getMessage());
        }
    }

    public void enrollStudent(String studentId, String courseCode) throws SamsException {
        try (Connection conn = dbManager.getConnection()) {
            Student student = requireStudent(conn, studentId);
            Course course = requireCourse(conn, courseCode);

            if (isEnrolled(conn, student.getStudentId(), course.getCourseCode())) {
                throw new SamsException("Student '" + student.getStudentId()
                        + "' is already enrolled in course '" + course.getCourseCode() + "'.");
            }
            String sql = "INSERT INTO enrollments (student_id, course_code) VALUES (?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getStudentId());
                ps.setString(2, course.getCourseCode());
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("Student is already enrolled in that course.");
        } catch (SQLException e) {
            throw new SamsException("Database error while enrolling student: " + e.getMessage());
        }
    }

    public List<Enrollment> getAllEnrollments() throws SamsException {
        String sql = "SELECT student_id, course_code FROM enrollments ORDER BY student_id, course_code";
        List<Enrollment> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Enrollment(
                        rs.getString("student_id"),
                        rs.getString("course_code")));
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching enrollments: " + e.getMessage());
        }
    }

    public void recordAttendance(String studentId, String courseCode, String date, boolean present)
            throws SamsException {
        String cleanDate = requireText(date, "Date");

        try (Connection conn = dbManager.getConnection()) {
            Student student = requireStudent(conn, studentId);
            Course course = requireCourse(conn, courseCode);

            if (!isEnrolled(conn, student.getStudentId(), course.getCourseCode())) {
                throw new SamsException("Student '" + student.getStudentId()
                        + "' is not enrolled in course '" + course.getCourseCode() + "'.");
            }
            if (exists(conn,
                    "SELECT 1 FROM attendance_records WHERE student_id = ? AND course_code = ? AND attendance_date = ?",
                    student.getStudentId(), course.getCourseCode(), cleanDate)) {
                throw new SamsException("Attendance is already recorded for student '"
                        + student.getStudentId() + "' in '" + course.getCourseCode()
                        + "' on " + cleanDate + ".");
            }

            String sql = "INSERT INTO attendance_records (student_id, course_code, attendance_date, present) "
                    + "VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getStudentId());
                ps.setString(2, course.getCourseCode());
                ps.setString(3, cleanDate);
                ps.setBoolean(4, present);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("Attendance is already recorded for that student, course, and date.");
        } catch (SQLException e) {
            throw new SamsException("Database error while recording attendance: " + e.getMessage());
        }
    }

    public List<AttendanceRecord> getAttendanceForStudent(String studentId) throws SamsException {
        try (Connection conn = dbManager.getConnection()) {
            Student student = requireStudent(conn, studentId);
            String sql = "SELECT student_id, course_code, attendance_date, present "
                    + "FROM attendance_records WHERE student_id = ? ORDER BY attendance_date, course_code";
            List<AttendanceRecord> result = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, student.getStudentId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(mapAttendanceRecord(rs));
                    }
                }
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching student attendance: " + e.getMessage());
        }
    }

    public List<AttendanceRecord> getAllAttendanceRecords() throws SamsException {
        String sql = "SELECT student_id, course_code, attendance_date, present "
                + "FROM attendance_records ORDER BY attendance_date, student_id, course_code";
        List<AttendanceRecord> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(mapAttendanceRecord(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching attendance records: " + e.getMessage());
        }
    }

    public void addExamination(String examId, String courseCode, String title, double maxMarks)
            throws SamsException {
        String id = normalizeId(examId, "Exam ID");
        String cleanTitle = requireText(title, "Exam title");
        if (maxMarks <= 0) {
            throw new SamsException("Maximum marks must be greater than zero.");
        }

        try (Connection conn = dbManager.getConnection()) {
            Course course = requireCourse(conn, courseCode);
            if (exists(conn, "SELECT 1 FROM examinations WHERE exam_id = ?", id)) {
                throw new SamsException("An examination with ID '" + id + "' already exists.");
            }
            String sql = "INSERT INTO examinations (exam_id, course_code, title, max_marks) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                ps.setString(2, course.getCourseCode());
                ps.setString(3, cleanTitle);
                ps.setDouble(4, maxMarks);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("An examination with ID '" + id + "' already exists.");
        } catch (SQLException e) {
            throw new SamsException("Database error while adding examination: " + e.getMessage());
        }
    }

    public List<Examination> getAllExaminations() throws SamsException {
        String sql = "SELECT exam_id, course_code, title, max_marks FROM examinations ORDER BY exam_id";
        List<Examination> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Examination(
                        rs.getString("exam_id"),
                        rs.getString("course_code"),
                        rs.getString("title"),
                        rs.getDouble("max_marks")));
            }
            return result;
        } catch (SQLException e) {
            throw new SamsException("Database error while fetching examinations: " + e.getMessage());
        }
    }

    public void recordExamResult(String examId, String studentId, double marksObtained)
            throws SamsException {
        try (Connection conn = dbManager.getConnection()) {
            Examination exam = requireExamination(conn, examId);
            Student student = requireStudent(conn, studentId);

            if (!isEnrolled(conn, student.getStudentId(), exam.getCourseCode())) {
                throw new SamsException("Student '" + student.getStudentId()
                        + "' is not enrolled in course '" + exam.getCourseCode() + "'.");
            }
            if (marksObtained < 0 || marksObtained > exam.getMaxMarks()) {
                throw new SamsException("Marks must be between 0 and " + exam.getMaxMarks() + ".");
            }
            if (exists(conn,
                    "SELECT 1 FROM exam_results WHERE exam_id = ? AND student_id = ?",
                    exam.getExamId(), student.getStudentId())) {
                throw new SamsException("Result already recorded for student '"
                        + student.getStudentId() + "' in exam '" + exam.getExamId() + "'.");
            }

            String sql = "INSERT INTO exam_results (exam_id, student_id, marks_obtained) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, exam.getExamId());
                ps.setString(2, student.getStudentId());
                ps.setDouble(3, marksObtained);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new SamsException("Result already recorded for that student in that exam.");
        } catch (SQLException e) {
            throw new SamsException("Database error while recording exam result: " + e.getMessage());
        }
    }

    public String buildStudentSummary(String studentId) throws SamsException {
        try (Connection conn = dbManager.getConnection()) {
            Student student = requireStudent(conn, studentId);
            StringBuilder sb = new StringBuilder();
            sb.append("\n=== Student Academic Summary ===\n");
            sb.append("Student : ").append(student).append('\n');

            List<Course> enrolledCourses = getEnrolledCourses(conn, student.getStudentId());
            Map<String, String> attendanceSummaries = getAttendanceSummaries(conn, student.getStudentId());

            sb.append("\nEnrolled Courses & Attendance:\n");
            if (enrolledCourses.isEmpty()) {
                sb.append("  (No courses enrolled)\n");
            } else {
                for (Course course : enrolledCourses) {
                    String summary = attendanceSummaries.getOrDefault(
                            course.getCourseCode(), "No sessions recorded");
                    sb.append("  - ").append(course).append(" | Attendance: ")
                            .append(summary).append('\n');
                }
            }

            sb.append("\nExamination Results:\n");
            String resultsSql = "SELECT ex.title, ex.course_code, er.marks_obtained, ex.max_marks "
                    + "FROM exam_results er "
                    + "JOIN examinations ex ON er.exam_id = ex.exam_id "
                    + "WHERE er.student_id = ? ORDER BY ex.exam_id";
            boolean foundResult = false;
            try (PreparedStatement ps = conn.prepareStatement(resultsSql)) {
                ps.setString(1, student.getStudentId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        double marks = rs.getDouble("marks_obtained");
                        double maxMarks = rs.getDouble("max_marks");
                        double percentage = (marks / maxMarks) * 100.0;
                        sb.append(String.format("  - %s (%s): %.1f / %.1f (%.1f%%)%n",
                                rs.getString("title"),
                                rs.getString("course_code"),
                                marks, maxMarks, percentage));
                        foundResult = true;
                    }
                }
            }
            if (!foundResult) {
                sb.append("  (No examination results recorded)\n");
            }
            return sb.toString();
        } catch (SQLException e) {
            throw new SamsException("Database error while building student summary: " + e.getMessage());
        }
    }

    private AttendanceRecord mapAttendanceRecord(ResultSet rs) throws SQLException {
        return new AttendanceRecord(
                rs.getString("student_id"),
                rs.getString("course_code"),
                rs.getString("attendance_date"),
                rs.getBoolean("present"));
    }

    private List<Course> getEnrolledCourses(Connection conn, String studentId) throws SQLException {
        String sql = "SELECT c.course_code, c.title, c.credits "
                + "FROM enrollments e "
                + "JOIN courses c ON e.course_code = c.course_code "
                + "WHERE e.student_id = ? ORDER BY c.course_code";
        List<Course> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Course(
                            rs.getString("course_code"),
                            rs.getString("title"),
                            rs.getInt("credits")));
                }
            }
        }
        return list;
    }

    private Map<String, String> getAttendanceSummaries(Connection conn, String studentId)
            throws SQLException {
        String sql = "SELECT course_code, COUNT(*) AS total, "
                + "SUM(CASE WHEN present THEN 1 ELSE 0 END) AS present_count "
                + "FROM attendance_records WHERE student_id = ? GROUP BY course_code";
        Map<String, String> summaries = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int total = rs.getInt("total");
                    int presentCount = rs.getInt("present_count");
                    double percentage = (presentCount * 100.0) / total;
                    summaries.put(
                            rs.getString("course_code"),
                            String.format("%d/%d (%.1f%%)", presentCount, total, percentage));
                }
            }
        }
        return summaries;
    }

    private boolean isEnrolled(Connection conn, String studentId, String courseCode) throws SQLException {
        return exists(conn,
                "SELECT 1 FROM enrollments WHERE student_id = ? AND course_code = ?",
                studentId, courseCode);
    }

    private Student requireStudent(Connection conn, String studentId)
            throws SamsException, SQLException {
        String id = normalizeId(studentId, "Student ID");
        String sql = "SELECT student_id, name, program FROM students WHERE student_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Student(
                            rs.getString("student_id"),
                            rs.getString("name"),
                            rs.getString("program"));
                }
            }
        }
        throw new SamsException("Student with ID '" + id + "' was not found.");
    }

    private Course requireCourse(Connection conn, String courseCode)
            throws SamsException, SQLException {
        String code = normalizeId(courseCode, "Course code");
        String sql = "SELECT course_code, title, credits FROM courses WHERE course_code = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Course(
                            rs.getString("course_code"),
                            rs.getString("title"),
                            rs.getInt("credits"));
                }
            }
        }
        throw new SamsException("Course with code '" + code + "' was not found.");
    }

    private Examination requireExamination(Connection conn, String examId)
            throws SamsException, SQLException {
        String id = normalizeId(examId, "Exam ID");
        String sql = "SELECT exam_id, course_code, title, max_marks FROM examinations WHERE exam_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Examination(
                            rs.getString("exam_id"),
                            rs.getString("course_code"),
                            rs.getString("title"),
                            rs.getDouble("max_marks"));
                }
            }
        }
        throw new SamsException("Examination with ID '" + id + "' was not found.");
    }

    private boolean exists(Connection conn, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String normalizeId(String value, String fieldName) throws SamsException {
        return requireText(value, fieldName).toUpperCase();
    }

    private String requireText(String value, String fieldName) throws SamsException {
        if (value == null || value.trim().isEmpty()) {
            throw new SamsException(fieldName + " cannot be empty.");
        }
        return value.trim();
    }

    private void seedSampleDataIfEmpty() throws SamsException {
        try (Connection conn = dbManager.getConnection()) {
            boolean hasStudents = exists(conn, "SELECT 1 FROM students LIMIT 1");
            boolean hasCourses = exists(conn, "SELECT 1 FROM courses LIMIT 1");
            if (hasStudents || hasCourses) {
                return;
            }
        } catch (SQLException e) {
            throw new SamsException("Database error while checking initial data: " + e.getMessage());
        }

        addStudent("S101", "Aarav Sharma", "B.E. CSE-AIML");
        addStudent("S102", "Priya Verma", "B.E. CSE-AIML");
        addStudent("S103", "Rohan Mehta", "B.E. CSE");

        addCourse("25CSE0202", "Programming in Java", 4);
        addCourse("25CSE0204", "Database Systems", 4);
        addCourse("25MAT0201", "Discrete Mathematics", 3);

        enrollStudent("S101", "25CSE0202");
        enrollStudent("S101", "25CSE0204");
        enrollStudent("S102", "25CSE0202");
        enrollStudent("S103", "25MAT0201");

        recordAttendance("S101", "25CSE0202", "2026-11-20", true);
        recordAttendance("S101", "25CSE0202", "2026-11-22", true);
        recordAttendance("S101", "25CSE0204", "2026-11-21", false);
        recordAttendance("S102", "25CSE0202", "2026-11-20", true);

        addExamination("EX1", "25CSE0202", "Java Mid-Term", 50.0);
        addExamination("EX2", "25CSE0204", "SQL Quiz 1", 20.0);

        recordExamResult("EX1", "S101", 43.5);
        recordExamResult("EX1", "S102", 39.0);
    }
}
