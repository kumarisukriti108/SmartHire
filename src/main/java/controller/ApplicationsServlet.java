package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Application;
import model.Job;
import model.JobSeeker;
import model.enums.UserRole;
import service.ApplicationService;
import service.JobSeekerService;
import service.JobService;
import util.AuthUtil;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller managing Job Applications for Job Seekers.
 */
@WebServlet("/applications")
public class ApplicationsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ApplicationsServlet.class.getName());

    private final ApplicationService applicationService = new ApplicationService();
    private final JobSeekerService jobSeekerService = new JobSeekerService();
    private final JobService jobService = new JobService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!AuthUtil.hasRole(request, UserRole.JOB_SEEKER)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(request, response);
            return;
        }

        request.setAttribute("activePage", "applications");
        request.setAttribute("pageTitle", "My Submitted Applications");

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);
            List<Application> applications = (seeker != null) 
                    ? applicationService.getApplicationsByJobSeeker(seeker.getJobSeekerId())
                    : List.of();

            Map<Integer, Job> jobMap = new HashMap<>();
            for (Application app : applications) {
                Job job = jobService.getJobById(app.getJobId());
                if (job != null) {
                    jobMap.put(app.getJobId(), job);
                }
            }

            request.setAttribute("applications", applications);
            request.setAttribute("jobMap", jobMap);

            request.getRequestDispatcher("/WEB-INF/views/jobseeker/applications.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error fetching applications for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error fetching applications: " + e.getMessage());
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
        String appIdParam = request.getParameter("applicationId");
        try {
            if (appIdParam == null || appIdParam.trim().isEmpty()) {
                request.getSession().setAttribute("appErrorMessage", "Application ID is required.");
                response.sendRedirect(request.getContextPath() + "/applications");
                return;
            }
            int appId = Integer.parseInt(appIdParam.trim());
            JobSeeker seeker = jobSeekerService.getProfileByUserId(userId);
            Application app = applicationService.getApplicationById(appId);
            if (app == null || seeker == null || app.getJobSeekerId() != seeker.getJobSeekerId()) {
                request.getSession().setAttribute("appErrorMessage", "Application not found or access denied.");
                response.sendRedirect(request.getContextPath() + "/applications");
                return;
            }

            applicationService.withdrawApplication(appId);
            request.getSession().setAttribute("appSuccessMessage", "Application #" + appId + " has been withdrawn.");
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("appErrorMessage", "Invalid application ID.");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to withdraw applicationId=" + appIdParam, e);
            request.getSession().setAttribute("appErrorMessage", "Failed to withdraw application: " + e.getMessage());
        }
        response.sendRedirect(request.getContextPath() + "/applications");
    }
}
