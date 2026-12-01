package service;

import exception.InvalidApplicationException;
import model.Application;
import model.enums.ApplicationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationWorkflowTest {

    private ApplicationService applicationService;
    private JobService jobService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        applicationService = new ApplicationService();
        jobService = new JobService();
    }

    @Test
    void applyAndProgressThroughValidStatusTransitions() throws Exception {
        assertTrue(applicationService.applyForJob(2, 1, "Applying for Python role", 50.0));
        Application created = applicationService.getApplicationsByJobSeeker(1).stream()
                .filter(a -> a.getJobId() == 2)
                .findFirst()
                .orElseThrow();

        assertEquals(ApplicationStatus.APPLIED, created.getStatus());

        assertTrue(applicationService.updateApplicationStatus(created.getId(), ApplicationStatus.UNDER_REVIEW));
        assertTrue(applicationService.updateApplicationStatus(created.getId(), ApplicationStatus.SHORTLISTED));
        assertTrue(applicationService.updateApplicationStatus(created.getId(), ApplicationStatus.INTERVIEW));
        assertTrue(applicationService.updateApplicationStatus(created.getId(), ApplicationStatus.SELECTED));

        Application finalApp = applicationService.getApplicationById(created.getId());
        assertEquals(ApplicationStatus.SELECTED, finalApp.getStatus());

        // Terminal state cannot transition
        assertThrows(InvalidApplicationException.class, () ->
                applicationService.updateApplicationStatus(created.getId(), ApplicationStatus.REJECTED));
    }

    @Test
    void applyShouldRejectDuplicatesAndClosedJobsAndInvalidTransitions() throws Exception {
        // Seeded application already exists for jobId=1, jobSeekerId=1
        assertThrows(InvalidApplicationException.class, () ->
                applicationService.applyForJob(1, 1, "Duplicate", 80.0));

        // Invalid transition: APPLIED -> SELECTED directly
        assertThrows(InvalidApplicationException.class, () ->
                applicationService.updateApplicationStatus(1, ApplicationStatus.SELECTED));

        // Withdraw works from APPLIED
        assertTrue(applicationService.withdrawApplication(1));
        assertEquals(ApplicationStatus.WITHDRAWN, applicationService.getApplicationById(1).getStatus());

        // Closed job cannot accept applications
        jobService.closeJob(2);
        assertThrows(InvalidApplicationException.class, () ->
                applicationService.applyForJob(2, 2, "Closed job", 25.0));
    }
}
