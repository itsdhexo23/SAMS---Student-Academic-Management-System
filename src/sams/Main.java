package sams;

import java.util.List;
import java.util.Scanner;
import sams.exception.SamsException;
import sams.model.AttendanceRecord;
import sams.model.Course;
import sams.model.Examination;
import sams.model.Student;
import sams.service.AcademicService;
import sams.util.InputHelper;

/**
 * Entry point for the Student Academic Management System (SAMS) terminal menu.
 */
public class Main {
    private final AcademicService service;
    private final InputHelper input;

    public Main(AcademicService service, InputHelper input) {
        this.service = service;
        this.input = input;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        try {
            AcademicService service = new AcademicService();
            InputHelper input = new InputHelper(scanner);
            Main app = new Main(service, input);
            app.run();
        } catch (SamsException e) {
            System.err.println("Startup error: " + e.getMessage());
        } finally {
            scanner.close();
        }
    }

    public void run() {
        System.out.println("============================================");
        System.out.println(" Student Academic Management System (SAMS)");
        System.out.println("============================================");
        System.out.println("Connected to MySQL database (" + service.getDatabaseName() + "). Ready for input.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice;
            try {
                choice = input.readInt("Enter your choice: ");
            } catch (IllegalStateException e) {
                System.out.println("\nInput ended. Exiting SAMS.");
                break;
            }

            try {
                switch (choice) {
                    case 1:
                        handleAddStudent();
                        break;
                    case 2:
                        handleViewStudents();
                        break;
                    case 3:
                        handleAddCourse();
                        break;
                    case 4:
                        handleViewCourses();
                        break;
                    case 5:
                        handleEnrollStudent();
                        break;
                    case 6:
                        handleRecordAttendance();
                        break;
                    case 7:
                        handleViewAttendance();
                        break;
                    case 8:
                        handleAddExamination();
                        break;
                    case 9:
                        handleRecordExamResult();
                        break;
                    case 10:
                        handleViewStudentSummary();
                        break;
                    case 0:
                        running = false;
                        System.out.println("Exiting SAMS. Goodbye!");
                        break;
                    default:
                        System.out.println("Error: Invalid menu choice. Please select 0 to 10.");
                }
            } catch (SamsException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IllegalStateException e) {
                System.out.println("\nInput ended. Exiting SAMS.");
                running = false;
            }
        }
    }

    private void printMenu() {
        System.out.println("\n--- Main Menu ---");
        System.out.println("1. Add Student");
        System.out.println("2. View All Students");
        System.out.println("3. Add Course");
        System.out.println("4. View All Courses");
        System.out.println("5. Enroll Student in Course");
        System.out.println("6. Record Attendance");
        System.out.println("7. View Attendance Records");
        System.out.println("8. Add Examination");
        System.out.println("9. Record Student Exam Result");
        System.out.println("10. View Student Academic Summary");
        System.out.println("0. Exit");
    }

    private void handleAddStudent() throws SamsException {
        String id = input.readNonEmptyString("Student ID (e.g. S104): ");
        String name = input.readNonEmptyString("Student Name: ");
        String program = input.readNonEmptyString("Program (e.g. B.E. CSE): ");
        service.addStudent(id, name, program);
        System.out.println("Student added successfully.");
    }

    private void handleViewStudents() throws SamsException {
        List<Student> students = service.getAllStudents();
        System.out.println("\n--- Students (" + students.size() + ") ---");
        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }
        for (Student student : students) {
            System.out.println("  " + student);
        }
    }

    private void handleAddCourse() throws SamsException {
        String code = input.readNonEmptyString("Course Code (e.g. 25CSE0205): ");
        String title = input.readNonEmptyString("Course Title: ");
        int credits = input.readPositiveInt("Credits: ");
        service.addCourse(code, title, credits);
        System.out.println("Course added successfully.");
    }

    private void handleViewCourses() throws SamsException {
        List<Course> courses = service.getAllCourses();
        System.out.println("\n--- Courses (" + courses.size() + ") ---");
        if (courses.isEmpty()) {
            System.out.println("No courses found.");
            return;
        }
        for (Course course : courses) {
            System.out.println("  " + course);
        }
    }

    private void handleEnrollStudent() throws SamsException {
        String studentId = input.readNonEmptyString("Student ID: ");
        String courseCode = input.readNonEmptyString("Course Code: ");
        service.enrollStudent(studentId, courseCode);
        System.out.println("Enrollment recorded successfully.");
    }

    private void handleRecordAttendance() throws SamsException {
        String studentId = input.readNonEmptyString("Student ID: ");
        String courseCode = input.readNonEmptyString("Course Code: ");
        String date = input.readNonEmptyString("Date (YYYY-MM-DD): ");
        boolean present = input.readAttendanceStatus("Status (P for Present / A for Absent): ");
        service.recordAttendance(studentId, courseCode, date, present);
        System.out.println("Attendance recorded successfully.");
    }

    private void handleViewAttendance() throws SamsException {
        System.out.println("1. View all attendance records");
        System.out.println("2. View attendance for a specific student");
        int option = input.readInt("Choose option (1 or 2): ");

        List<AttendanceRecord> records;
        if (option == 1) {
            records = service.getAllAttendanceRecords();
        } else if (option == 2) {
            String studentId = input.readNonEmptyString("Student ID: ");
            records = service.getAttendanceForStudent(studentId);
        } else {
            System.out.println("Error: Invalid option. Please enter 1 or 2.");
            return;
        }

        System.out.println("\n--- Attendance Records (" + records.size() + ") ---");
        if (records.isEmpty()) {
            System.out.println("No attendance records found.");
            return;
        }
        for (AttendanceRecord record : records) {
            System.out.println("  " + record);
        }
    }

    private void handleAddExamination() throws SamsException {
        String examId = input.readNonEmptyString("Exam ID (e.g. EX3): ");
        String courseCode = input.readNonEmptyString("Course Code: ");
        String title = input.readNonEmptyString("Exam Title: ");
        double maxMarks = input.readPositiveDouble("Maximum Marks: ");
        service.addExamination(examId, courseCode, title, maxMarks);
        System.out.println("Examination added successfully.");
    }

    private void handleRecordExamResult() throws SamsException {
        List<Examination> exams = service.getAllExaminations();
        if (exams.isEmpty()) {
            System.out.println("No examinations available. Add an examination first.");
            return;
        }
        System.out.println("\nAvailable Examinations:");
        for (Examination exam : exams) {
            System.out.println("  " + exam);
        }
        String examId = input.readNonEmptyString("Exam ID: ");
        String studentId = input.readNonEmptyString("Student ID: ");
        double marks = input.readDouble("Marks Obtained: ");
        service.recordExamResult(examId, studentId, marks);
        System.out.println("Examination result recorded successfully.");
    }

    private void handleViewStudentSummary() throws SamsException {
        String studentId = input.readNonEmptyString("Student ID: ");
        System.out.println(service.buildStudentSummary(studentId));
    }
}

