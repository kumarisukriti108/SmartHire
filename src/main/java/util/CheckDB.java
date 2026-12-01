package util;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class CheckDB {
    public static void main(String[] args) throws Exception {
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement()) {

            System.out.println("--- USERS ---");
            try (ResultSet rs = stmt.executeQuery("SELECT id, name, email, role, status FROM users")) {
                while (rs.next()) {
                    System.out.println("User ID: " + rs.getInt("id") + " | " + rs.getString("name") + " | " + rs.getString("email") + " | Role: " + rs.getString("role"));
                }
            }

            System.out.println("\n--- JOB SEEKERS ---");
            try (ResultSet rs = stmt.executeQuery("SELECT id, user_id, phone, location FROM job_seekers")) {
                while (rs.next()) {
                    System.out.println("JobSeeker ID: " + rs.getInt("id") + " | User ID: " + rs.getInt("user_id") + " | Phone: " + rs.getString("phone") + " | Loc: " + rs.getString("location"));
                }
            }

            System.out.println("\n--- SKILLS ---");
            try (ResultSet rs = stmt.executeQuery("SELECT id, skill_name FROM skills ORDER BY id")) {
                while (rs.next()) {
                    System.out.println("Skill ID: " + rs.getInt("id") + " | " + rs.getString("skill_name"));
                }
            }

            System.out.println("\n--- JOB SEEKER SKILLS ---");
            try (ResultSet rs = stmt.executeQuery("SELECT jss.job_seeker_id, js.user_id, s.id, s.skill_name FROM job_seeker_skills jss LEFT JOIN job_seekers js ON jss.job_seeker_id = js.id LEFT JOIN skills s ON jss.skill_id = s.id ORDER BY jss.job_seeker_id, s.id")) {
                while (rs.next()) {
                    System.out.println("JS ID: " + rs.getInt(1) + " (User ID: " + rs.getInt(2) + ") -> Skill " + rs.getInt(3) + ": " + rs.getString(4));
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
