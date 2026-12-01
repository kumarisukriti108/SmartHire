package dao;

import model.*;
import model.enums.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;
import util.DBUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DaoAndJdbcTest {

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
    }

    @Test
    void dbUtilShouldOpenAndCloseConnectionSafely() throws Exception {
        Connection conn = DBUtil.getConnection();
        assertNotNull(conn);
        assertFalse(conn.isClosed());
        DBUtil.closeConnection(conn);
        assertTrue(conn.isClosed());
    }

    @Test
    void preparedStatementsShouldNeutralizeSqlInjectionPayloads() throws Exception {
        UserDAO userDAO = new UserDAO();
        assertNull(userDAO.findByEmail("' OR '1'='1"));
        assertNull(userDAO.findByEmail("john@smarthire.test' OR 1=1 -- "));

        JobDAO jobDAO = new JobDAO();
        List<Job> injected = jobDAO.searchJobs("' OR '1'='1", null, null, JobStatus.ACTIVE);
        assertTrue(injected.isEmpty());
    }

    @Test
    void crudOperationsAcrossDaosShouldPersistAndMapProperly() throws Exception {
        UserDAO userDAO = new UserDAO();
        User john = userDAO.findByEmail("john@smarthire.test");
        assertNotNull(john);
        assertNotNull(john.getCreatedAt());

        CompanyDAO companyDAO = new CompanyDAO();
        Company c = new Company(0, 1, "Acme Labs", "AI tools", "Remote", "https://acme.test", "Tech", "50");
        assertTrue(companyDAO.save(c));
        assertTrue(c.getId() > 0);
        c.setLocation("Seattle, WA");
        assertTrue(companyDAO.update(c));
        assertEquals("Seattle, WA", companyDAO.findById(c.getId()).getLocation());
        assertTrue(companyDAO.delete(c.getId()));

        InterviewDAO interviewDAO = new InterviewDAO();
        Interview iv = new Interview(0, 1, LocalDate.now().plusDays(5), LocalTime.of(10, 30),
                InterviewType.ONLINE, "https://meet.test/abc", null, "Tech screen", InterviewStatus.SCHEDULED);
        assertTrue(interviewDAO.save(iv));
        assertTrue(interviewDAO.updateInterviewStatus(iv.getId(), InterviewStatus.COMPLETED));
        assertEquals(InterviewStatus.COMPLETED, interviewDAO.findById(iv.getId()).getStatus());

        NotificationDAO notificationDAO = new NotificationDAO();
        Notification n = notificationDAO.findByUserId(3).get(0);
        n.setTitle("Updated Welcome");
        n.setRead(true);
        assertTrue(notificationDAO.update(n));
        Notification updatedN = notificationDAO.findById(n.getId());
        assertEquals("Updated Welcome", updatedN.getTitle());
        assertTrue(updatedN.isRead());
    }
}
