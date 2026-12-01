package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Company;
import model.Job;
import model.Recruiter;
import model.enums.UserRole;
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
 * Controller for managing recruiter's posted vacancies.
 */
@WebServlet("/my-jobs")
public class RecruiterJobsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(RecruiterJobsServlet.class.getName());

    private final JobService jobService = new JobService();
    private final RecruiterService recruiterService = new RecruiterService();
    private final CompanyService companyService = new CompanyService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "my-jobs");
        request.setAttribute("pageTitle", "My Posted Job Vacancies");

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            Recruiter recruiter = recruiterService.getByUserId(userId);
            List<Job> jobs = new ArrayList<>();
            if (recruiter != null) {
                List<Company> list = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
                if (list != null && !list.isEmpty()) {
                    Company company = list.get(0);
                    jobs = jobService.getJobsByCompany(company.getId());
                }
            }

            request.setAttribute("jobs", jobs);
            request.getRequestDispatcher("/WEB-INF/views/recruiter/my-jobs.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error fetching posted jobs for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error fetching posted jobs: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");
        String jobIdParam = request.getParameter("jobId");
        int userId = AuthUtil.getCurrentUserId(request);
        UserRole role = AuthUtil.getCurrentRole(request);

        try {
            if (jobIdParam == null || jobIdParam.trim().isEmpty()) {
                request.getSession().setAttribute("myJobsErrorMessage", "Job ID is required.");
                response.sendRedirect(request.getContextPath() + "/my-jobs");
                return;
            }
            int jobId = Integer.parseInt(jobIdParam.trim());
            Job job = jobService.getJobById(jobId);
            if (job == null) {
                request.getSession().setAttribute("myJobsErrorMessage", "Job #" + jobId + " not found.");
                response.sendRedirect(request.getContextPath() + "/my-jobs");
                return;
            }

            if (role != UserRole.ADMIN) {
                Recruiter recruiter = recruiterService.getByUserId(userId);
                boolean ownsJob = false;
                if (recruiter != null) {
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
                    request.getSession().setAttribute("myJobsErrorMessage", "Access denied: you do not own Job #" + jobId + ".");
                    response.sendRedirect(request.getContextPath() + "/my-jobs");
                    return;
                }
            }

            if ("close".equals(action)) {
                jobService.closeJob(jobId);
                request.getSession().setAttribute("myJobsSuccessMessage", "Job #" + jobId + " closed successfully.");
            } else if ("delete".equals(action)) {
                jobService.deleteJob(jobId);
                request.getSession().setAttribute("myJobsSuccessMessage", "Job #" + jobId + " deleted successfully.");
            } else {
                request.getSession().setAttribute("myJobsErrorMessage", "Unsupported action.");
            }
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("myJobsErrorMessage", "Invalid Job ID.");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed job action=" + action + " on jobId=" + jobIdParam, e);
            request.getSession().setAttribute("myJobsErrorMessage", "Action failed: " + e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/my-jobs");
    }
}
