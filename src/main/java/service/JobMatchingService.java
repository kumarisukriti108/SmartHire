package service;

import dao.*;
import exception.DatabaseException;
import model.*;
import model.enums.JobStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core Service for Explainable Smart Job Matching System.
 * Calculates transparent skill fit percentage using the formula:
 * (Matched required skills / Total required job skills) * 100
 *
 * Implements strict edge-case validation (no skills in profile, no required skills),
 * batch database query optimization, and role-aware decision support calculations.
 */
public class JobMatchingService {

    private final JobDAOInterface jobDAO;
    private final JobSkillsDAOInterface jobSkillsDAO;
    private final JobSeekerSkillsDAOInterface jobSeekerSkillsDAO;
    private final JobSeekerDAOInterface jobSeekerDAO;
    private final ApplicationDAOInterface applicationDAO;
    private final CompanyDAOInterface companyDAO;
    private final UserDAOInterface userDAO;

    public JobMatchingService() {
        this.jobDAO = new JobDAO();
        this.jobSkillsDAO = new JobSkillsDAO();
        this.jobSeekerSkillsDAO = new JobSeekerSkillsDAO();
        this.jobSeekerDAO = new JobSeekerDAO();
        this.applicationDAO = new ApplicationDAO();
        this.companyDAO = new CompanyDAO();
        this.userDAO = new UserDAO();
    }

    public JobMatchingService(JobDAOInterface jobDAO,
                              JobSkillsDAOInterface jobSkillsDAO,
                              JobSeekerSkillsDAOInterface jobSeekerSkillsDAO,
                              JobSeekerDAOInterface jobSeekerDAO,
                              ApplicationDAOInterface applicationDAO,
                              CompanyDAOInterface companyDAO,
                              UserDAOInterface userDAO) {
        this.jobDAO = jobDAO;
        this.jobSkillsDAO = jobSkillsDAO;
        this.jobSeekerSkillsDAO = jobSeekerSkillsDAO;
        this.jobSeekerDAO = jobSeekerDAO;
        this.applicationDAO = applicationDAO;
        this.companyDAO = companyDAO;
        this.userDAO = userDAO;
    }

    private static class SkillMatchSummary {
        final int totalRequired;
        final boolean hasRequiredSkills;
        final boolean hasCandidateSkills;
        final double matchPercentage;
        final List<String> matchedSkills;
        final List<String> missingSkills;

        SkillMatchSummary(int totalRequired, boolean hasRequiredSkills, boolean hasCandidateSkills,
                          double matchPercentage, List<String> matchedSkills, List<String> missingSkills) {
            this.totalRequired = totalRequired;
            this.hasRequiredSkills = hasRequiredSkills;
            this.hasCandidateSkills = hasCandidateSkills;
            this.matchPercentage = matchPercentage;
            this.matchedSkills = matchedSkills;
            this.missingSkills = missingSkills;
        }
    }

    private SkillMatchSummary evaluateSkillMatch(List<Skill> requiredSkills, List<Skill> candidateSkills) {
        List<String> cleanRequired = cleanSkillNames(requiredSkills);
        Set<String> cleanCandidate = new HashSet<>(cleanSkillNames(candidateSkills));
        int totalRequired = cleanRequired.size();

        if (totalRequired == 0) {
            return new SkillMatchSummary(0, false, !cleanCandidate.isEmpty(), 0.0,
                    Collections.emptyList(), Collections.emptyList());
        }
        if (cleanCandidate.isEmpty()) {
            return new SkillMatchSummary(totalRequired, true, false, 0.0,
                    Collections.emptyList(), cleanRequired);
        }

        Set<String> cleanCandidateLower = new HashSet<>();
        for (String cs : cleanCandidate) {
            cleanCandidateLower.add(cs.toLowerCase());
        }

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String req : cleanRequired) {
            if (cleanCandidateLower.contains(req.toLowerCase())) {
                matched.add(req);
            } else {
                missing.add(req);
            }
        }

        double rawScore = ((double) matched.size() / totalRequired) * 100.0;
        double roundedScore = BigDecimal.valueOf(rawScore)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();

        return new SkillMatchSummary(totalRequired, true, true, roundedScore, matched, missing);
    }

    /**
     * Pure matching calculation comparing required job skills with candidate skills.
     * Adheres strictly to the requirement:
     * Match % = (Matched required skills / Total required job skills) * 100
     *
     * @param job Job entity
     * @param requiredSkills list of skills required by the job posting
     * @param candidateSkills list of skills possessed by the candidate
     * @return JobMatchResult populated with match percentage, matched/missing skills, and narrative explanation
     */
    public JobMatchResult calculateJobMatch(Job job, List<Skill> requiredSkills, List<Skill> candidateSkills) {
        SkillMatchSummary summary = evaluateSkillMatch(requiredSkills, candidateSkills);
        JobMatchResult result = new JobMatchResult();
        result.setJob(job);
        result.setTotalRequiredSkillsCount(summary.totalRequired);
        result.setHasRequiredSkills(summary.hasRequiredSkills);
        result.setHasCandidateSkills(summary.hasCandidateSkills);
        result.setMatchPercentage(summary.matchPercentage);
        result.setMatchedSkills(summary.matchedSkills);
        result.setMissingSkills(summary.missingSkills);
        result.setMatchedSkillsCount(summary.matchedSkills.size());

        if (!summary.hasRequiredSkills) {
            result.setMatchMessage("No specific skills required for this job (General Opportunity)");
            result.setSkillGapRecommendation("No specific skill gaps identified for this general role.");
        } else if (!summary.hasCandidateSkills) {
            result.setMatchMessage("No skills listed on profile. Add skills to view your match percentage.");
            result.setSkillGapRecommendation("Add " + String.join(", ", summary.missingSkills) + " to your profile to unlock compatibility scoring.");
        } else {
            result.setMatchMessage(String.format("%d of %d required skills matched (%.1f%%)",
                    summary.matchedSkills.size(), summary.totalRequired, summary.matchPercentage));
            if (summary.missingSkills.isEmpty()) {
                result.setSkillGapRecommendation("No skill gaps — you satisfy all " + summary.totalRequired + " required skills.");
            } else {
                double gapPct = BigDecimal.valueOf(100.0 - summary.matchPercentage)
                        .setScale(1, RoundingMode.HALF_UP)
                        .doubleValue();
                result.setSkillGapRecommendation("Add " + String.join(", ", summary.missingSkills)
                        + String.format(" to close the gap (+%.1f%% toward 100.0%%).", gapPct));
            }
        }
        return result;
    }

    /**
     * Pure candidate matching calculation for a single applicant against a job.
     *
     * @param candidateName Candidate name
     * @param requiredSkills list of skills required by the job posting
     * @param candidateSkills list of skills possessed by the applicant
     * @return CandidateMatchResult populated with match percentage, matched/missing skills, and narrative explanation
     */
    public CandidateMatchResult calculateCandidateMatch(String candidateName, List<Skill> requiredSkills, List<Skill> candidateSkills) {
        SkillMatchSummary summary = evaluateSkillMatch(requiredSkills, candidateSkills);
        CandidateMatchResult result = new CandidateMatchResult();
        result.setCandidateName(candidateName);
        result.setTotalRequiredSkillsCount(summary.totalRequired);
        result.setHasRequiredSkills(summary.hasRequiredSkills);
        result.setHasCandidateSkills(summary.hasCandidateSkills);
        result.setMatchPercentage(summary.matchPercentage);
        result.setMatchedSkills(summary.matchedSkills);
        result.setMissingSkills(summary.missingSkills);
        result.setMatchedSkillsCount(summary.matchedSkills.size());

        if (!summary.hasRequiredSkills) {
            result.setMatchMessage("No required skills specified for this job");
        } else if (!summary.hasCandidateSkills) {
            result.setMatchMessage("Applicant has no skills listed in their profile");
        } else {
            result.setMatchMessage(String.format("%d of %d required skills matched (%.1f%%)",
                    summary.matchedSkills.size(), summary.totalRequired, summary.matchPercentage));
        }
        return result;
    }

    /**
     * Compiles Smart Job Recommendations for a Job Seeker.
     * Uses batch queries to eliminate repeated round-trips to the database.
     *
     * @param userId user account ID of the job seeker
     * @return List of JobMatchResult objects ranked by match percentage descending
     * @throws DatabaseException if SQL operations fail
     */
    public List<JobMatchResult> getRecommendationsForJobSeeker(int userId) throws DatabaseException {
        List<JobMatchResult> recommendations = new ArrayList<>();

        // 1. Fetch Job Seeker Profile & Skills
        JobSeeker seeker = jobSeekerDAO.findByUserId(userId);
        if (seeker == null) {
            seeker = jobSeekerDAO.findById(userId);
        }

        List<Skill> candidateSkills = (seeker != null && seeker.getJobSeekerId() > 0)
                ? jobSeekerSkillsDAO.getSkillsForJobSeeker(seeker.getJobSeekerId())
                : Collections.emptyList();
        if (candidateSkills.isEmpty()) {
            candidateSkills = jobSeekerSkillsDAO.getSkillsByUserId(userId);
        }

        // 2. Fetch all ACTIVE jobs
        List<Job> activeJobs = jobDAO.searchJobs(null, null, null, JobStatus.ACTIVE);
        if (activeJobs == null || activeJobs.isEmpty()) {
            return recommendations;
        }

        // 3. Batch fetch skills for all active jobs in a single query
        List<Integer> jobIds = activeJobs.stream().map(Job::getId).toList();
        Map<Integer, List<Skill>> jobSkillsMap = jobSkillsDAO.getSkillsForJobs(jobIds);

        // 4. Batch fetch companies for active jobs
        Map<Integer, String> companyMap = loadCompanyNamesMap();

        // 5. Batch fetch candidate's existing applications to flag already-applied jobs
        Map<Integer, Application> userAppsMap = new HashMap<>();
        if (seeker != null) {
            List<Application> userApps = applicationDAO.findByJobSeekerId(seeker.getJobSeekerId());
            if (userApps != null) {
                for (Application app : userApps) {
                    userAppsMap.put(app.getJobId(), app);
                }
            }
        }

        // 6. Calculate matches in memory
        for (Job job : activeJobs) {
            List<Skill> reqSkills = jobSkillsMap.getOrDefault(job.getId(), Collections.emptyList());
            JobMatchResult match = calculateJobMatch(job, reqSkills, candidateSkills);

            match.setCompanyName(companyMap.getOrDefault(job.getCompanyId(), "SmartHire Partner"));

            Application existingApp = userAppsMap.get(job.getId());
            if (existingApp != null) {
                match.setApplication(existingApp);
                match.setAlreadyApplied(true);
            }

            recommendations.add(match);
        }

        // 7. Sort recommendations descending by match percentage
        Collections.sort(recommendations);

        return recommendations;
    }

    /**
     * Compiles candidate matches for a specific job posting.
     * Ranked strictly descending by match percentage.
     *
     * @param jobId primary key of the job
     * @return List of CandidateMatchResult objects
     * @throws DatabaseException if SQL operations fail
     */
    public List<CandidateMatchResult> getCandidateMatchesForJob(int jobId) throws DatabaseException {
        List<CandidateMatchResult> candidateMatches = new ArrayList<>();

        Job job = jobDAO.findById(jobId);
        if (job == null) {
            return candidateMatches;
        }

        List<Skill> requiredSkills = jobSkillsDAO.getSkillsForJob(jobId);
        List<Application> applications = applicationDAO.findByJobId(jobId);

        if (applications == null || applications.isEmpty()) {
            return candidateMatches;
        }

        // Batch fetch skills for all applicants
        List<Integer> seekerIds = applications.stream().map(Application::getJobSeekerId).distinct().toList();
        Map<Integer, List<Skill>> seekerSkillsMap = jobSeekerSkillsDAO.getSkillsForJobSeekers(seekerIds);

        // Pre-load JobSeeker profiles & users
        Map<Integer, JobSeeker> seekerProfileMap = new HashMap<>();
        for (Integer sId : seekerIds) {
            JobSeeker js = jobSeekerDAO.findById(sId);
            if (js != null) {
                seekerProfileMap.put(sId, js);
            }
        }

        for (Application app : applications) {
            JobSeeker seeker = seekerProfileMap.get(app.getJobSeekerId());
            String candidateName = (seeker != null && seeker.getName() != null && !seeker.getName().trim().isEmpty())
                    ? seeker.getName() : "Candidate #" + app.getJobSeekerId();

            List<Skill> cSkills = seekerSkillsMap.getOrDefault(app.getJobSeekerId(), Collections.emptyList());
            CandidateMatchResult cm = calculateCandidateMatch(candidateName, requiredSkills, cSkills);

            cm.setApplicationId(app.getId());
            cm.setJobId(job.getId());
            cm.setJobTitle(job.getTitle());
            cm.setCandidateId(app.getJobSeekerId());
            cm.setApplicationStatus(app.getStatus() != null ? app.getStatus().name() : "APPLIED");
            if (seeker != null) {
                cm.setUserId(seeker.getId());
                cm.setCandidateEmail(seeker.getEmail());
                cm.setCandidateLocation(seeker.getLocation());
            }

            candidateMatches.add(cm);
        }

        // Sort descending by match percentage
        Collections.sort(candidateMatches);

        return candidateMatches;
    }

    /**
     * Compiles candidate matches for all posted jobs of a recruiter's company.
     * Used for the recruiter dashboard candidate matching section.
     *
     * @param recruiterId primary key of recruiter
     * @return List of JobCandidateGroup objects
     * @throws DatabaseException if SQL operations fail
     */
    public List<JobCandidateGroup> getCandidateMatchesForRecruiter(int recruiterId) throws DatabaseException {
        List<JobCandidateGroup> groups = new ArrayList<>();

        List<Company> companies = companyDAO.findByRecruiterId(recruiterId);
        if (companies == null || companies.isEmpty()) {
            return groups;
        }

        Company company = companies.get(0);
        List<Job> recruiterJobs = jobDAO.findByCompanyId(company.getId());
        if (recruiterJobs == null || recruiterJobs.isEmpty()) {
            return groups;
        }

        // Batch fetch skills for all recruiter jobs
        List<Integer> jobIds = recruiterJobs.stream().map(Job::getId).toList();
        Map<Integer, List<Skill>> jobSkillsMap = jobSkillsDAO.getSkillsForJobs(jobIds);

        // For each job, assemble candidate matches
        for (Job job : recruiterJobs) {
            List<Skill> reqSkills = jobSkillsMap.getOrDefault(job.getId(), Collections.emptyList());
            List<CandidateMatchResult> candidates = getCandidateMatchesForJob(job.getId());

            groups.add(new JobCandidateGroup(job, reqSkills, candidates));
        }

        return groups;
    }

    /**
     * Computes explainable skill match and skill-gap analysis for a single job and candidate user ID.
     */
    public JobMatchResult getMatchForJobAndUser(int jobId, int userId) throws DatabaseException {
        Job job = jobDAO.findById(jobId);
        if (job == null) {
            return null;
        }
        List<Skill> requiredSkills = jobSkillsDAO.getSkillsForJob(jobId);
        List<Skill> candidateSkills = loadCandidateSkills(userId);
        JobMatchResult match = calculateJobMatch(job, requiredSkills, candidateSkills);
        Map<Integer, String> companyMap = loadCompanyNamesMap();
        match.setCompanyName(companyMap.getOrDefault(job.getCompanyId(), "SmartHire Partner"));
        return match;
    }

    /**
     * Computes prioritized skill-gap recommendations across all active MariaDB job listings
     * based on the candidate's currently saved skills.
     */
    public List<SkillGapRecommendation> getSkillGapRecommendations(int userId) throws DatabaseException {
        List<SkillGapRecommendation> recommendations = new ArrayList<>();
        List<Job> activeJobs = jobDAO.searchJobs(null, null, null, JobStatus.ACTIVE);
        if (activeJobs == null || activeJobs.isEmpty()) {
            return recommendations;
        }

        List<Skill> candidateSkills = loadCandidateSkills(userId);
        Set<String> candidateLower = new HashSet<>();
        for (String name : cleanSkillNames(candidateSkills)) {
            candidateLower.add(name.toLowerCase());
        }

        List<Integer> jobIds = activeJobs.stream().map(Job::getId).toList();
        Map<Integer, List<Skill>> jobSkillsMap = jobSkillsDAO.getSkillsForJobs(jobIds);

        Map<String, SkillGapRecommendation> gapMap = new LinkedHashMap<>();
        for (Job job : activeJobs) {
            List<Skill> reqSkills = jobSkillsMap.getOrDefault(job.getId(), Collections.emptyList());
            if (reqSkills.isEmpty()) continue;

            double perSkillBoost = BigDecimal.valueOf(100.0 / reqSkills.size())
                    .setScale(1, RoundingMode.HALF_UP)
                    .doubleValue();

            Set<String> seenInJob = new HashSet<>();
            for (Skill req : reqSkills) {
                if (req == null || req.getSkillName() == null || req.getSkillName().trim().isEmpty()) continue;
                String cleanName = req.getSkillName().trim();
                String lower = cleanName.toLowerCase();
                if (!seenInJob.add(lower)) continue;
                if (candidateLower.contains(lower)) continue;

                SkillGapRecommendation rec = gapMap.computeIfAbsent(lower, k -> new SkillGapRecommendation(req.getId(), cleanName));
                if (rec.getSkillId() <= 0 && req.getId() > 0) {
                    rec.setSkillId(req.getId());
                }
                rec.setDemandJobCount(rec.getDemandJobCount() + 1);
                if (job.getTitle() != null && !rec.getTargetJobTitles().contains(job.getTitle())) {
                    rec.getTargetJobTitles().add(job.getTitle());
                }
                if (perSkillBoost > rec.getMaxPotentialBoostPct()) {
                    rec.setMaxPotentialBoostPct(perSkillBoost);
                }
            }
        }

        recommendations.addAll(gapMap.values());
        Collections.sort(recommendations);
        return recommendations;
    }

    private List<Skill> loadCandidateSkills(int userId) throws DatabaseException {
        JobSeeker seeker = jobSeekerDAO.findByUserId(userId);
        if (seeker == null) {
            seeker = jobSeekerDAO.findById(userId);
        }
        List<Skill> candidateSkills = (seeker != null && seeker.getJobSeekerId() > 0)
                ? jobSeekerSkillsDAO.getSkillsForJobSeeker(seeker.getJobSeekerId())
                : Collections.emptyList();
        if (candidateSkills.isEmpty()) {
            candidateSkills = jobSeekerSkillsDAO.getSkillsByUserId(userId);
        }
        return candidateSkills;
    }

    private Map<Integer, String> loadCompanyNamesMap() {
        Map<Integer, String> map = new HashMap<>();
        try {
            List<Company> list = companyDAO.findAll();
            if (list != null) {
                for (Company c : list) {
                    map.put(c.getId(), c.getCompanyName());
                }
            }
        } catch (Exception ignored) {}
        return map;
    }

    private List<String> cleanSkillNames(List<Skill> skills) {
        if (skills == null) return Collections.emptyList();
        List<String> clean = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Skill s : skills) {
            if (s != null && s.getSkillName() != null && !s.getSkillName().trim().isEmpty()) {
                String name = s.getSkillName().trim();
                if (seen.add(name.toLowerCase())) {
                    clean.add(name);
                }
            }
        }
        return clean;
    }
}
