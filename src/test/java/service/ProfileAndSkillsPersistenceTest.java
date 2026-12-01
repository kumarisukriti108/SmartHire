package service;

import dao.JobSeekerSkillsDAO;
import model.JobSeeker;
import model.Skill;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProfileAndSkillsPersistenceTest {

    private JobSeekerService jobSeekerService;
    private JobSeekerSkillsDAO skillsDAO;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        jobSeekerService = new JobSeekerService();
        skillsDAO = new JobSeekerSkillsDAO();
    }

    @Test
    void profileUpdateShouldRecalculateWeightedCompletionAndPersist() throws Exception {
        JobSeeker seeker = jobSeekerService.getProfileByUserId(3);
        assertNotNull(seeker);
        assertEquals(100, jobSeekerService.calculateProfileCompletion(seeker));

        seeker.setResumePath("");
        seeker.setBio("");
        assertTrue(jobSeekerService.updateProfile(seeker));

        JobSeeker reloaded = jobSeekerService.getProfileByUserId(3);
        assertEquals(70, reloaded.getProfileCompletion());
    }

    @Test
    void skillsCrudAndBatchReplacementShouldPersistInDatabase() throws Exception {
        // John (job_seeker_id=1) starts with 4 skills (1,2,3,4)
        List<Skill> initial = skillsDAO.getSkillsForJobSeeker(1);
        assertEquals(4, initial.size());

        // Add REST API (id=5)
        assertTrue(skillsDAO.addSkillToJobSeeker(1, 5));
        // Duplicate add returns false gracefully
        assertFalse(skillsDAO.addSkillToJobSeeker(1, 5));
        assertEquals(5, skillsDAO.getSkillsByUserId(3).size());

        // Remove Git (id=4)
        assertTrue(skillsDAO.removeSkillFromJobSeeker(1, 4));
        assertEquals(4, skillsDAO.getSkillsForJobSeeker(1).size());

        // Batch replace
        assertTrue(skillsDAO.setSkillsForJobSeeker(1, List.of(1, 5, 10)));
        List<String> names = skillsDAO.getSkillsByUserId(3).stream().map(Skill::getSkillName).toList();
        assertEquals(List.of("Docker", "Java", "REST API"), names);

        // Batch lookup map
        Map<Integer, List<Skill>> batch = skillsDAO.getSkillsForJobSeekers(List.of(1, 2));
        assertEquals(3, batch.get(1).size());
        assertEquals(4, batch.get(2).size());
    }
}
