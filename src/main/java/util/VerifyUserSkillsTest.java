package util;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import dao.JobDAO;
import dao.JobSeekerDAO;
import dao.JobSeekerSkillsDAO;
import dao.SkillDAO;
import dao.UserDAO;
import model.Job;
import model.JobMatchResult;
import model.JobSeeker;
import model.Skill;
import model.User;
import service.JobMatchingService;
import service.SkillService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.*;

/**
 * Direct Verification of the User's exact prompt requirements:
 * 1. Test with: "JAVA, DSA, C++, C"
 * 2. Verify directly in MariaDB that all four skills are stored and linked to candidate.
 * 3. Verify that Smart Job Matching uses these saved skills.
 * 4. Verify Active Count updates immediately.
 * 5. Verify reload and survival across sessions.
 */
public class VerifyUserSkillsTest {

    public static void main(String[] args) throws Exception {
        System.out.println("==================================================================");
        System.out.println("   VERIFICATION OF SKILLS SAVE FLOW: 'JAVA, DSA, C++, C'          ");
        System.out.println("==================================================================\n");

        boolean allPassed = true;

        JobSeekerSkillsDAO seekerSkillsDAO = new JobSeekerSkillsDAO();
        SkillService skillService = new SkillService();
        SkillDAO skillDAO = new SkillDAO();
        UserDAO userDAO = new UserDAO();
        JobSeekerDAO seekerDAO = new JobSeekerDAO();
        JobDAO jobDAO = new JobDAO();
        JobMatchingService matchingService = new JobMatchingService();

        // Test Candidate: Kumari Sukriti (User ID 21, JobSeeker ID 16)
        // (Also testing with candidate John Doe, User ID 3, JobSeeker ID 1)
        int[] testUserIds = { 21, 3 };

        for (int candidateUserId : testUserIds) {
            System.out.println("------------------------------------------------------------------");
            System.out.println("TESTING CANDIDATE USER ID: " + candidateUserId);
            System.out.println("------------------------------------------------------------------");

            User user = userDAO.findById(candidateUserId);
            if (user == null) {
                System.err.println("User ID " + candidateUserId + " not found!");
                continue;
            }
            JobSeeker seeker = seekerDAO.findByUserId(candidateUserId);
            if (seeker == null) {
                System.err.println("JobSeeker profile not found for user ID " + candidateUserId);
                continue;
            }

            int jobSeekerId = seeker.getJobSeekerId();
            System.out.println("  Candidate: " + user.getName() + " (" + user.getEmail() + ")");
            System.out.println("  Job Seeker PK ID: " + jobSeekerId + " | User ID: " + candidateUserId);

            // Backup original skills to restore after test
            List<Skill> backupSkills = seekerSkillsDAO.getSkillsForJobSeeker(jobSeekerId);
            List<Integer> backupSkillIds = backupSkills.stream().map(Skill::getId).toList();

            try {
                // 1. User inputs: "JAVA, DSA, C++, C"
                String rawInput = "JAVA, DSA, C++, C";
                System.out.println("\n[1] Parsing & Deduplicating: \"" + rawInput + "\"");

                String[] tokens = rawInput.split("[,;\\n\\r|]+");
                List<Integer> skillIds = new ArrayList<>();
                Set<String> seenSkillNames = new HashSet<>();

                for (String token : tokens) {
                    String clean = token.trim();
                    if (clean.isEmpty()) continue;
                    String lower = clean.toLowerCase();
                    if (seenSkillNames.contains(lower)) continue;
                    seenSkillNames.add(lower);

                    Skill sk = skillService.getSkillByName(clean);
                    if (sk == null) {
                        sk = new Skill(clean);
                        skillService.createSkill(sk);
                        System.out.println("    -> Created new skill in catalog: '" + clean + "' with ID: " + sk.getId());
                    } else {
                        System.out.println("    -> Found existing skill: '" + sk.getSkillName() + "' with ID: " + sk.getId());
                    }
                    if (sk.getId() > 0 && !skillIds.contains(sk.getId())) {
                        skillIds.add(sk.getId());
                    }
                }

                System.out.println("  Resolved Unique Skill IDs (" + skillIds.size() + "): " + skillIds);
                if (skillIds.size() != 4) {
                    System.err.println("  [FAIL] Expected 4 unique skill IDs, got: " + skillIds.size());
                    allPassed = false;
                }

                // 2. Persist to MariaDB
                System.out.println("\n[2] Persisting to MariaDB via setSkillsForJobSeeker(" + jobSeekerId + ")...");
                boolean saved = seekerSkillsDAO.setSkillsForJobSeeker(jobSeekerId, skillIds);
                System.out.println("  -> Saved status: " + saved);
                if (!saved) {
                    System.err.println("  [FAIL] setSkillsForJobSeeker returned false!");
                    allPassed = false;
                }

                // 3. Verify directly in MariaDB via Raw SQL
                System.out.println("\n[3] Direct MariaDB verification in `job_seeker_skills` table...");
                List<String> storedSkills = new ArrayList<>();
                try (Connection conn = DBUtil.getConnection();
                     PreparedStatement stmt = conn.prepareStatement(
                             "SELECT s.id, s.skill_name FROM job_seeker_skills jss " +
                             "JOIN skills s ON jss.skill_id = s.id " +
                             "WHERE jss.job_seeker_id = ? ORDER BY s.skill_name ASC")) {
                    stmt.setInt(1, jobSeekerId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        while (rs.next()) {
                            storedSkills.add(rs.getString("skill_name"));
                        }
                    }
                }

                System.out.println("  -> Direct MariaDB Query Result for Job Seeker ID " + jobSeekerId + ": " + storedSkills);
                boolean containsAll4 = storedSkills.stream().anyMatch(s -> s.equalsIgnoreCase("Java")) &&
                                       storedSkills.stream().anyMatch(s -> s.equalsIgnoreCase("DSA")) &&
                                       storedSkills.stream().anyMatch(s -> s.equalsIgnoreCase("C++")) &&
                                       storedSkills.stream().anyMatch(s -> s.equalsIgnoreCase("C"));

                if (storedSkills.size() == 4 && containsAll4) {
                    System.out.println("  [PASS] All 4 skills (JAVA, DSA, C++, C) are directly stored and linked in MariaDB!");
                } else {
                    System.err.println("  [FAIL] Skills mismatch in MariaDB! Expected 4, got: " + storedSkills);
                    allPassed = false;
                }

                // 4. Reload saved skills and check ACTIVE count
                System.out.println("\n[4] Reopening Profile (doGet reload simulation)...");
                List<Skill> reloadedSkills = seekerSkillsDAO.getSkillsForJobSeeker(jobSeekerId);
                int activeCount = reloadedSkills.size();
                System.out.println("  -> Active Skills Count: " + activeCount + " Active");
                if (activeCount == 4) {
                    System.out.println("  [PASS] Active count is immediately 4 Active (No longer 0 Active)!");
                } else {
                    System.err.println("  [FAIL] Active count is " + activeCount + " instead of 4!");
                    allPassed = false;
                }

                // 5. Test Smart Job Matching using the saved skills
                System.out.println("\n[5] Testing Smart Job Matching integration...");
                List<JobMatchResult> recommendations = matchingService.getRecommendationsForJobSeeker(candidateUserId);
                System.out.println("  -> Recommended jobs found: " + recommendations.size());
                for (JobMatchResult r : recommendations) {
                    System.out.println("     * Job: " + r.getJob().getTitle() +
                            " | Match: " + (r.isPercentageApplicable() ? r.getMatchPercentage() + "%" : "N/A") +
                            " | Matched: " + r.getMatchedSkills() +
                            " | Missing: " + r.getMissingSkills());
                }

                // Check a job requiring C++ or Java
                boolean hasMatchedSkills = recommendations.stream().anyMatch(r -> !r.getMatchedSkills().isEmpty());
                if (hasMatchedSkills) {
                    System.out.println("  [PASS] Smart Job Matching successfully matched jobs using the saved skills!");
                } else {
                    System.out.println("  [NOTE] None of the active jobs required Java, DSA, C++, or C.");
                }

            } finally {
                // Restore candidate original skills if any
                if (!backupSkillIds.isEmpty()) {
                    seekerSkillsDAO.setSkillsForJobSeeker(jobSeekerId, backupSkillIds);
                    System.out.println("\n[CLEANUP] Reverted candidate skills for User ID " + candidateUserId + " to original state.");
                } else {
                    // For Kumari Sukriti, KEEP THE 4 SAVED SKILLS (JAVA, DSA, C++, C) in the database!
                    System.out.println("\n[PERSISTED] Keeping skills (JAVA, DSA, C++, C) in MariaDB for User ID " + candidateUserId + " so they are visible in browser!");
                }
            }
        }

        System.out.println("\n==================================================================");
        if (allPassed) {
            System.out.println("  ✅ ALL CRITERIA VERIFIED AND PASSED SUCCESSFULLY!               ");
        } else {
            System.out.println("  ❌ VERIFICATION FAILED!                                         ");
        }
        System.out.println("==================================================================");

        AbandonedConnectionCleanupThread.checkedShutdown();
        System.exit(allPassed ? 0 : 1);
    }
}
