package dao;

import exception.DatabaseException;
import model.Skill;

import java.util.List;
import java.util.Map;

/**
 * Data Access Object Interface for Job Seeker (Candidate) Skills association.
 */
public interface JobSeekerSkillsDAOInterface {

    /**
     * Associates a skill with a job seeker profile.
     *
     * @param jobSeekerId primary key of job_seekers table
     * @param skillId primary key of skills table
     * @return true if linked successfully, false if already mapped
     * @throws DatabaseException if SQL error occurs
     */
    boolean addSkillToJobSeeker(int jobSeekerId, int skillId) throws DatabaseException;

    /**
     * Removes a skill association from a job seeker profile.
     *
     * @param jobSeekerId primary key of job_seekers table
     * @param skillId primary key of skills table
     * @return true if deleted, false otherwise
     * @throws DatabaseException if SQL error occurs
     */
    boolean removeSkillFromJobSeeker(int jobSeekerId, int skillId) throws DatabaseException;

    /**
     * Clears all skills linked to a job seeker profile.
     *
     * @param jobSeekerId primary key of job_seekers table
     * @return true if cleared
     * @throws DatabaseException if SQL error occurs
     */
    boolean removeAllSkillsFromJobSeeker(int jobSeekerId) throws DatabaseException;

    /**
     * Retrieves all skills associated with a job seeker profile by job_seeker_id.
     *
     * @param jobSeekerId primary key of job_seekers table
     * @return list of Skill objects
     * @throws DatabaseException if SQL error occurs
     */
    List<Skill> getSkillsForJobSeeker(int jobSeekerId) throws DatabaseException;

    /**
     * Retrieves all skills associated with a candidate by their user_id.
     * Resolves the job_seeker_id automatically.
     *
     * @param userId user account ID
     * @return list of Skill objects
     * @throws DatabaseException if SQL error occurs
     */
    List<Skill> getSkillsByUserId(int userId) throws DatabaseException;

    /**
     * Atomic replacement of all skills for a job seeker.
     *
     * @param jobSeekerId primary key of job_seekers table
     * @param skillIds list of skill IDs to assign
     * @return true if successful
     * @throws DatabaseException if SQL error occurs
     */
    boolean setSkillsForJobSeeker(int jobSeekerId, List<Integer> skillIds) throws DatabaseException;

    /**
     * Atomic replacement of all skills for a job seeker by user ID.
     *
     * @param userId user account ID of the job seeker
     * @param skillIds list of skill IDs to assign
     * @return true if successful
     * @throws DatabaseException if SQL error occurs
     */
    boolean setSkillsByUserId(int userId, List<Integer> skillIds) throws DatabaseException;

    /**
     * Batch retrieves skills for multiple job seekers in a single query to eliminate N+1 overhead.
     *
     * @param jobSeekerIds list of job seeker IDs
     * @return map of jobSeekerId to List of Skill objects
     * @throws DatabaseException if SQL error occurs
     */
    Map<Integer, List<Skill>> getSkillsForJobSeekers(List<Integer> jobSeekerIds) throws DatabaseException;
}
