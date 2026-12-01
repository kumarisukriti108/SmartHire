package service;

import dao.ApplicationDAO;
import dao.NotificationDAO;
import exception.TransactionException;
import model.Application;
import model.Notification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;
import util.TransactionManager;

import java.sql.PreparedStatement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransactionCommitRollbackTest {

    private ApplicationTransactionService txService;
    private ApplicationDAO applicationDAO;
    private NotificationDAO notificationDAO;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        txService = new ApplicationTransactionService();
        applicationDAO = new ApplicationDAO();
        notificationDAO = new NotificationDAO();
    }

    @Test
    void atomicSubmissionShouldCommitBothApplicationAndNotification() throws Exception {
        int initialApps = applicationDAO.findAll().size();
        int initialNotifs = notificationDAO.findByUserId(3).size();

        Application app = txService.submitApplicationAtomic(2, 1, "Atomic commit test", 50.0, 3);
        assertNotNull(app);
        assertTrue(app.getId() > 0);

        assertEquals(initialApps + 1, applicationDAO.findAll().size());
        List<Notification> notifs = notificationDAO.findByUserId(3);
        assertEquals(initialNotifs + 1, notifs.size());
    }

    @Test
    void forcedForeignKeyFailureShouldRollbackEntireTransaction() throws Exception {
        int initialApps = applicationDAO.findAll().size();
        int initialNotifs = notificationDAO.findAll().size();

        assertThrows(TransactionException.class, () ->
                txService.submitApplicationForcedFailure(2, 1, "Should rollback", 50.0, -999));

        assertEquals(initialApps, applicationDAO.findAll().size(), "Application insert must be rolled back");
        assertEquals(initialNotifs, notificationDAO.findAll().size());
    }

    @Test
    void transactionManagerShouldRollbackWhenSqlThrowsInsideCallback() throws Exception {
        assertThrows(TransactionException.class, () ->
                TransactionManager.executeInTransaction(conn -> {
                    try (PreparedStatement ps = conn.prepareStatement("INSERT INTO skills (skill_name) VALUES (?)")) {
                        ps.setString(1, "TransientSkill");
                        ps.executeUpdate();
                    }
                    throw new RuntimeException("Simulated failure after INSERT");
                }));

        assertNull(new dao.SkillDAO().findByName("TransientSkill"));
    }
}
