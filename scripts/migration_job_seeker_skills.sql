-- ==============================================================================
-- SmartHire Database Migration: Candidate Skill Relationship (Normalized Many-to-Many)
-- Target RDBMS: MariaDB 10.x/12.x & MySQL 8.0+
-- Description: Creates `job_seeker_skills` table linking `job_seekers` to `skills`
--              with cascading foreign keys and indexes. Safe and non-destructive.
-- ==============================================================================

USE smarthire;

-- 1. Create normalized candidate skills mapping table if not already existing
CREATE TABLE IF NOT EXISTS job_seeker_skills (
    job_seeker_id INT NOT NULL,
    skill_id INT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (job_seeker_id, skill_id),
    CONSTRAINT fk_seeker_skills_seeker FOREIGN KEY (job_seeker_id) REFERENCES job_seekers(id) ON DELETE CASCADE,
    CONSTRAINT fk_seeker_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. Create performance indexes for fast bi-directional joins
CREATE INDEX IF NOT EXISTS idx_seeker_skills_seeker ON job_seeker_skills(job_seeker_id);
CREATE INDEX IF NOT EXISTS idx_seeker_skills_skill ON job_seeker_skills(skill_id);

-- 3. Seed initial skills for demo job seekers based on their existing profile bios
--    John Doe (job_seekers id = 1): Java (1), SQL (4), Spring Boot (8), Git (9)
--    Jane Smith (job_seekers id = 2): HTML (5), CSS (6), JavaScript (7), Git (9)
INSERT IGNORE INTO job_seeker_skills (job_seeker_id, skill_id) VALUES
(1, 1), -- Java
(1, 4), -- SQL
(1, 8), -- Spring Boot
(1, 9), -- Git
(2, 5), -- HTML
(2, 6), -- CSS
(2, 7), -- JavaScript
(2, 9); -- Git
