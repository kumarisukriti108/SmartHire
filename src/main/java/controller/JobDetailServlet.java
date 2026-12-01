package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Application;
import model.Company;
import model.Job;
import model.JobSeeker;
import model.Skill;
import model.enums.UserRole;
import service.*;
import util.AuthUtil;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller handling Job Details view and Application submission.
 */
@WebServlet("/job-detail")
public class JobDetailServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(JobDetailServlet.class.getName());

    private final JobService jobService = new JobService();
    private final CompanyService companyService = new CompanyService();
    private final JobSeekerService jobSeekerService = new JobSeekerService();
    private final ApplicationService applicationService = new ApplicationService();
    private final SkillService skillService = new SkillService();
    private final JobMatchingService jobMatchingService = new JobMatchingService();
    private final dao.JobSeekerSkillsDAOInterface seekerSkillsDAO = new dao.JobSeekerSkillsDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "jobs");
        String idParam = request.getParameter("id");
        if (idParam == null || idParam.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/jobs");
            return;
        }

        int jobId;
        try {
            jobId = Integer.parseInt(idParam.trim());
        } catch (NumberFormatException e) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            request.getRequestDispatcher("/WEB-INF/views/error/404.jsp").forward(request, response);
            return;
        }

        try {
            Job job = (jobId > 0) ? jobService.getJobById(jobId) : null;
            if (job == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                request.getRequestDispatcher("/WEB-INF/views/error/404.jsp").forward(request, response);
                return;
            }

            Company company = companyService.getCompanyById(job.getCompanyId());
            List<Skill> requiredSkills = jobService.getJobSkills(jobId);

            int userId = AuthUtil.getCurrentUserId(request);
            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);

            boolean hasApplied = false;
            Application userApp = null;
            model.JobMatchResult jobMatch = null;
            if (AuthUtil.hasRole(request, UserRole.JOB_SEEKER)) {
                jobMatch = jobMatchingService.getMatchForJobAndUser(jobId, userId);
            }
            if (seeker != null) {
                List<Application> apps = applicationService.getApplicationsByJobSeeker(seeker.getJobSeekerId());
                for (Application app : apps) {
                    if (app.getJobId() == jobId) {
                        hasApplied = true;
                        userApp = app;
                        break;
                    }
                }
            }

            request.setAttribute("pageTitle", job.getTitle());
            request.setAttribute("job", job);
            request.setAttribute("company", company);
            request.setAttribute("requiredSkills", requiredSkills);
            request.setAttribute("hasApplied", hasApplied);
            request.setAttribute("userApp", userApp);
            request.setAttribute("jobMatch", jobMatch);

            request.getRequestDispatcher("/WEB-INF/views/jobseeker/job-detail.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error loading job detail for jobId=" + jobId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error loading job detail: " + e.getMessage());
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

        int userId = AuthUtil.getCurrentUserId(request);
        String jobIdParam = request.getParameter("jobId");
        String coverLetter = request.getParameter("coverLetter");

        int jobId;
        try {
            if (jobIdParam == null || jobIdParam.trim().isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/jobs");
                return;
            }
            jobId = Integer.parseInt(jobIdParam.trim());
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/jobs");
            return;
        }

        if (coverLetter == null || coverLetter.trim().isEmpty()) {
            request.getSession().setAttribute("jobDetailErrorMessage", "Please provide a cover letter before submitting your application.");
            response.sendRedirect(request.getContextPath() + "/job-detail?id=" + jobId);
            return;
        }

        try {
            Job job = jobService.getJobById(jobId);
            if (job == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                request.getRequestDispatcher("/WEB-INF/views/error/404.jsp").forward(request, response);
                return;
            }

            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);
            if (seeker == null) {
                request.getSession().setAttribute("jobDetailErrorMessage", "Please complete your Candidate Profile before applying.");
                response.sendRedirect(request.getContextPath() + "/profile");
                return;
            }

            // Compute explainable skill match percentage from saved MariaDB profile skills
            List<Skill> requiredSkills = jobService.getJobSkills(jobId);
            List<Skill> candidateSkills = seekerSkillsDAO.getSkillsForJobSeeker(seeker.getJobSeekerId());

            model.JobMatchResult matchResult = jobMatchingService.calculateJobMatch(job, requiredSkills, candidateSkills);
            double matchPercentage = matchResult.isPercentageApplicable() ? matchResult.getMatchPercentage() : 0.0;

            applicationService.applyForJob(jobId, seeker.getJobSeekerId(), coverLetter.trim(), matchPercentage);

            request.getSession().setAttribute("jobDetailSuccessMessage", "Application submitted successfully!");
            response.sendRedirect(request.getContextPath() + "/job-detail?id=" + jobId);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to submit application for jobId=" + jobId, e);
            request.getSession().setAttribute("jobDetailErrorMessage", "Failed to submit application: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/job-detail?id=" + jobId);
        }
    }
}
