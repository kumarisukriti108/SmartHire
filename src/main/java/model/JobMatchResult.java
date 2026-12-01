package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing an explainable Job Match recommendation for a Job Seeker.
 * Adheres strictly to the match calculation formula:
 * (Matched required skills / Total required job skills) * 100
 */
public class JobMatchResult implements Serializable, Comparable<JobMatchResult> {
    private static final long serialVersionUID = 1L;

    private Job job;
    private String companyName;
    private double matchPercentage;
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private int totalRequiredSkillsCount;
    private int matchedSkillsCount;

    private boolean hasRequiredSkills;
    private boolean hasCandidateSkills;
    private String matchMessage; // Explainable narrative
    private String skillGapRecommendation;
    private boolean alreadyApplied;
    private Application application;

    public JobMatchResult() {}

    public Job getJob() {
        return job;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public String getJobTitle() {
        return job != null ? job.getTitle() : "";
    }

    public String getCompanyName() {
        return companyName != null ? companyName : "SmartHire Partner";
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public double getMatchPercentage() {
        return matchPercentage;
    }

    public void setMatchPercentage(double matchPercentage) {
        this.matchPercentage = matchPercentage;
    }

    public List<String> getMatchedSkills() {
        return matchedSkills != null ? matchedSkills : new ArrayList<>();
    }

    public void setMatchedSkills(List<String> matchedSkills) {
        this.matchedSkills = matchedSkills != null ? matchedSkills : new ArrayList<>();
    }

    public List<String> getMissingSkills() {
        return missingSkills != null ? missingSkills : new ArrayList<>();
    }

    public void setMissingSkills(List<String> missingSkills) {
        this.missingSkills = missingSkills != null ? missingSkills : new ArrayList<>();
    }

    public int getTotalRequiredSkillsCount() {
        return totalRequiredSkillsCount;
    }

    public void setTotalRequiredSkillsCount(int totalRequiredSkillsCount) {
        this.totalRequiredSkillsCount = totalRequiredSkillsCount;
    }

    public int getMatchedSkillsCount() {
        return matchedSkillsCount;
    }

    public void setMatchedSkillsCount(int matchedSkillsCount) {
        this.matchedSkillsCount = matchedSkillsCount;
    }

    public boolean isHasRequiredSkills() {
        return hasRequiredSkills;
    }

    public void setHasRequiredSkills(boolean hasRequiredSkills) {
        this.hasRequiredSkills = hasRequiredSkills;
    }

    public boolean isHasCandidateSkills() {
        return hasCandidateSkills;
    }

    public void setHasCandidateSkills(boolean hasCandidateSkills) {
        this.hasCandidateSkills = hasCandidateSkills;
    }

    public String getMatchMessage() {
        return matchMessage != null ? matchMessage : "";
    }

    public void setMatchMessage(String matchMessage) {
        this.matchMessage = matchMessage;
    }

    public String getSkillGapRecommendation() {
        return skillGapRecommendation != null ? skillGapRecommendation : "";
    }

    public void setSkillGapRecommendation(String skillGapRecommendation) {
        this.skillGapRecommendation = skillGapRecommendation;
    }

    public boolean isAlreadyApplied() {
        return alreadyApplied;
    }

    public void setAlreadyApplied(boolean alreadyApplied) {
        this.alreadyApplied = alreadyApplied;
    }

    public Application getApplication() {
        return application;
    }

    public void setApplication(Application application) {
        this.application = application;
        if (application != null) {
            this.alreadyApplied = true;
        }
    }

    /**
     * Determines whether a numeric match percentage is valid to display.
     * False if the job has no required skills or candidate has no profile skills.
     */
    public boolean isPercentageApplicable() {
        return hasRequiredSkills && hasCandidateSkills;
    }

    public boolean getPercentageApplicable() {
        return isPercentageApplicable();
    }

    @Override
    public int compareTo(JobMatchResult o) {
        if (o == null) return -1;
        // Prioritize applicable percentages
        if (this.isPercentageApplicable() && !o.isPercentageApplicable()) return -1;
        if (!this.isPercentageApplicable() && o.isPercentageApplicable()) return 1;
        // Then sort descending by match percentage
        int cmp = Double.compare(o.matchPercentage, this.matchPercentage);
        if (cmp != 0) return cmp;
        // Secondary sort by matched skill count descending
        return Integer.compare(o.matchedSkillsCount, this.matchedSkillsCount);
    }
}
