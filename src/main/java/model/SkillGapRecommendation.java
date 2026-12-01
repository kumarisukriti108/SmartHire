package model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents an actionable, MariaDB-backed skill-gap recommendation for a Job Seeker,
 * ranked by the number of active jobs requiring that missing skill.
 */
public class SkillGapRecommendation implements Serializable, Comparable<SkillGapRecommendation> {
    private static final long serialVersionUID = 1L;

    private int skillId;
    private String skillName;
    private int demandJobCount;
    private List<String> targetJobTitles = new ArrayList<>();
    private double maxPotentialBoostPct;

    public SkillGapRecommendation() {}

    public SkillGapRecommendation(int skillId, String skillName) {
        this.skillId = skillId;
        this.skillName = skillName;
    }

    public int getSkillId() {
        return skillId;
    }

    public void setSkillId(int skillId) {
        this.skillId = skillId;
    }

    public String getSkillName() {
        return skillName != null ? skillName : "";
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
    }

    public int getDemandJobCount() {
        return demandJobCount;
    }

    public void setDemandJobCount(int demandJobCount) {
        this.demandJobCount = demandJobCount;
    }

    public List<String> getTargetJobTitles() {
        return targetJobTitles != null ? targetJobTitles : new ArrayList<>();
    }

    public void setTargetJobTitles(List<String> targetJobTitles) {
        this.targetJobTitles = targetJobTitles != null ? targetJobTitles : new ArrayList<>();
    }

    public double getMaxPotentialBoostPct() {
        return maxPotentialBoostPct;
    }

    public void setMaxPotentialBoostPct(double maxPotentialBoostPct) {
        this.maxPotentialBoostPct = maxPotentialBoostPct;
    }

    public String getTargetJobsSummary() {
        if (targetJobTitles == null || targetJobTitles.isEmpty()) {
            return "";
        }
        return String.join(", ", targetJobTitles);
    }

    @Override
    public int compareTo(SkillGapRecommendation o) {
        if (o == null) return -1;
        int cmp = Integer.compare(o.demandJobCount, this.demandJobCount);
        if (cmp != 0) return cmp;
        cmp = Double.compare(o.maxPotentialBoostPct, this.maxPotentialBoostPct);
        if (cmp != 0) return cmp;
        return this.getSkillName().compareToIgnoreCase(o.getSkillName());
    }
}
