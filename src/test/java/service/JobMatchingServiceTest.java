package service;

import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import testutil.TestDatabaseSupport;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JobMatchingServiceTest {

    private JobMatchingService matchingService;
    private ApplicationService applicationService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabaseSupport.resetAndSeedSchema();
        matchingService = new JobMatchingService();
        applicationService = new ApplicationService();
    }

    @Test
    void pureMatchCalculationShouldFollowExactFormulaAndEdgeCases() throws Exception {
        Job job = new Job();
        job.setId(10);
        job.setTitle("Backend Engineer");

        List<Skill> req = List.of(new Skill(1, "Java"), new Skill(2, "SQL"),
                new Skill(3, "Spring Boot"), new Skill(4, "Git"), new Skill(5, "REST API"));
        List<Skill> cand = List.of(new Skill(1, "java"), new Skill(2, "SQL"),
                new Skill(3, "Spring Boot"), new Skill(4, "Git"));

        JobMatchResult partial = matchingService.calculateJobMatch(job, req, cand);
        assertTrue(partial.isPercentageApplicable());
        assertEquals(80.0, partial.getMatchPercentage());
        assertEquals(4, partial.getMatchedSkillsCount());
        assertEquals(5, partial.getTotalRequiredSkillsCount());
        assertEquals(List.of("REST API"), partial.getMissingSkills());
        assertTrue(partial.getSkillGapRecommendation().contains("REST API"));

        JobMatchResult noReq = matchingService.calculateJobMatch(job, List.of(), cand);
        assertFalse(noReq.isPercentageApplicable());
        assertEquals(0.0, noReq.getMatchPercentage());

        JobMatchResult noCand = matchingService.calculateJobMatch(job, req, List.of());
        assertFalse(noCand.isPercentageApplicable());
        assertEquals(5, noCand.getMissingSkills().size());
    }

    @Test
    void recommendationsAndSkillGapsShouldRankFromDatabase() throws Exception {
        // John (userId=3) has Java, SQL, Spring Boot, Git:
        // Job 1 (5 skills): 4/5 = 80.0% (missing REST API)
        // Job 2 (4 skills): 2/4 = 50.0% (missing Python, REST API)
        // Job 3 (0 skills): N/A
        List<JobMatchResult> recs = matchingService.getRecommendationsForJobSeeker(3);
        assertEquals(3, recs.size());
        assertEquals("Java Developer", recs.get(0).getJobTitle());
        assertEquals(80.0, recs.get(0).getMatchPercentage());
        assertEquals("Python Developer", recs.get(1).getJobTitle());
        assertEquals(50.0, recs.get(1).getMatchPercentage());
        assertEquals("General Intern", recs.get(2).getJobTitle());
        assertFalse(recs.get(2).isPercentageApplicable());

        List<SkillGapRecommendation> gaps = matchingService.getSkillGapRecommendations(3);
        assertFalse(gaps.isEmpty());
        // REST API is missing on both Job 1 and Job 2 (demand=2), Python only on Job 2 (demand=1)
        assertEquals("REST API", gaps.get(0).getSkillName());
        assertEquals(2, gaps.get(0).getDemandJobCount());
    }

    @Test
    void recruiterApplicantsShouldRankBySkillCompatibilityDescending() throws Exception {
        // Jane (job_seeker_id=2) applies to Job 1 -> she only matches Git (1/5 = 20.0%)
        applicationService.applyForJob(1, 2, "Jane applying", 20.0);

        List<CandidateMatchResult> ranked = matchingService.getCandidateMatchesForJob(1);
        assertEquals(2, ranked.size());
        assertEquals("John Candidate", ranked.get(0).getCandidateName());
        assertEquals(80.0, ranked.get(0).getMatchPercentage());
        assertEquals("Jane Candidate", ranked.get(1).getCandidateName());
        assertEquals(20.0, ranked.get(1).getMatchPercentage());
    }

    @Test
    void recruiterComparisonShouldIsolateSkillsWhenJobSeekerIdEqualsAnotherUserId() throws Exception {
        // Register 3rd seeker -> gets job_seekers.id = 3 (same integer as John's users.id = 3)
        UserService userService = new UserService();
        assertTrue(userService.registerUser("Third Candidate", "third@smarthire.test", "Pass1234", "Pass1234", model.enums.UserRole.JOB_SEEKER));
        User registered = userService.loginUser("third@smarthire.test", "Pass1234");
        JobSeekerService seekerService = new JobSeekerService();
        JobSeeker third = seekerService.getProfileByUserId(registered.getId());
        if (third == null) {
            JobSeeker created = new JobSeeker();
            created.setId(registered.getId());
            created.setName(registered.getName());
            created.setEmail(registered.getEmail());
            created.setStatus(model.enums.UserStatus.ACTIVE);
            seekerService.createProfile(created);
            third = seekerService.getProfileByUserId(registered.getId());
        }
        assertNotNull(third);
        assertEquals(3, third.getJobSeekerId());

        // Save only Python (skill id=6) for 3rd seeker; must NOT inherit John's skills (Git, Java, Spring Boot, SQL)
        dao.JobSeekerSkillsDAO skillsDAO = new dao.JobSeekerSkillsDAO();
        assertTrue(skillsDAO.setSkillsForJobSeeker(third.getJobSeekerId(), List.of(6)));

        applicationService.applyForJob(1, third.getJobSeekerId(), "Third applying to Job 1", 0.0);

        List<CandidateMatchResult> ranked = matchingService.getCandidateMatchesForJob(1);
        assertEquals(2, ranked.size());
        assertEquals("John Candidate", ranked.get(0).getCandidateName());
        assertEquals(80.0, ranked.get(0).getMatchPercentage());
        assertEquals("Third Candidate", ranked.get(1).getCandidateName());
        assertEquals(0.0, ranked.get(1).getMatchPercentage());
        assertTrue(ranked.get(1).getMatchedSkills().isEmpty());
        assertEquals(5, ranked.get(1).getMissingSkills().size());
    }
}
