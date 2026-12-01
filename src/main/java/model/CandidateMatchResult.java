package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing an explainable Candidate Match decision-support result for recruiters.
 * Displays applicant match details ranked descending by match percentage.
 */
public class CandidateMatchResult implements Serializable, Comparable<CandidateMatchResult> {
    private static final long serialVersionUID = 1L;

    private int applicationId;
    private int jobId;
    private String jobTitle;
    private int candidateId; // job seeker ID
    private int userId;
    private String candidateName;
    private String candidateEmail;
    private String candidateLocation;
    private String applicationStatus;
    private double matchPercentage;
    private List<String> matchedSkills = new ArrayList<>();
    private List<String> missingSkills = new ArrayList<>();
    private int totalRequiredSkillsCount;
    private int matchedSkillsCount;

    private boolean hasRequiredSkills;
    private boolean hasCandidateSkills;
    private String matchMessage;

    public CandidateMatchResult() {}

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public int getJobId() {
        return jobId;
    }

    public void setJobId(int jobId) {
        this.jobId = jobId;
    }

    public String getJobTitle() {
        return jobTitle != null ? jobTitle : "";
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public int getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(int candidateId) {
        this.candidateId = candidateId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getCandidateName() {
        return candidateName != null ? candidateName : "Candidate #" + candidateId;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }

    public String getCandidateEmail() {
        return candidateEmail != null ? candidateEmail : "";
    }

    public void setCandidateEmail(String candidateEmail) {
        this.candidateEmail = candidateEmail;
    }

    public String getCandidateLocation() {
        return candidateLocation != null ? candidateLocation : "";
    }

    public void setCandidateLocation(String candidateLocation) {
        this.candidateLocation = candidateLocation;
    }

    public String getApplicationStatus() {
        return applicationStatus != null ? applicationStatus : "APPLIED";
    }

    public void setApplicationStatus(String applicationStatus) {
        this.applicationStatus = applicationStatus;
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

    public String getCandidateIdentifier() {
        if (candidateEmail != null && !candidateEmail.trim().isEmpty()) {
            return candidateEmail;
        }
        return "Candidate #" + candidateId;
    }

    public boolean isPercentageApplicable() {
        return hasRequiredSkills && hasCandidateSkills;
    }

    public boolean getPercentageApplicable() {
        return isPercentageApplicable();
    }

    @Override
    public int compareTo(CandidateMatchResult o) {
        if (o == null) return -1;
        // Prioritize applicable percentage comparisons
        if (this.isPercentageApplicable() && !o.isPercentageApplicable()) return -1;
        if (!this.isPercentageApplicable() && o.isPercentageApplicable()) return 1;
        // Sort descending by match percentage
        int cmp = Double.compare(o.matchPercentage, this.matchPercentage);
        if (cmp != 0) return cmp;
        return Integer.compare(o.matchedSkillsCount, this.matchedSkillsCount);
    }
}
