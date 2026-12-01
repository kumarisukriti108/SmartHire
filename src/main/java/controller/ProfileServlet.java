package controller;

import dao.JobSeekerSkillsDAO;
import dao.JobSeekerSkillsDAOInterface;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.JobSeeker;
import model.Skill;
import model.SkillGapRecommendation;
import model.User;
import model.enums.UserRole;
import model.enums.UserStatus;
import service.JobMatchingService;
import service.JobSeekerService;
import service.SkillService;
import service.UserService;
import util.AuthUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller handling Job Seeker Profile management and candidate skill management.
 * Allows candidates to view, add, edit, and remove skills in their profile.
 */
@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ProfileServlet.class.getName());

    private final JobSeekerService jobSeekerService = new JobSeekerService();
    private final UserService userService = new UserService();
    private final SkillService skillService = new SkillService();
    private final JobMatchingService jobMatchingService = new JobMatchingService();
    private final JobSeekerSkillsDAOInterface jobSeekerSkillsDAO = new JobSeekerSkillsDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.hasRole(request, UserRole.JOB_SEEKER)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(request, response);
            return;
        }

        Integer currentUserId = AuthUtil.getCurrentUserId(request);
        if (currentUserId == null || currentUserId <= 0) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        int userId = currentUserId;

        request.setAttribute("activePage", "profile");
        request.setAttribute("pageTitle", "My Candidate Profile");

        try {
            User user = userService.findUserById(userId);
            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);
            if (seeker == null) {
                seeker = createEmptySeeker(userId, user);
                jobSeekerService.createProfile(seeker);
                seeker = jobSeekerService.getProfileByUserId(userId);
            }

            int profileCompletion = jobSeekerService.calculateProfileCompletion(seeker);

            // Fetch candidate skills against logged-in candidate
            List<Skill> candidateSkills = java.util.Collections.emptyList();
            if (seeker != null && seeker.getJobSeekerId() > 0) {
                candidateSkills = jobSeekerSkillsDAO.getSkillsForJobSeeker(seeker.getJobSeekerId());
            }
            if (candidateSkills.isEmpty()) {
                candidateSkills = jobSeekerSkillsDAO.getSkillsByUserId(userId);
            }
            if (seeker != null) {
                seeker.setSkills(candidateSkills);
            }

            // Format skills CSV string for input field display
            String skillsCsv = candidateSkills.stream()
                    .map(Skill::getSkillName)
                    .collect(java.util.stream.Collectors.joining(", "));

            // Fetch all master catalog skills for the add-skill dropdown
            List<Skill> allMasterSkills = skillService.getAllSkills();
            List<SkillGapRecommendation> skillGapRecommendations = jobMatchingService.getSkillGapRecommendations(userId);

            request.setAttribute("userAccount", user);
            request.setAttribute("jobSeeker", seeker);
            request.setAttribute("profileCompletion", profileCompletion);
            request.setAttribute("candidateSkills", candidateSkills);
            request.setAttribute("skillsCsv", skillsCsv);
            request.setAttribute("allSkills", allMasterSkills);
            request.setAttribute("skillGapRecommendations", skillGapRecommendations);

            request.getRequestDispatcher("/WEB-INF/views/jobseeker/profile.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error loading profile for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error loading profile: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.hasRole(request, UserRole.JOB_SEEKER)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(request, response);
            return;
        }

        Integer currentUserId = AuthUtil.getCurrentUserId(request);
        if (currentUserId == null || currentUserId <= 0) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        int userId = currentUserId;

        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            if (request.getParameter("skills") != null || request.getParameter("skillsCsv") != null) {
                action = "saveSkills";
            } else {
                action = "updateDetails";
            }
        }

        try {
            User user = userService.findUserById(userId);
            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);

            if (seeker == null) {
                seeker = createEmptySeeker(userId, user);
                jobSeekerService.createProfile(seeker);
                // Re-fetch with generated id
                seeker = jobSeekerService.getProfileByUserId(userId);
            }

            int jobSeekerId = (seeker != null) ? seeker.getJobSeekerId() : 0;
            if (jobSeekerId <= 0) {
                seeker = jobSeekerService.getProfileByUserId(userId);
                if (seeker != null) {
                    jobSeekerId = seeker.getJobSeekerId();
                }
            }

            if ("addSkill".equalsIgnoreCase(action)) {
                handleAddSkill(request, jobSeekerId, userId);
            } else if ("removeSkill".equalsIgnoreCase(action)) {
                handleRemoveSkill(request, jobSeekerId, userId);
            } else if ("saveSkills".equalsIgnoreCase(action)
                    || "updateSkillsList".equalsIgnoreCase(action)
                    || "updateSkills".equalsIgnoreCase(action)
                    || "save".equalsIgnoreCase(action)) {
                handleSaveSkills(request, jobSeekerId, userId);
            } else {
                handleUpdateDetails(request, seeker, jobSeekerId, userId);
            }

            response.sendRedirect(request.getContextPath() + "/profile");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to update profile for userId=" + userId + ", action=" + action, e);
            request.getSession().setAttribute("profileErrorMessage", "Failed to update profile: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/profile");
        }
    }

    private void handleAddSkill(HttpServletRequest request, int jobSeekerId, int userId) throws Exception {
        String skillIdParam = request.getParameter("skillId");
        String customSkillName = request.getParameter("newSkillName");
        if (customSkillName == null || customSkillName.trim().isEmpty()) {
            customSkillName = request.getParameter("skills");
        }

        if (jobSeekerId <= 0) {
            request.getSession().setAttribute("profileErrorMessage", "Unable to locate candidate profile for saving skills.");
            return;
        }

        // If user typed multiple comma-separated skills in the custom text box, add each without removing existing skills
        if (customSkillName != null && (customSkillName.contains(",") || customSkillName.contains(";"))) {
            String[] tokens = customSkillName.split("[,;\\n\\r|]+");
            int addedCount = 0;
            for (String token : tokens) {
                String clean = token.trim().replaceAll("\\s+", " ");
                if (clean.isEmpty() || clean.length() > 100) {
                    continue;
                }
                Skill existing = skillService.getSkillByName(clean);
                int sid;
                if (existing != null) {
                    sid = existing.getId();
                } else {
                    Skill newSkill = new Skill(clean);
                    skillService.createSkill(newSkill);
                    sid = newSkill.getId();
                }
                if (sid > 0 && jobSeekerSkillsDAO.addSkillToJobSeeker(jobSeekerId, sid)) {
                    addedCount++;
                }
            }
            if (addedCount > 0) {
                request.getSession().setAttribute("profileSuccessMessage", addedCount + " skill(s) added to your candidate profile!");
            } else {
                request.getSession().setAttribute("profileInfoMessage", "Entered skill(s) are already in your profile or invalid.");
            }
            return;
        }

        int targetSkillId = 0;

        if (skillIdParam != null && !skillIdParam.trim().isEmpty()) {
            try {
                targetSkillId = Integer.parseInt(skillIdParam.trim());
            } catch (NumberFormatException e) {
                request.getSession().setAttribute("profileErrorMessage", "Invalid skill selection.");
                return;
            }
        } else if (customSkillName != null && !customSkillName.trim().isEmpty()) {
            String name = customSkillName.trim().replaceAll("\\s+", " ");
            if (name.length() > 100) {
                request.getSession().setAttribute("profileErrorMessage", "Skill name cannot exceed 100 characters.");
                return;
            }
            Skill existing = skillService.getSkillByName(name);
            if (existing != null) {
                targetSkillId = existing.getId();
            } else {
                Skill newSkill = new Skill(name);
                skillService.createSkill(newSkill);
                targetSkillId = newSkill.getId();
            }
        }

        if (targetSkillId > 0) {
            boolean added = jobSeekerSkillsDAO.addSkillToJobSeeker(jobSeekerId, targetSkillId);
            if (added) {
                request.getSession().setAttribute("profileSuccessMessage", "Skill added to your candidate profile!");
            } else {
                request.getSession().setAttribute("profileInfoMessage", "Skill is already added to your profile.");
            }
        } else {
            request.getSession().setAttribute("profileErrorMessage", "Please select a skill or enter a skill name.");
        }
    }

    private void handleRemoveSkill(HttpServletRequest request, int jobSeekerId, int userId) throws Exception {
        String skillIdParam = request.getParameter("skillId");
        if (jobSeekerId <= 0) {
            request.getSession().setAttribute("profileErrorMessage", "Unable to locate candidate profile.");
            return;
        }
        if (skillIdParam != null && !skillIdParam.trim().isEmpty()) {
            try {
                int skillId = Integer.parseInt(skillIdParam.trim());
                jobSeekerSkillsDAO.removeSkillFromJobSeeker(jobSeekerId, skillId);
                request.getSession().setAttribute("profileSuccessMessage", "Skill removed from your profile.");
            } catch (NumberFormatException e) {
                request.getSession().setAttribute("profileErrorMessage", "Invalid skill ID.");
            }
        }
    }

    private JobSeeker createEmptySeeker(int userId, User user) {
        JobSeeker seeker = new JobSeeker();
        seeker.setId(userId);
        seeker.setStatus(UserStatus.ACTIVE);
        if (user != null) {
            try {
                if (user.getName() != null) seeker.setName(user.getName());
                if (user.getEmail() != null) seeker.setEmail(user.getEmail());
                if (user.getPasswordHash() != null && !user.getPasswordHash().trim().isEmpty()) {
                    seeker.setPasswordHash(user.getPasswordHash());
                }
            } catch (Exception ignored) {}
        }
        return seeker;
    }

    private void handleSaveSkills(HttpServletRequest request, int jobSeekerId, int userId) throws Exception {
        String skillsInput = request.getParameter("skills");
        if (skillsInput == null || skillsInput.trim().isEmpty()) {
            skillsInput = request.getParameter("skillsCsv");
        }
        if (skillsInput == null || skillsInput.trim().isEmpty()) {
            skillsInput = request.getParameter("newSkillName");
        }

        if (skillsInput == null || skillsInput.trim().isEmpty()) {
            request.getSession().setAttribute("profileInfoMessage", "Please enter at least one skill to save.");
            return;
        }

        String[] tokens = skillsInput.split("[,;\\n\\r|]+");
        java.util.List<Integer> skillIds = new java.util.ArrayList<>();
        java.util.Set<String> seenSkillNames = new java.util.HashSet<>();

        for (String token : tokens) {
            String clean = token.trim().replaceAll("\\s+", " ");
            if (clean.isEmpty()) {
                continue;
            }
            if (clean.length() > 100) {
                request.getSession().setAttribute("profileErrorMessage", "Each skill name must be 100 characters or fewer.");
                return;
            }
            String lower = clean.toLowerCase();
            if (seenSkillNames.contains(lower)) {
                continue; // Prevent duplicates
            }
            seenSkillNames.add(lower);

            Skill sk = skillService.getSkillByName(clean);
            if (sk == null) {
                sk = new Skill(clean);
                skillService.createSkill(sk);
            }
            if (sk.getId() > 0 && !skillIds.contains(sk.getId())) {
                skillIds.add(sk.getId());
            }
        }

        if (jobSeekerId > 0) {
            jobSeekerSkillsDAO.setSkillsForJobSeeker(jobSeekerId, skillIds);
        } else if (userId > 0) {
            jobSeekerSkillsDAO.setSkillsByUserId(userId, skillIds);
        }
        request.getSession().setAttribute("profileSuccessMessage", "Skills successfully saved to your profile!");
    }

    private void handleUpdateDetails(HttpServletRequest request, JobSeeker seeker, int jobSeekerId, int userId) throws Exception {
        String phone = request.getParameter("phone");
        String education = request.getParameter("education");
        String experience = request.getParameter("experience");
        String location = request.getParameter("location");
        String bio = request.getParameter("bio");
        String resumePath = request.getParameter("resumePath");

        seeker.setPhone(phone);
        seeker.setEducation(education);
        seeker.setExperience(experience);
        seeker.setLocation(location);
        seeker.setBio(bio);
        seeker.setResumePath(resumePath);

        jobSeekerService.updateProfile(seeker);

        // If skills were also submitted in the candidate information form, persist them!
        String skillsInput = request.getParameter("skills");
        if (skillsInput == null || skillsInput.trim().isEmpty()) {
            skillsInput = request.getParameter("skillsCsv");
        }
        if (skillsInput != null && !skillsInput.trim().isEmpty()) {
            handleSaveSkills(request, jobSeekerId, userId);
        } else {
            request.getSession().setAttribute("profileSuccessMessage", "Candidate details updated successfully!");
        }
    }
}
