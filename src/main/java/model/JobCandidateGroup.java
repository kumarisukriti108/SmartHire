package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Composite model representing a posted job and its ranked candidate matches.
 * Designed for clean, readable rendering in recruiter dashboard JSP views.
 */
public class JobCandidateGroup implements Serializable {
    private static final long serialVersionUID = 1L;

    private Job job;
    private List<Skill> requiredSkills = new ArrayList<>();
    private List<CandidateMatchResult> candidates = new ArrayList<>();

    public JobCandidateGroup() {}

    public JobCandidateGroup(Job job, List<Skill> requiredSkills, List<CandidateMatchResult> candidates) {
        this.job = job;
        this.requiredSkills = requiredSkills != null ? requiredSkills : new ArrayList<>();
        this.candidates = candidates != null ? candidates : new ArrayList<>();
    }

    public Job getJob() {
        return job;
    }

    public void setJob(Job job) {
        this.job = job;
    }

    public List<Skill> getRequiredSkills() {
        return requiredSkills != null ? requiredSkills : new ArrayList<>();
    }

    public void setRequiredSkills(List<Skill> requiredSkills) {
        this.requiredSkills = requiredSkills != null ? requiredSkills : new ArrayList<>();
    }

    public List<CandidateMatchResult> getCandidates() {
        return candidates != null ? candidates : new ArrayList<>();
    }

    public void setCandidates(List<CandidateMatchResult> candidates) {
        this.candidates = candidates != null ? candidates : new ArrayList<>();
    }

    public int getCandidateCount() {
        return candidates != null ? candidates.size() : 0;
    }

    public boolean hasCandidates() {
        return candidates != null && !candidates.isEmpty();
    }

    public boolean isHasCandidates() {
        return hasCandidates();
    }

    public boolean getHasCandidates() {
        return hasCandidates();
    }
}
