package controller;

import org.apache.catalina.Context;
import org.apache.catalina.WebResourceRoot;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;
import org.junit.jupiter.api.*;
import testutil.TestDatabaseSupport;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class ServletWorkflowIntegrationTest {

    private static Tomcat tomcat;
    private static Path tempBaseDir;
    private static String baseUrl;

    static class Response {
        int status;
        String location;
        String cookie;
        String body;
    }

    @BeforeAll
    static void startServer() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        tempBaseDir = Files.createTempDirectory("smarthire-workflow-tomcat");

        tomcat = new Tomcat();
        tomcat.setPort(0);
        tomcat.setBaseDir(tempBaseDir.toAbsolutePath().toString());
        tomcat.getConnector();

        Context ctx = tomcat.addWebapp("", new File("src/main/webapp").getAbsolutePath());
        ctx.setParentClassLoader(ServletWorkflowIntegrationTest.class.getClassLoader());
        WebResourceRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                new File("target/classes").getAbsolutePath(), "/"));
        ctx.setResources(resources);

        tomcat.start();
        baseUrl = "http://localhost:" + tomcat.getConnector().getLocalPort();
    }

    @AfterAll
    static void stopServer() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
        if (tempBaseDir != null && Files.exists(tempBaseDir)) {
            Files.walk(tempBaseDir)
                    .sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
        }
    }

    @BeforeEach
    void resetDb() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
    }

    private static Response request(String method, String path, String cookie, String formBody) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        conn.setRequestMethod(method);
        conn.setInstanceFollowRedirects(false);
        if (cookie != null) conn.setRequestProperty("Cookie", cookie);
        if (formBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(formBody.getBytes(StandardCharsets.UTF_8));
            }
        }
        Response r = new Response();
        r.status = conn.getResponseCode();
        r.location = conn.getHeaderField("Location");
        String sc = conn.getHeaderField("Set-Cookie");
        if (sc != null && sc.contains(";")) sc = sc.substring(0, sc.indexOf(";"));
        r.cookie = sc;
        InputStream is = r.status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append("\n");
            }
        }
        r.body = sb.toString();
        return r;
    }

    private static String form(String... kv) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kv.length; i += 2) {
            if (i > 0) sb.append("&");
            sb.append(URLEncoder.encode(kv[i], StandardCharsets.UTF_8))
              .append("=")
              .append(URLEncoder.encode(kv[i + 1] == null ? "" : kv[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    private static String login(String email, String pwd) throws Exception {
        Response r = request("POST", "/login", null, form("email", email, "password", pwd));
        assertEquals(302, r.status);
        assertEquals("/dashboard", r.location);
        return r.cookie;
    }

    @Test
    void authRegisterLoginLogoutWorkflow() throws Exception {
        Response reg = request("POST", "/register", null, form(
                "name", "Fresh User", "email", "fresh@smarthire.test",
                "password", "Pass1234", "confirmPassword", "Pass1234", "role", "JOB_SEEKER"));
        assertEquals(302, reg.status);
        assertEquals("/dashboard", reg.location);
        assertNotNull(reg.cookie);

        Response dash = request("GET", "/dashboard", reg.cookie, null);
        assertEquals(200, dash.status);
        assertTrue(dash.body.contains("Smart Job Matches"));

        Response logout = request("POST", "/logout", reg.cookie, "");
        assertEquals(302, logout.status);
        assertEquals("/login", logout.location);

        Response afterLogout = request("GET", "/dashboard", reg.cookie, null);
        assertEquals(302, afterLogout.status);
        assertEquals("/login", afterLogout.location);
    }

    @Test
    void jobSeekerProfileSkillsAndMatchingWorkflow() throws Exception {
        String jsCookie = login("john@smarthire.test", "Password123");

        // Before closing skill gap: Dashboard & Profile show 80.0% on Java Developer and REST API gap recommendation
        Response initialDash = request("GET", "/dashboard", jsCookie, null);
        assertEquals(200, initialDash.status);
        assertTrue(initialDash.body.contains("80.0%"));
        assertTrue(initialDash.body.contains("Calculation: (4 / 5)"));
        assertTrue(initialDash.body.contains("Missing Required Skills (1):"));
        assertTrue(initialDash.body.contains("REST API"));
        assertTrue(initialDash.body.contains("Skill-Gap Recommendations"));

        // Additive skill save: adding REST API and Docker should give 6 skills and 100.0% on Java Developer
        Response add = request("POST", "/profile", jsCookie, form("action", "addSkill", "newSkillName", "REST API, Docker"));
        assertEquals(302, add.status);

        Response profile = request("GET", "/profile", jsCookie, null);
        assertEquals(200, profile.status);
        assertTrue(profile.body.contains("6 Active"));
        assertTrue(profile.body.contains("REST API"));

        Response dash = request("GET", "/dashboard", jsCookie, null);
        assertEquals(200, dash.status);
        assertTrue(dash.body.contains("100.0%"));
        assertTrue(dash.body.contains("Calculation: (5 / 5)"));

        Response jobs = request("GET", "/jobs?source=local", jsCookie, null);
        assertEquals(200, jobs.status);
        assertTrue(jobs.body.contains("100.0% Match"));
        // Ranked highest to lowest: Java Developer (100.0%) appears before Python Developer (75.0%)
        assertTrue(jobs.body.indexOf("Java Developer") < jobs.body.indexOf("Python Developer"));

        Response detail = request("GET", "/job-detail?id=1", jsCookie, null);
        assertEquals(200, detail.status);
        assertTrue(detail.body.contains("100.0% Match"));
        assertEquals(404, request("GET", "/job-detail?id=invalid", jsCookie, null).status);
    }

    @Test
    void recruiterPostJobAndApplicantRankingAndOwnershipWorkflow() throws Exception {
        // Register new recruiter, create company, post job
        Response regRec = request("POST", "/register", null, form(
                "name", "New Recruiter", "email", "newrec@smarthire.test",
                "password", "Pass1234", "confirmPassword", "Pass1234", "role", "RECRUITER"));
        assertEquals(302, regRec.status);
        String newRecCookie = regRec.cookie;

        Response comp = request("POST", "/company-profile", newRecCookie, form(
                "companyName", "NewCo", "industry", "Software", "location", "Remote"));
        assertEquals(302, comp.status);

        String deadline = LocalDate.now().plusDays(15).toString();
        Response postJob = request("POST", "/post-job", newRecCookie, form(
                "title", "Cloud Architect", "description", "Build cloud services",
                "location", "Remote", "salaryMin", "110000", "salaryMax", "150000",
                "jobType", "REMOTE", "applicationDeadline", deadline, "skills", "1"));
        assertEquals(302, postJob.status);
        assertEquals("/my-jobs", postJob.location);

        // Cross-recruiter isolation: new recruiter cannot view or close TechCorp's job #1
        assertEquals(403, request("GET", "/applicants?jobId=1", newRecCookie, null).status);
        request("POST", "/my-jobs", newRecCookie, form("action", "close", "jobId", "1"));
        assertTrue(request("GET", "/my-jobs", newRecCookie, null).body.contains("Access denied"));

        // Jane applies to Job #1 so recruiter compares two candidates (John 80.0% vs Jane 20.0%)
        String janeCookie = login("jane@smarthire.test", "Password123");
        Response janeApply = request("POST", "/job-detail", janeCookie, form("jobId", "1", "coverLetter", "Frontend dev exploring Java"));
        assertEquals(302, janeApply.status);

        // TechCorp recruiter reviews Job #1 applicants ranked highest-to-lowest and updates status
        String recCookie = login("recruiter@smarthire.test", "Password123");
        Response apps = request("GET", "/applicants?jobId=1", recCookie, null);
        assertEquals(200, apps.status);
        assertTrue(apps.body.contains("John Candidate"));
        assertTrue(apps.body.contains("80.0%"));
        assertTrue(apps.body.contains("Jane Candidate"));
        assertTrue(apps.body.contains("20.0%"));
        assertTrue(apps.body.indexOf("John Candidate") < apps.body.indexOf("Jane Candidate"));

        Response upd = request("POST", "/applicants", recCookie, form("applicationId", "1", "jobId", "1", "status", "UNDER_REVIEW"));
        assertEquals(302, upd.status);
        assertTrue(request("GET", "/applicants?jobId=1", recCookie, null).body.contains("UNDER_REVIEW"));
    }

    @Test
    void candidateApplyWithdrawAndAdminUserManagementWorkflow() throws Exception {
        String jsCookie = login("john@smarthire.test", "Password123");

        // Apply to Job #2
        Response apply = request("POST", "/job-detail", jsCookie, form("jobId", "2", "coverLetter", "Ready for Python role"));
        assertEquals(302, apply.status);
        assertEquals("/job-detail?id=2", apply.location);

        // Withdraw application #1
        Response withdraw = request("POST", "/applications", jsCookie, form("applicationId", "1"));
        assertEquals(302, withdraw.status);
        assertTrue(request("GET", "/applications", jsCookie, null).body.contains("WITHDRAWN"));

        // Admin user management & admin protection
        String admCookie = login("admin@smarthire.test", "Password123");
        assertEquals(200, request("GET", "/admin/users", admCookie, null).status);
        request("POST", "/admin/users", admCookie, form("userId", "1", "action", "deactivate"));
        assertTrue(request("GET", "/admin/users", admCookie, null).body.contains("cannot be deactivated"));

        request("POST", "/admin/users", admCookie, form("userId", "3", "action", "deactivate"));
        Response inactiveLogin = request("POST", "/login", null, form("email", "john@smarthire.test", "password", "Password123"));
        assertEquals(200, inactiveLogin.status);
        assertTrue(inactiveLogin.body.contains("inactive"));

        request("POST", "/admin/users", admCookie, form("userId", "3", "action", "activate"));
        assertNotNull(login("john@smarthire.test", "Password123"));
    }
}
