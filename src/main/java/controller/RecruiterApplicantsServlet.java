package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Application;
import model.Company;
import model.Job;
import model.Recruiter;
import model.enums.ApplicationStatus;
import model.enums.UserRole;
import service.ApplicationService;
import service.CompanyService;
import service.JobService;
import service.RecruiterService;
import util.AuthUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller for viewing candidates and updating application statuses.
 */
@WebServlet("/applicants")
public class RecruiterApplicantsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(RecruiterApplicantsServlet.class.getName());

    private final ApplicationService applicationService = new ApplicationService();
    private final JobService jobService = new JobService();
    private final RecruiterService recruiterService = new RecruiterService();
    private final CompanyService companyService = new CompanyService();
    private final service.JobMatchingService jobMatchingService = new service.JobMatchingService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "applicants");
        request.setAttribute("pageTitle", "Candidate Applications");

        int userId = AuthUtil.getCurrentUserId(request);
        UserRole role = AuthUtil.getCurrentRole(request);
        String jobIdParam = request.getParameter("jobId");
        String keyword = request.getParameter("keyword");
        String statusFilter = request.getParameter("status");

        try {
            Recruiter recruiter = recruiterService.getByUserId(userId);
            List<Application> applications = new ArrayList<>();
            List<model.CandidateMatchResult> candidateMatches = new ArrayList<>();

            if (role == UserRole.ADMIN && (recruiter == null)) {
                if (jobIdParam != null && !jobIdParam.trim().isEmpty()) {
                    try {
                        int jobId = Integer.parseInt(jobIdParam.trim());
                        applications = applicationService.getApplicationsByJob(jobId);
                        candidateMatches = jobMatchingService.getCandidateMatchesForJob(jobId);
                    } catch (NumberFormatException e) {
                        request.getSession().setAttribute("applicantsErrorMessage", "Invalid job ID filter.");
                    }
                } else {
                    applications = applicationService.getAllApplications();
                    for (Job job : jobService.getAllJobs()) {
                        candidateMatches.addAll(jobMatchingService.getCandidateMatchesForJob(job.getId()));
                    }
                    java.util.Collections.sort(candidateMatches);
                }
            } else if (recruiter != null) {
                List<Company> list = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
                if (list != null && !list.isEmpty()) {
                    Company company = list.get(0);
                    List<Job> recruiterJobs = jobService.getJobsByCompany(company.getId());
                    if (jobIdParam != null && !jobIdParam.trim().isEmpty()) {
                        try {
                            int jobId = Integer.parseInt(jobIdParam.trim());
                            boolean ownsJob = recruiterJobs.stream().anyMatch(j -> j.getId() == jobId);
                            if (ownsJob) {
                                applications = applicationService.getApplicationsByJob(jobId);
                                candidateMatches = jobMatchingService.getCandidateMatchesForJob(jobId);
                            } else {
                                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                request.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(request, response);
                                return;
                            }
                        } catch (NumberFormatException e) {
                            request.getSession().setAttribute("applicantsErrorMessage", "Invalid job ID filter.");
                        }
                    } else {
                        for (Job job : recruiterJobs) {
                            applications.addAll(applicationService.getApplicationsByJob(job.getId()));
                            candidateMatches.addAll(jobMatchingService.getCandidateMatchesForJob(job.getId()));
                        }
                        java.util.Collections.sort(candidateMatches);
                    }
                }
            }

            if (statusFilter != null && !statusFilter.trim().isEmpty()) {
                String sf = statusFilter.trim().toUpperCase();
                applications = applications.stream()
                        .filter(a -> a.getStatus() != null && a.getStatus().name().equalsIgnoreCase(sf))
                        .toList();
                candidateMatches = candidateMatches.stream()
                        .filter(c -> c.getApplicationStatus() != null && c.getApplicationStatus().equalsIgnoreCase(sf))
                        .toList();
            }

            if (keyword != null && !keyword.trim().isEmpty()) {
                String kw = keyword.trim().toLowerCase();
                candidateMatches = candidateMatches.stream()
                        .filter(c -> (c.getCandidateName() != null && c.getCandidateName().toLowerCase().contains(kw))
                                || (c.getCandidateEmail() != null && c.getCandidateEmail().toLowerCase().contains(kw))
                                || (c.getMatchedSkills() != null && c.getMatchedSkills().stream().anyMatch(s -> s.toLowerCase().contains(kw)))
                                || (c.getMissingSkills() != null && c.getMissingSkills().stream().anyMatch(s -> s.toLowerCase().contains(kw))))
                        .toList();
            }

            request.setAttribute("applications", applications);
            request.setAttribute("candidateMatches", candidateMatches);
            request.setAttribute("selectedJobId", jobIdParam);
            request.getRequestDispatcher("/WEB-INF/views/recruiter/applicants.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error loading applicants for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error loading applicants: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        int userId = AuthUtil.getCurrentUserId(request);
        UserRole role = AuthUtil.getCurrentRole(request);
        String appIdParam = request.getParameter("applicationId");
        String newStatusStr = request.getParameter("status");

        try {
            if (appIdParam == null || appIdParam.trim().isEmpty()) {
                throw new IllegalArgumentException("Application ID is required.");
            }
            if (newStatusStr == null || newStatusStr.trim().isEmpty()) {
                throw new IllegalArgumentException("Application status is required.");
            }
            int appId = Integer.parseInt(appIdParam.trim());
            ApplicationStatus newStatus = ApplicationStatus.valueOf(newStatusStr.trim().toUpperCase());

            Application app = applicationService.getApplicationById(appId);
            if (app == null) {
                throw new IllegalArgumentException("Application #" + appId + " not found.");
            }

            if (role != UserRole.ADMIN) {
                Job job = jobService.getJobById(app.getJobId());
                Recruiter recruiter = recruiterService.getByUserId(userId);
                boolean ownsJob = false;
                if (job != null && recruiter != null) {
                    List<Company> companies = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
                    if (companies != null) {
                        for (Company c : companies) {
                            if (c.getId() == job.getCompanyId()) {
                                ownsJob = true;
                                break;
                            }
                        }
                    }
                }
                if (!ownsJob) {
                    request.getSession().setAttribute("applicantsErrorMessage", "Access denied: you cannot modify applications for another company's job.");
                    response.sendRedirect(request.getContextPath() + "/applicants");
                    return;
                }
            }

            applicationService.updateApplicationStatus(appId, newStatus);
            request.getSession().setAttribute("applicantsSuccessMessage", "Application #" + appId + " status updated to " + newStatus);
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("applicantsErrorMessage", "Invalid application ID.");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to update application status for appId=" + appIdParam, e);
            request.getSession().setAttribute("applicantsErrorMessage", "Failed to update status: " + e.getMessage());
        }

        String redirectUrl = request.getContextPath() + "/applicants";
        String jobIdParam = request.getParameter("jobId");
        if (jobIdParam != null && !jobIdParam.trim().isEmpty()) {
            try {
                int parsedJobId = Integer.parseInt(jobIdParam.trim());
                redirectUrl += "?jobId=" + parsedJobId;
            } catch (NumberFormatException ignored) {}
        }
        response.sendRedirect(redirectUrl);
    }
}
