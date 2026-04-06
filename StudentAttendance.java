import java.sql.*;
import java.util.Scanner;

public class StudentAttendance {

    // Database connection details
    static final String DB_URL = "jdbc:mysql://localhost:3308/attendance_db?useSSL=false&serverTimezone=UTC";
    static final String USER = "root";
    static final String PASS = "root";

    static Connection con = null;
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        connectDB();
        createTables();
        int choice;
        do {
            System.out.println("\n========================================");
            System.out.println("  STUDENT ATTENDANCE MANAGEMENT SYSTEM  ");
            System.out.println("========================================");
            System.out.println("1. Add Student");
            System.out.println("2. View All Students");
            System.out.println("3. Mark Attendance");
            System.out.println("4. View Attendance by Student");
            System.out.println("5. View Attendance by Date");
            System.out.println("6. Update Attendance");
            System.out.println("7. Delete Student");
            System.out.println("8. Attendance Report (Summary)");
            System.out.println("0. Exit");
            System.out.print("Enter your choice: ");
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1: addStudent(); break;
                case 2: viewAllStudents(); break;
                case 3: markAttendance(); break;
                case 4: viewAttendanceByStudent(); break;
                case 5: viewAttendanceByDate(); break;
                case 6: updateAttendance(); break;
                case 7: deleteStudent(); break;
                case 8: attendanceReport(); break;
                case 0: System.out.println("Exiting... Goodbye!"); break;
                default: System.out.println("Invalid choice. Try again.");
            }
        } while (choice != 0);

        closeDB();
    }

    // ---- DATABASE CONNECTION ----
    static void connectDB() {
        try {
            Class.forName("com.mysql.jdbc.Driver");
            con = DriverManager.getConnection(DB_URL, USER, PASS);
            System.out.println("Database connected successfully.");
        } catch (Exception e) {
            System.out.println("Connection Failed: " + e.getMessage());
            System.exit(1);
        }
    }

    static void closeDB() {
        try {
            if (con != null) con.close();
        } catch (SQLException e) {
            System.out.println("Error closing connection: " + e.getMessage());
        }
    }

    // ---- CREATE TABLES ----
    static void createTables() {
        try {
            Statement st = con.createStatement();
            // Students table
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS students (" +
                "student_id INT AUTO_INCREMENT PRIMARY KEY," +
                "roll_no VARCHAR(20) UNIQUE NOT NULL," +
                "name VARCHAR(100) NOT NULL," +
                "department VARCHAR(50) NOT NULL," +
                "year INT NOT NULL)"
            );
            // Attendance table
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attendance (" +
                "attendance_id INT AUTO_INCREMENT PRIMARY KEY," +
                "student_id INT NOT NULL," +
                "attendance_date DATE NOT NULL," +
                "status VARCHAR(10) NOT NULL," +
                "FOREIGN KEY (student_id) REFERENCES students(student_id)," +
                "UNIQUE KEY unique_attendance (student_id, attendance_date))"
            );
            st.close();
        } catch (SQLException e) {
            System.out.println("Table creation error: " + e.getMessage());
        }
    }

    // ---- MODULE 1: ADD STUDENT ----
    static void addStudent() {
        System.out.println("\n--- ADD STUDENT ---");
        System.out.print("Enter Roll No: ");
        String rollNo = sc.nextLine();
        System.out.print("Enter Name: ");
        String name = sc.nextLine();
        System.out.print("Enter Department: ");
        String dept = sc.nextLine();
        System.out.print("Enter Year (1/2/3/4): ");
        int year = sc.nextInt();
        sc.nextLine();

        String sql = "INSERT INTO students (roll_no, name, department, year) VALUES (?, ?, ?, ?)";
        try {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, rollNo);
            ps.setString(2, name);
            ps.setString(3, dept);
            ps.setInt(4, year);
            int rows = ps.executeUpdate();
            if (rows > 0)
                System.out.println("Student added successfully!");
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 2: VIEW ALL STUDENTS ----
    static void viewAllStudents() {
        System.out.println("\n--- ALL STUDENTS ---");
        String sql = "SELECT * FROM students ORDER BY roll_no";
        try {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql);
            System.out.printf("%-5s %-12s %-30s %-20s %-5s%n",
                "ID", "Roll No", "Name", "Department", "Year");
            System.out.println("-".repeat(75));
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.printf("%-5d %-12s %-30s %-20s %-5d%n",
                    rs.getInt("student_id"),
                    rs.getString("roll_no"),
                    rs.getString("name"),
                    rs.getString("department"),
                    rs.getInt("year"));
            }
            if (!found) System.out.println("No students found.");
            rs.close();
            st.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 3: MARK ATTENDANCE ----
    static void markAttendance() {
        System.out.println("\n--- MARK ATTENDANCE ---");
        System.out.print("Enter Date (YYYY-MM-DD): ");
        String date = sc.nextLine();

        String fetchSql = "SELECT * FROM students ORDER BY roll_no";
        String insertSql = "INSERT INTO attendance (student_id, attendance_date, status) " +
                           "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE status = ?";
        try {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(fetchSql);
            PreparedStatement ps = con.prepareStatement(insertSql);

            System.out.println("\nEnter P for Present, A for Absent, L for Leave:");
            while (rs.next()) {
                System.out.print(rs.getString("roll_no") + " - " + rs.getString("name") + ": ");
                String status = sc.nextLine().toUpperCase().trim();
                if (!status.equals("P") && !status.equals("A") && !status.equals("L")) {
                    System.out.println("  Invalid input. Marked as Absent.");
                    status = "A";
                }
                ps.setInt(1, rs.getInt("student_id"));
                ps.setString(2, date);
                ps.setString(3, status);
                ps.setString(4, status);
                ps.executeUpdate();
            }
            System.out.println("Attendance marked successfully for " + date);
            rs.close();
            st.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 4: VIEW ATTENDANCE BY STUDENT ----
    static void viewAttendanceByStudent() {
        System.out.println("\n--- VIEW ATTENDANCE BY STUDENT ---");
        System.out.print("Enter Roll No: ");
        String rollNo = sc.nextLine();

        String sql = "SELECT a.attendance_date, a.status FROM attendance a " +
                     "JOIN students s ON a.student_id = s.student_id " +
                     "WHERE s.roll_no = ? ORDER BY a.attendance_date";
        try {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, rollNo);
            ResultSet rs = ps.executeQuery();
            System.out.printf("%-15s %-10s%n", "Date", "Status");
            System.out.println("-".repeat(30));
            boolean found = false;
            int present = 0, absent = 0, leave = 0;
            while (rs.next()) {
                found = true;
                String status = rs.getString("status");
                System.out.printf("%-15s %-10s%n", rs.getDate("attendance_date"), status);
                if (status.equals("P")) present++;
                else if (status.equals("A")) absent++;
                else leave++;
            }
            if (!found) {
                System.out.println("No attendance records found.");
            } else {
                int total = present + absent + leave;
                double pct = total > 0 ? (present * 100.0 / total) : 0;
                System.out.println("-".repeat(30));
                System.out.printf("Present: %d | Absent: %d | Leave: %d%n", present, absent, leave);
                System.out.printf("Attendance Percentage: %.2f%%%n", pct);
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 5: VIEW ATTENDANCE BY DATE ----
    static void viewAttendanceByDate() {
        System.out.println("\n--- VIEW ATTENDANCE BY DATE ---");
        System.out.print("Enter Date (YYYY-MM-DD): ");
        String date = sc.nextLine();

        String sql = "SELECT s.roll_no, s.name, s.department, a.status " +
                     "FROM attendance a JOIN students s ON a.student_id = s.student_id " +
                     "WHERE a.attendance_date = ? ORDER BY s.roll_no";
        try {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, date);
            ResultSet rs = ps.executeQuery();
            System.out.println("Attendance for: " + date);
            System.out.printf("%-12s %-30s %-20s %-8s%n", "Roll No", "Name", "Department", "Status");
            System.out.println("-".repeat(75));
            boolean found = false;
            while (rs.next()) {
                found = true;
                System.out.printf("%-12s %-30s %-20s %-8s%n",
                    rs.getString("roll_no"),
                    rs.getString("name"),
                    rs.getString("department"),
                    rs.getString("status"));
            }
            if (!found) System.out.println("No attendance records for this date.");
            rs.close();
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 6: UPDATE ATTENDANCE ----
    static void updateAttendance() {
        System.out.println("\n--- UPDATE ATTENDANCE ---");
        System.out.print("Enter Roll No: ");
        String rollNo = sc.nextLine();
        System.out.print("Enter Date (YYYY-MM-DD): ");
        String date = sc.nextLine();
        System.out.print("Enter new Status (P/A/L): ");
        String status = sc.nextLine().toUpperCase().trim();

        String sql = "UPDATE attendance a JOIN students s ON a.student_id = s.student_id " +
                     "SET a.status = ? WHERE s.roll_no = ? AND a.attendance_date = ?";
        try {
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, status);
            ps.setString(2, rollNo);
            ps.setString(3, date);
            int rows = ps.executeUpdate();
            if (rows > 0)
                System.out.println("Attendance updated successfully!");
            else
                System.out.println("No matching record found.");
            ps.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 7: DELETE STUDENT ----
    static void deleteStudent() {
        System.out.println("\n--- DELETE STUDENT ---");
        System.out.print("Enter Roll No to delete: ");
        String rollNo = sc.nextLine();
        System.out.print("Are you sure? (yes/no): ");
        String confirm = sc.nextLine();

        if (!confirm.equalsIgnoreCase("yes")) {
            System.out.println("Deletion cancelled.");
            return;
        }

        try {
            // Delete attendance records first (FK constraint)
            String getIdSql = "SELECT student_id FROM students WHERE roll_no = ?";
            PreparedStatement psId = con.prepareStatement(getIdSql);
            psId.setString(1, rollNo);
            ResultSet rs = psId.executeQuery();
            if (rs.next()) {
                int id = rs.getInt("student_id");
                PreparedStatement psAtt = con.prepareStatement(
                    "DELETE FROM attendance WHERE student_id = ?");
                psAtt.setInt(1, id);
                psAtt.executeUpdate();
                psAtt.close();

                PreparedStatement psStd = con.prepareStatement(
                    "DELETE FROM students WHERE student_id = ?");
                psStd.setInt(1, id);
                psStd.executeUpdate();
                psStd.close();
                System.out.println("Student and attendance records deleted.");
            } else {
                System.out.println("Student not found.");
            }
            rs.close();
            psId.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---- MODULE 8: ATTENDANCE REPORT ----
    static void attendanceReport() {
        System.out.println("\n--- ATTENDANCE SUMMARY REPORT ---");
        String sql = "SELECT s.roll_no, s.name, s.department, s.year, " +
                     "COUNT(CASE WHEN a.status='P' THEN 1 END) AS present_count, " +
                     "COUNT(CASE WHEN a.status='A' THEN 1 END) AS absent_count, " +
                     "COUNT(CASE WHEN a.status='L' THEN 1 END) AS leave_count, " +
                     "COUNT(a.attendance_id) AS total_days " +
                     "FROM students s LEFT JOIN attendance a ON s.student_id = a.student_id " +
                     "GROUP BY s.student_id ORDER BY s.roll_no";
        try {
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery(sql);
            System.out.printf("%-12s %-25s %-12s %-4s %-7s %-7s %-6s %-6s %-10s%n",
                "Roll No", "Name", "Dept", "Yr", "Present", "Absent", "Leave", "Total", "Percentage");
            System.out.println("-".repeat(100));
            while (rs.next()) {
                int present = rs.getInt("present_count");
                int total = rs.getInt("total_days");
                double pct = total > 0 ? (present * 100.0 / total) : 0;
                System.out.printf("%-12s %-25s %-12s %-4d %-7d %-7d %-6d %-6d %-10.2f%%%n",
                    rs.getString("roll_no"),
                    rs.getString("name"),
                    rs.getString("department"),
                    rs.getInt("year"),
                    present,
                    rs.getInt("absent_count"),
                    rs.getInt("leave_count"),
                    total,
                    pct);
            }
            rs.close();
            st.close();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
