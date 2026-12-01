package dao;

import exception.DatabaseException;
import model.Skill;
import java.util.List;
import java.util.Map;

public interface JobSkillsDAOInterface {
    boolean addSkillToJob(int jobId, int skillId) throws DatabaseException;
    boolean removeSkillFromJob(int jobId, int skillId) throws DatabaseException;
    List<Skill> getSkillsForJob(int jobId) throws DatabaseException;
    Map<Integer, List<Skill>> getSkillsForJobs(List<Integer> jobIds) throws DatabaseException;
    boolean removeAllSkillsFromJob(int jobId) throws DatabaseException;
}
