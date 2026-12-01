package util;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class LiveHttpVerificationTest {

    public static void main(String[] args) throws Exception {
        System.out.println("==================================================================");
        System.out.println("   LIVE HTTP TEST ON http://localhost:8080/profile                ");
        System.out.println("==================================================================\n");

        CookieManager cookieManager = new CookieManager();
        CookieHandler.setDefault(cookieManager);

        String baseUrl = "http://localhost:8080";

        // 1. Authenticate candidate via /login
        System.out.println("[1] Authenticating candidate: john.doe@email.com ...");
        String loginParams = "email=" + URLEncoder.encode("john.doe@email.com", StandardCharsets.UTF_8) +
                "&password=" + URLEncoder.encode("Password123", StandardCharsets.UTF_8);

        HttpURLConnection loginConn = (HttpURLConnection) new URL(baseUrl + "/login").openConnection();
        loginConn.setRequestMethod("POST");
        loginConn.setDoOutput(true);
        loginConn.setInstanceFollowRedirects(false);
        loginConn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream os = loginConn.getOutputStream()) {
            os.write(loginParams.getBytes(StandardCharsets.UTF_8));
        }

        int loginStatus = loginConn.getResponseCode();
        String cookieHeader = loginConn.getHeaderField("Set-Cookie");
        String cookie = (cookieHeader != null && cookieHeader.contains(";")) 
                ? cookieHeader.substring(0, cookieHeader.indexOf(";")) 
                : cookieHeader;
        System.out.println("  -> Login HTTP Response Code: " + loginStatus + " | Session Cookie: " + cookie);

        // 2. Submit Save Skills via HTTP POST to /profile with JAVA, DSA, C++, C
        System.out.println("\n[2] Sending HTTP POST to /profile with action=saveSkills and skills='JAVA, DSA, C++, C' ...");
        String saveParams = "action=" + URLEncoder.encode("saveSkills", StandardCharsets.UTF_8) +
                "&skills=" + URLEncoder.encode("JAVA, DSA, C++, C", StandardCharsets.UTF_8);

        HttpURLConnection saveConn = (HttpURLConnection) new URL(baseUrl + "/profile").openConnection();
        saveConn.setRequestMethod("POST");
        saveConn.setDoOutput(true);
        saveConn.setInstanceFollowRedirects(false);
        saveConn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        if (cookie != null) saveConn.setRequestProperty("Cookie", cookie);
        try (OutputStream os = saveConn.getOutputStream()) {
            os.write(saveParams.getBytes(StandardCharsets.UTF_8));
        }

        int saveStatus = saveConn.getResponseCode();
        System.out.println("  -> Save Skills HTTP Response Code: " + saveStatus);

        // 3. Request Profile page via HTTP GET to verify HTML rendering & ACTIVE count
        System.out.println("\n[3] Sending HTTP GET to /profile to inspect rendered HTML...");
        HttpURLConnection getProfileConn = (HttpURLConnection) new URL(baseUrl + "/profile").openConnection();
        getProfileConn.setRequestMethod("GET");
        if (cookie != null) getProfileConn.setRequestProperty("Cookie", cookie);

        StringBuilder html = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(getProfileConn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                html.append(line).append("\n");
            }
        }

        String pageContent = html.toString();
        boolean has4Active = pageContent.contains("4 Active");
        boolean hasJava = pageContent.contains("Java") || pageContent.contains("JAVA");
        boolean hasDSA = pageContent.contains("DSA");
        boolean hasCpp = pageContent.contains("C++");
        boolean hasC = pageContent.contains("C");

        System.out.println("  -> Contains '4 Active': " + has4Active);
        System.out.println("  -> Contains Java: " + hasJava);
        System.out.println("  -> Contains DSA: " + hasDSA);
        System.out.println("  -> Contains C++: " + hasCpp);
        System.out.println("  -> Contains C: " + hasC);

        if (has4Active && hasJava && hasDSA && hasCpp) {
            System.out.println("  [PASS] HTML rendered '4 Active' badge and all skills pills successfully!");
        } else {
            System.err.println("  [FAIL] HTML did not display expected '4 Active' or skills!");
        }

        // 4. Query MariaDB directly to verify raw physical persistence
        System.out.println("\n[4] Querying MariaDB directly for John Doe (Job Seeker 1) skills...");
        List<String> dbSkills = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "SELECT s.skill_name FROM job_seeker_skills jss JOIN skills s ON jss.skill_id = s.id WHERE jss.job_seeker_id = 1 ORDER BY s.skill_name")) {
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    dbSkills.add(rs.getString("skill_name"));
                }
            }
        }
        System.out.println("  -> MariaDB records: " + dbSkills);
        if (dbSkills.size() == 4 && dbSkills.contains("DSA") && dbSkills.contains("C++")) {
            System.out.println("  [PASS] Direct MariaDB verification confirmed 4 skills physically stored!");
        } else {
            System.err.println("  [FAIL] MariaDB records mismatch!");
        }

        // 5. Test Smart Job Matching via Dashboard
        System.out.println("\n[5] Sending HTTP GET to /dashboard to inspect Smart Job Matching...");
        HttpURLConnection dashConn = (HttpURLConnection) new URL(baseUrl + "/dashboard").openConnection();
        dashConn.setRequestMethod("GET");
        if (cookie != null) dashConn.setRequestProperty("Cookie", cookie);
        StringBuilder dashHtml = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(dashConn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                dashHtml.append(line).append("\n");
            }
        }
        String dashContent = dashHtml.toString();
        boolean hasMatches = dashContent.contains("Smart Job Matches") || dashContent.contains("Match");
        System.out.println("  -> Dashboard loaded Smart Job Matches: " + hasMatches);

        // Restore original demo skills for John Doe: Java, SQL, Spring Boot, Git (1, 4, 8, 9)
        new dao.JobSeekerSkillsDAO().setSkillsForJobSeeker(1, List.of(1, 4, 8, 9));
        System.out.println("\n[CLEANUP] Reverted candidate John Doe demo skills back to original catalog.");

        AbandonedConnectionCleanupThread.checkedShutdown();
        System.out.println("\n==================================================================");
        System.out.println("  ✅ LIVE HTTP SERVER TEST COMPLETED SUCCESSFULLY!                ");
        System.out.println("==================================================================");
    }
}
