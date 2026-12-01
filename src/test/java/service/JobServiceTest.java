package service;

import exception.InvalidJobException;
import model.Job;
import model.Skill;
import model.enums.JobStatus;
import model.enums.JobType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JobServiceTest {

    private JobService jobService;
    private SkillService skillService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        jobService = new JobService();
        skillService = new SkillService();
    }

    @Test
    void createAndSearchJobWithRequiredSkillsShouldPersistAndFilter() throws Exception {
        Skill docker = skillService.getSkillByName("Docker");
        assertNotNull(docker);

        Job newJob = new Job(0, 1, "DevOps Engineer", "Docker and CI/CD pipelines", "Boston, MA",
                95000, 135000, JobType.FULL_TIME, "3+ Years", "B.S.", LocalDate.now().plusDays(20), JobStatus.ACTIVE);

        assertTrue(jobService.createJob(newJob, List.of(docker)));
        assertTrue(newJob.getId() > 0);

        List<Job> keywordResults = jobService.searchJobs("DevOps", null, null, JobStatus.ACTIVE);
        assertEquals(1, keywordResults.size());
        assertEquals("DevOps Engineer", keywordResults.get(0).getTitle());

        List<Skill> jobSkills = jobService.getJobSkills(newJob.getId());
        assertEquals(1, jobSkills.size());
        assertEquals("Docker", jobSkills.get(0).getSkillName());

        List<Job> remoteResults = jobService.searchJobs(null, "Remote", JobType.REMOTE, JobStatus.ACTIVE);
        assertEquals(1, remoteResults.size());
        assertEquals("Python Developer", remoteResults.get(0).getTitle());
    }

    @Test
    void createJobShouldValidateSalariesCompanyAndDeadline() throws Exception {
        Job badDeadline = new Job(0, 1, "Expired", "Desc", "Remote",
                50000, 70000, JobType.REMOTE, "1y", "BS", LocalDate.now().minusDays(1), JobStatus.ACTIVE);
        assertThrows(InvalidJobException.class, () -> jobService.createJob(badDeadline, List.of()));

        Job badCompany = new Job(0, 9999, "NoCompany", "Desc", "Remote",
                50000, 70000, JobType.REMOTE, "1y", "BS", LocalDate.now().plusDays(10), JobStatus.ACTIVE);
        assertThrows(InvalidJobException.class, () -> jobService.createJob(badCompany, List.of()));

        assertThrows(InvalidJobException.class, () ->
                new Job(0, 1, "BadSalary", "Desc", "Remote",
                        100000, 50000, JobType.REMOTE, "1y", "BS", LocalDate.now().plusDays(10), JobStatus.ACTIVE));
    }

    @Test
    void closeAndDeleteJobShouldUpdatePersistence() throws Exception {
        assertTrue(jobService.closeJob(2));
        Job closed = jobService.getJobById(2);
        assertEquals(JobStatus.CLOSED, closed.getStatus());
        assertTrue(jobService.isJobExpired(closed));

        assertTrue(jobService.deleteJob(3));
        assertNull(jobService.getJobById(3));
    }
}
