package testutil;

import util.DBUtil;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.Statement;

/**
 * Isolated in-memory H2 (MySQL compatibility mode) test database support.
 * Ensures unit and integration tests never mutate the production MariaDB database.
 */
public final class TestDatabaseSupport {

    public static final String TEST_DB_URL =
            "jdbc:h2:mem:smarthire_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    public static final String TEST_DB_USER = "sa";
    public static final String TEST_DB_PASSWORD = "";

    private TestDatabaseSupport() {}

    public static void useIsolatedTestDatabase() {
        System.setProperty("DB_URL", TEST_DB_URL);
        System.setProperty("DB_USER", TEST_DB_USER);
        System.setProperty("DB_PASSWORD", TEST_DB_PASSWORD);
    }

    public static void resetAndSeedSchema() throws Exception {
        useIsolatedTestDatabase();
        String demoHash = PasswordUtil.hashPassword("Password123");

        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("SET FOREIGN_KEY_CHECKS = 0");
            stmt.execute("DROP TABLE IF EXISTS notifications");
            stmt.execute("DROP TABLE IF EXISTS interviews");
            stmt.execute("DROP TABLE IF EXISTS applications");
            stmt.execute("DROP TABLE IF EXISTS job_seeker_skills");
            stmt.execute("DROP TABLE IF EXISTS job_skills");
            stmt.execute("DROP TABLE IF EXISTS jobs");
            stmt.execute("DROP TABLE IF EXISTS skills");
            stmt.execute("DROP TABLE IF EXISTS companies");
            stmt.execute("DROP TABLE IF EXISTS recruiters");
            stmt.execute("DROP TABLE IF EXISTS job_seekers");
            stmt.execute("DROP TABLE IF EXISTS users");
            stmt.execute("SET FOREIGN_KEY_CHECKS = 1");

            stmt.execute("CREATE TABLE users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(150) NOT NULL UNIQUE, "
                    + "password_hash VARCHAR(255) NOT NULL, "
                    + "role VARCHAR(20) NOT NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                    + ")");

            stmt.execute("CREATE TABLE job_seekers ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL UNIQUE, "
                    + "phone VARCHAR(20), "
                    + "education TEXT, "
                    + "experience TEXT, "
                    + "location VARCHAR(150), "
                    + "bio TEXT, "
                    + "resume_path VARCHAR(255), "
                    + "profile_completion INT DEFAULT 0, "
                    + "CONSTRAINT fk_job_seeker_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE recruiters ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL UNIQUE, "
                    + "phone VARCHAR(20), "
                    + "designation VARCHAR(100), "
                    + "CONSTRAINT fk_recruiter_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE companies ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "recruiter_id INT NOT NULL, "
                    + "company_name VARCHAR(150) NOT NULL, "
                    + "description TEXT, "
                    + "location VARCHAR(150), "
                    + "website VARCHAR(255), "
                    + "industry VARCHAR(100), "
                    + "company_size VARCHAR(50), "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_company_recruiter FOREIGN KEY (recruiter_id) REFERENCES recruiters(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE skills ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "skill_name VARCHAR(100) NOT NULL UNIQUE"
                    + ")");

            stmt.execute("CREATE TABLE jobs ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "company_id INT NOT NULL, "
                    + "title VARCHAR(150) NOT NULL, "
                    + "description TEXT NOT NULL, "
                    + "location VARCHAR(150), "
                    + "salary_min DECIMAL(12,2) DEFAULT 0.00, "
                    + "salary_max DECIMAL(12,2) DEFAULT 0.00, "
                    + "job_type VARCHAR(20) NOT NULL, "
                    + "experience_required VARCHAR(50), "
                    + "education_required VARCHAR(100), "
                    + "application_deadline DATE NOT NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_job_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE job_skills ("
                    + "job_id INT NOT NULL, "
                    + "skill_id INT NOT NULL, "
                    + "PRIMARY KEY (job_id, skill_id), "
                    + "CONSTRAINT fk_job_skills_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE, "
                    + "CONSTRAINT fk_job_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE job_seeker_skills ("
                    + "job_seeker_id INT NOT NULL, "
                    + "skill_id INT NOT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "PRIMARY KEY (job_seeker_id, skill_id), "
                    + "CONSTRAINT fk_seeker_skills_seeker FOREIGN KEY (job_seeker_id) REFERENCES job_seekers(id) ON DELETE CASCADE, "
                    + "CONSTRAINT fk_seeker_skills_skill FOREIGN KEY (skill_id) REFERENCES skills(id) ON DELETE CASCADE"
                    + ")");

            stmt.execute("CREATE TABLE applications ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "job_id INT NOT NULL, "
                    + "job_seeker_id INT NOT NULL, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'APPLIED', "
                    + "match_percentage DECIMAL(5,2) DEFAULT 0.00, "
                    + "cover_letter TEXT, "
                    + "applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT uq_job_seeker_application UNIQUE (job_id, job_seeker_id), "
                    + "CONSTRAINT fk_application_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE RESTRICT, "
                    + "CONSTRAINT fk_application_seeker FOREIGN KEY (job_seeker_id) REFERENCES job_seekers(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE interviews ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "application_id INT NOT NULL, "
                    + "interview_date DATE NOT NULL, "
                    + "interview_time TIME NOT NULL, "
                    + "interview_type VARCHAR(20) NOT NULL, "
                    + "meeting_link VARCHAR(255), "
                    + "location VARCHAR(255), "
                    + "notes TEXT, "
                    + "status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED', "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_interview_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE RESTRICT"
                    + ")");

            stmt.execute("CREATE TABLE notifications ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "user_id INT NOT NULL, "
                    + "title VARCHAR(150) NOT NULL, "
                    + "message TEXT NOT NULL, "
                    + "notification_type VARCHAR(30) NOT NULL, "
                    + "is_read BOOLEAN NOT NULL DEFAULT FALSE, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ")");

            // Seed test users (1=Admin, 2=Recruiter, 3=JobSeeker1, 4=JobSeeker2)
            stmt.execute("INSERT INTO users (name, email, password_hash, role, status) VALUES "
                    + "('Test Admin', 'admin@smarthire.test', '" + demoHash + "', 'ADMIN', 'ACTIVE'), "
                    + "('Test Recruiter', 'recruiter@smarthire.test', '" + demoHash + "', 'RECRUITER', 'ACTIVE'), "
                    + "('John Candidate', 'john@smarthire.test', '" + demoHash + "', 'JOB_SEEKER', 'ACTIVE'), "
                    + "('Jane Candidate', 'jane@smarthire.test', '" + demoHash + "', 'JOB_SEEKER', 'ACTIVE')");

            stmt.execute("INSERT INTO recruiters (user_id, phone, designation) VALUES (2, '+1-555-0192', 'Senior Recruiter')");
            stmt.execute("INSERT INTO job_seekers (user_id, phone, education, experience, location, bio, resume_path, profile_completion) VALUES "
                    + "(3, '+1-555-0101', 'B.S. CS', '3 years Java', 'New York, NY', 'Java backend dev', '/resumes/john.pdf', 100), "
                    + "(4, '+1-555-0102', 'B.S. IT', '2 years Frontend', 'San Francisco, CA', 'Frontend dev', '/resumes/jane.pdf', 100)");

            stmt.execute("INSERT INTO companies (recruiter_id, company_name, description, location, website, industry, company_size) VALUES "
                    + "(1, 'TechCorp Test', 'Cloud engineering', 'San Francisco, CA', 'https://techcorp.test', 'Software', '100-500')");

            stmt.execute("INSERT INTO skills (skill_name) VALUES "
                    + "('Java'), ('SQL'), ('Spring Boot'), ('Git'), ('REST API'), ('Python'), ('HTML'), ('CSS'), ('JavaScript'), ('Docker')");

            // Job 1: Java Developer (Java, SQL, Spring Boot, Git, REST API) -> 5 skills
            // Job 2: Python Developer (Python, SQL, Git, REST API) -> 4 skills
            // Job 3: General Intern (0 required skills)
            stmt.execute("INSERT INTO jobs (company_id, title, description, location, salary_min, salary_max, job_type, experience_required, education_required, application_deadline, status) VALUES "
                    + "(1, 'Java Developer', 'Spring Boot and SQL microservices', 'New York, NY', 90000, 130000, 'FULL_TIME', '2+ Years', 'BS CS', DATEADD('DAY', 30, CURRENT_DATE), 'ACTIVE'), "
                    + "(1, 'Python Developer', 'Backend Python and REST APIs', 'Remote', 85000, 120000, 'REMOTE', '2+ Years', 'BS CS', DATEADD('DAY', 30, CURRENT_DATE), 'ACTIVE'), "
                    + "(1, 'General Intern', 'Entry-level internship', 'Austin, TX', 30000, 45000, 'INTERNSHIP', '0 Years', 'Student', DATEADD('DAY', 30, CURRENT_DATE), 'ACTIVE')");

            stmt.execute("INSERT INTO job_skills (job_id, skill_id) VALUES "
                    + "(1, 1), (1, 2), (1, 3), (1, 4), (1, 5), "
                    + "(2, 6), (2, 2), (2, 4), (2, 5)");

            // John (job_seeker_id=1) has Java(1), SQL(2), Spring Boot(3), Git(4) -> 80% on Job 1, 50% on Job 2
            // Jane (job_seeker_id=2) has HTML(7), CSS(8), JavaScript(9), Git(4) -> 20% on Job 1, 25% on Job 2
            stmt.execute("INSERT INTO job_seeker_skills (job_seeker_id, skill_id) VALUES "
                    + "(1, 1), (1, 2), (1, 3), (1, 4), "
                    + "(2, 7), (2, 8), (2, 9), (2, 4)");

            stmt.execute("INSERT INTO applications (job_id, job_seeker_id, status, match_percentage, cover_letter) VALUES "
                    + "(1, 1, 'APPLIED', 80.00, 'Strong Java background')");

            stmt.execute("INSERT INTO notifications (user_id, title, message, notification_type, is_read) VALUES "
                    + "(3, 'Welcome', 'Welcome to SmartHire', 'GENERAL', FALSE)");
        }
    }
}
