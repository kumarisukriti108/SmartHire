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
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class AuthorizationFilterTest {

    private static Tomcat tomcat;
    private static Path tempBaseDir;
    private static String baseUrl;

    @BeforeAll
    static void startServer() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        tempBaseDir = Files.createTempDirectory("smarthire-authz-tomcat");

        tomcat = new Tomcat();
        tomcat.setPort(0);
        tomcat.setBaseDir(tempBaseDir.toAbsolutePath().toString());
        tomcat.getConnector();

        Context ctx = tomcat.addWebapp("", new File("src/main/webapp").getAbsolutePath());
        ctx.setParentClassLoader(AuthorizationFilterTest.class.getClassLoader());
        WebResourceRoot resources = new StandardRoot(ctx);
        resources.addPreResources(new DirResourceSet(resources, "/WEB-INF/classes",
                new File("target/classes").getAbsolutePath(), "/"));
        ctx.setResources(resources);

        tomcat.start();
        int port = tomcat.getConnector().getLocalPort();
        baseUrl = "http://localhost:" + port;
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

    private static HttpURLConnection send(String method, String path, String cookie, String formBody) throws Exception {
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
        return conn;
    }

    private static String login(String email, String password) throws Exception {
        String body = "email=" + URLEncoder.encode(email, StandardCharsets.UTF_8)
                + "&password=" + URLEncoder.encode(password, StandardCharsets.UTF_8);
        HttpURLConnection conn = send("POST", "/login", null, body);
        assertEquals(302, conn.getResponseCode());
        String sc = conn.getHeaderField("Set-Cookie");
        return (sc != null && sc.contains(";")) ? sc.substring(0, sc.indexOf(";")) : sc;
    }

    @Test
    void unauthenticatedRequestsToProtectedRoutesShouldRedirectToLogin() throws Exception {
        String[] protectedRoutes = {
            "/dashboard", "/profile", "/jobs", "/job-detail?id=1", "/applications",
            "/interviews", "/notifications", "/settings", "/company-profile",
            "/post-job", "/my-jobs", "/applicants", "/admin/users", "/admin/reports"
        };
        for (String route : protectedRoutes) {
            HttpURLConnection conn = send("GET", route, null, null);
            assertEquals(302, conn.getResponseCode(), "Expected 302 for " + route);
            assertEquals("/login", conn.getHeaderField("Location"), "Expected /login redirect for " + route);
        }
    }

    @Test
    void jobSeekerShouldReceive403OnRecruiterAndAdminRoutes() throws Exception {
        String jsCookie = login("john@smarthire.test", "Password123");
        for (String route : new String[]{"/company-profile", "/post-job", "/my-jobs", "/applicants", "/admin/users", "/admin/reports"}) {
            HttpURLConnection conn = send("GET", route, jsCookie, null);
            assertEquals(403, conn.getResponseCode(), "Expected 403 for JOB_SEEKER on " + route);
        }
        assertEquals(200, send("GET", "/profile", jsCookie, null).getResponseCode());
        assertEquals(200, send("GET", "/applications", jsCookie, null).getResponseCode());
    }

    @Test
    void recruiterShouldReceive403OnJobSeekerAndAdminRoutes() throws Exception {
        String recCookie = login("recruiter@smarthire.test", "Password123");
        for (String route : new String[]{"/profile", "/applications", "/admin/users", "/admin/jobs", "/admin/settings"}) {
            HttpURLConnection conn = send("GET", route, recCookie, null);
            assertEquals(403, conn.getResponseCode(), "Expected 403 for RECRUITER on " + route);
        }
        HttpURLConnection applyPost = send("POST", "/job-detail", recCookie, "jobId=1&coverLetter=test");
        assertEquals(403, applyPost.getResponseCode());
        assertEquals(200, send("GET", "/post-job", recCookie, null).getResponseCode());
    }

    @Test
    void adminShouldAccessAdminRoutesAndReceive403OnCandidateOnlyRoutes() throws Exception {
        String admCookie = login("admin@smarthire.test", "Password123");
        for (String route : new String[]{"/dashboard", "/admin/users", "/admin/job-seekers", "/admin/recruiters", "/admin/companies", "/admin/jobs", "/admin/applications", "/admin/reports", "/admin/settings"}) {
            HttpURLConnection conn = send("GET", route, admCookie, null);
            assertEquals(200, conn.getResponseCode(), "Expected 200 for ADMIN on " + route);
        }
        assertEquals(403, send("GET", "/profile", admCookie, null).getResponseCode());
        assertEquals(403, send("GET", "/applications", admCookie, null).getResponseCode());
    }
}
