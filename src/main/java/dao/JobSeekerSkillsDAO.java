package dao;

import exception.DatabaseException;
import model.Skill;
import util.DBUtil;

import java.sql.*;
import java.util.*;

/**
 * Data Access Object managing `job_seeker_skills` normalized association table.
 * Includes auto-migration self-check to guarantee zero downtime and turnkey execution.
 */
public class JobSeekerSkillsDAO implements JobSeekerSkillsDAOInterface {

    private static volatile boolean tableVerified = false;

    public JobSeekerSkillsDAO() {
        ensureSchemaReady();
    }

    /**
     * Lazily ensures table existence and seeds initial demo mappings if fresh table.
     */
    private static void ensureSchemaReady() {
        if (tableVerified) return;
        synchronized (JobSeekerSkillsDAO.class) {
            if (tableVerified) return;
            try (Connection conn = DBUtil.getConnection()) {
                ensureTableExists(conn);
                tableVerified = true;
            } catch (Exception e) {
                System.err.println("[JobSeekerSkillsDAO] Schema verification note: " + e.getMessage());
            }
        }
    }

    private static void ensureTableExists(Connection conn) {
        String ddl = "CREATE TABLE IF NOT EXISTS job_seeker_skills (" +
                "job_seeker_id INT NOT NULL, " +
                "skill_id INT NOT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "PRIMARY KEY (job_seeker_id, skill_id), " +
                "CONSTRAINT fk_seeker_skills_seeker FOREIGN KEY (job_seeker_id) REFERENCES job_seekers(id) ON DELETE CASCADE, " +
                "CONSTRAINT fk_seeker_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE " +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(ddl);

            // Seed demo mappings if table is empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM job_seeker_skills")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    stmt.execute("INSERT IGNORE INTO job_seeker_skills (job_seeker_id, skill_id) VALUES " +
                            "(1, 1), (1, 4), (1, 8), (1, 9), " + // John Doe: Java, SQL, Spring Boot, Git
                            "(2, 5), (2, 6), (2, 7), (2, 9)");  // Jane Smith: HTML, CSS, JavaScript, Git
                }
            }
        } catch (SQLException ignored) {
            // Table might already exist with constraints or H2 syntax
        }
    }

    private int resolveJobSeekerId(int id, Connection conn) {
        if (id <= 0) return 0;
        // 1. Check if id is already a valid primary key in job_seekers
        String checkSql = "SELECT id FROM job_seekers WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return id;
            }
        } catch (SQLException ignored) {}

        // 2. Only if not found as job_seekers.id, check if id is a user_id
        String userSql = "SELECT id FROM job_seekers WHERE user_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(userSql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException ignored) {}

        return id;
    }

    @Override
    public boolean addSkillToJobSeeker(int jobSeekerId, int skillId) throws DatabaseException {
        try (Connection conn = DBUtil.getConnection()) {
            int actualSeekerId = resolveJobSeekerId(jobSeekerId, conn);
            String sql = "INSERT INTO job_seeker_skills (job_seeker_id, skill_id) VALUES (?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, actualSeekerId);
                stmt.setInt(2, skillId);
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062 || "23000".equals(e.getSQLState()) || "23505".equals(e.getSQLState())) {
                return false;
            }
            throw new DatabaseException("Error linking skill ID " + skillId + " to job seeker ID " + jobSeekerId, e);
        }
    }

    @Override
    public boolean removeSkillFromJobSeeker(int jobSeekerId, int skillId) throws DatabaseException {
        try (Connection conn = DBUtil.getConnection()) {
            int actualSeekerId = resolveJobSeekerId(jobSeekerId, conn);
            String sql = "DELETE FROM job_seeker_skills WHERE job_seeker_id = ? AND skill_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, actualSeekerId);
                stmt.setInt(2, skillId);
                return stmt.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error removing skill ID " + skillId + " from job seeker ID " + jobSeekerId, e);
        }
    }

    @Override
    public boolean removeAllSkillsFromJobSeeker(int jobSeekerId) throws DatabaseException {
        try (Connection conn = DBUtil.getConnection()) {
            int actualSeekerId = resolveJobSeekerId(jobSeekerId, conn);
            String sql = "DELETE FROM job_seeker_skills WHERE job_seeker_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, actualSeekerId);
                return stmt.executeUpdate() >= 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error removing all skills for job seeker ID " + jobSeekerId, e);
        }
    }

    @Override
    public List<Skill> getSkillsForJobSeeker(int jobSeekerId) throws DatabaseException {
        List<Skill> skills = new ArrayList<>();
        if (jobSeekerId <= 0) return skills;
        String sql = "SELECT DISTINCT s.id, s.skill_name FROM skills s " +
                     "JOIN job_seeker_skills jss ON s.id = jss.skill_id " +
                     "WHERE jss.job_seeker_id = ? " +
                     "ORDER BY s.skill_name ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, jobSeekerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Skill skill = new Skill();
                    skill.setId(rs.getInt("id"));
                    skill.setSkillName(rs.getString("skill_name"));
                    skills.add(skill);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error retrieving skills for job seeker ID: " + jobSeekerId, e);
        }
        return skills;
    }

    @Override
    public List<Skill> getSkillsByUserId(int userId) throws DatabaseException {
        List<Skill> skills = new ArrayList<>();
        if (userId <= 0) return skills;
        String sql = "SELECT DISTINCT s.id, s.skill_name FROM skills s " +
                     "JOIN job_seeker_skills jss ON s.id = jss.skill_id " +
                     "JOIN job_seekers js ON js.id = jss.job_seeker_id " +
                     "WHERE js.user_id = ? " +
                     "ORDER BY s.skill_name ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Skill skill = new Skill();
                    skill.setId(rs.getInt("id"));
                    skill.setSkillName(rs.getString("skill_name"));
                    skills.add(skill);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error retrieving skills for user ID: " + userId, e);
        }
        return skills;
    }

    @Override
    public boolean setSkillsForJobSeeker(int jobSeekerId, List<Integer> skillIds) throws DatabaseException {
        if (jobSeekerId <= 0) return false;
        try (Connection conn = DBUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int actualSeekerId = resolveJobSeekerId(jobSeekerId, conn);

                // 1. Clear existing skills
                try (PreparedStatement deleteStmt = conn.prepareStatement("DELETE FROM job_seeker_skills WHERE job_seeker_id = ?")) {
                    deleteStmt.setInt(1, actualSeekerId);
                    deleteStmt.executeUpdate();
                }

                // 2. Insert new skills
                if (skillIds != null && !skillIds.isEmpty()) {
                    String insertSql = "INSERT INTO job_seeker_skills (job_seeker_id, skill_id) VALUES (?, ?)";
                    try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                        for (Integer skillId : skillIds) {
                            if (skillId != null && skillId > 0) {
                                insertStmt.setInt(1, actualSeekerId);
                                insertStmt.setInt(2, skillId);
                                insertStmt.addBatch();
                            }
                        }
                        insertStmt.executeBatch();
                    }
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                try { conn.rollback(); } catch (SQLException ignored) {}
                throw e;
            } finally {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error updating skills batch for job seeker ID: " + jobSeekerId, e);
        }
    }

    @Override
    public boolean setSkillsByUserId(int userId, List<Integer> skillIds) throws DatabaseException {
        if (userId <= 0) return false;
        try (Connection conn = DBUtil.getConnection()) {
            int actualSeekerId = 0;
            String userSql = "SELECT id FROM job_seekers WHERE user_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(userSql)) {
                stmt.setInt(1, userId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        actualSeekerId = rs.getInt(1);
                    }
                }
            }
            if (actualSeekerId <= 0) {
                String insertProfile = "INSERT INTO job_seekers (user_id, profile_completion) VALUES (?, 0)";
                try (PreparedStatement stmt = conn.prepareStatement(insertProfile, Statement.RETURN_GENERATED_KEYS)) {
                    stmt.setInt(1, userId);
                    stmt.executeUpdate();
                    try (ResultSet rs = stmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            actualSeekerId = rs.getInt(1);
                        }
                    }
                }
            }
            if (actualSeekerId > 0) {
                return setSkillsForJobSeeker(actualSeekerId, skillIds);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error setting skills for user ID: " + userId, e);
        }
        return false;
    }

    @Override
    public Map<Integer, List<Skill>> getSkillsForJobSeekers(List<Integer> jobSeekerIds) throws DatabaseException {
        Map<Integer, List<Skill>> result = new HashMap<>();
        if (jobSeekerIds == null || jobSeekerIds.isEmpty()) {
            return result;
        }

        List<Integer> uniqueIds = new ArrayList<>();
        for (Integer id : jobSeekerIds) {
            if (id != null && !result.containsKey(id)) {
                result.put(id, new ArrayList<>());
                uniqueIds.add(id);
            }
        }
        if (uniqueIds.isEmpty()) {
            return result;
        }

        try (Connection conn = DBUtil.getConnection()) {
            Set<Integer> existingSeekerIds = findExistingJobSeekerIds(conn, uniqueIds);
            List<Integer> directIds = new ArrayList<>();
            List<Integer> legacyUserIds = new ArrayList<>();
            for (Integer id : uniqueIds) {
                if (existingSeekerIds.contains(id)) {
                    directIds.add(id);
                } else {
                    legacyUserIds.add(id);
                }
            }

            if (!directIds.isEmpty()) {
                String sql = "SELECT jss.job_seeker_id AS lookup_id, s.id, s.skill_name FROM skills s " +
                        "JOIN job_seeker_skills jss ON s.id = jss.skill_id " +
                        "WHERE jss.job_seeker_id IN (" + buildPlaceholders(directIds.size()) + ") " +
                        "ORDER BY s.skill_name ASC";
                populateSkillMap(conn, sql, directIds, result);
            }

            if (!legacyUserIds.isEmpty()) {
                String fallbackSql = "SELECT js.user_id AS lookup_id, s.id, s.skill_name FROM skills s " +
                        "JOIN job_seeker_skills jss ON s.id = jss.skill_id " +
                        "JOIN job_seekers js ON js.id = jss.job_seeker_id " +
                        "WHERE js.user_id IN (" + buildPlaceholders(legacyUserIds.size()) + ") " +
                        "ORDER BY s.skill_name ASC";
                populateSkillMap(conn, fallbackSql, legacyUserIds, result);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error batch loading skills for job seekers", e);
        }
        return result;
    }

    private Set<Integer> findExistingJobSeekerIds(Connection conn, List<Integer> ids) throws SQLException {
        Set<Integer> existing = new HashSet<>();
        String sql = "SELECT id FROM job_seekers WHERE id IN (" + buildPlaceholders(ids.size()) + ")";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.size(); i++) {
                stmt.setInt(i + 1, ids.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    existing.add(rs.getInt("id"));
                }
            }
        }
        return existing;
    }

    private void populateSkillMap(Connection conn, String sql, List<Integer> ids,
                                  Map<Integer, List<Skill>> result) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.size(); i++) {
                stmt.setInt(i + 1, ids.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int lookupId = rs.getInt("lookup_id");
                    Skill skill = new Skill();
                    skill.setId(rs.getInt("id"));
                    skill.setSkillName(rs.getString("skill_name"));

                    List<Skill> list = result.get(lookupId);
                    if (list != null) {
                        boolean exists = false;
                        for (Skill item : list) {
                            if (item.getId() == skill.getId()) {
                                exists = true;
                                break;
                            }
                        }
                        if (!exists) {
                            list.add(skill);
                        }
                    }
                }
            }
        }
    }

    private String buildPlaceholders(int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append(", ");
            sb.append("?");
        }
        return sb.toString();
    }
}
