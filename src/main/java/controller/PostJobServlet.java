package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.*;
import model.enums.JobStatus;
import model.enums.JobType;
import service.CompanyService;
import service.JobService;
import service.RecruiterService;
import service.SkillService;
import util.AuthUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller handling job vacancy posting for recruiters.
 */
@WebServlet("/post-job")
public class PostJobServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(PostJobServlet.class.getName());

    private final JobService jobService = new JobService();
    private final CompanyService companyService = new CompanyService();
    private final RecruiterService recruiterService = new RecruiterService();
    private final SkillService skillService = new SkillService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "post-job");
        request.setAttribute("pageTitle", "Post New Job Vacancy");

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            Recruiter recruiter = recruiterService.getByUserId(userId);
            Company company = null;
            if (recruiter != null) {
                List<Company> list = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
                if (list != null && !list.isEmpty()) {
                    company = list.get(0);
                }
            }
            List<Skill> availableSkills = skillService.getAllSkills();

            request.setAttribute("company", company);
            request.setAttribute("availableSkills", availableSkills);

            request.getRequestDispatcher("/WEB-INF/views/recruiter/post-job.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error preparing post job form for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error preparing post job form: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            Recruiter recruiter = recruiterService.getByUserId(userId);
            Company company = null;
            if (recruiter != null) {
                List<Company> list = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
                if (list != null && !list.isEmpty()) {
                    company = list.get(0);
                }
            }

            if (company == null) {
                request.getSession().setAttribute("postJobErrorMessage", "Please complete your Company Profile before posting job vacancies.");
                response.sendRedirect(request.getContextPath() + "/company-profile");
                return;
            }

            String title = request.getParameter("title");
            String description = request.getParameter("description");
            String salaryMinStr = request.getParameter("salaryMin");
            String salaryMaxStr = request.getParameter("salaryMax");
            String location = request.getParameter("location");
            String jobTypeStr = request.getParameter("jobType");
            String deadlineStr = request.getParameter("applicationDeadline");

            if (title == null || title.trim().isEmpty()) {
                throw new IllegalArgumentException("Job title is required.");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new IllegalArgumentException("Job description is required.");
            }
            if (location == null || location.trim().isEmpty()) {
                throw new IllegalArgumentException("Location is required.");
            }

            double salaryMin;
            double salaryMax;
            try {
                salaryMin = Double.parseDouble(salaryMinStr != null ? salaryMinStr.trim() : "");
                salaryMax = Double.parseDouble(salaryMaxStr != null ? salaryMaxStr.trim() : "");
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Valid minimum and maximum salaries are required.");
            }

            JobType jobType;
            try {
                if (jobTypeStr == null || jobTypeStr.trim().isEmpty()) {
                    throw new IllegalArgumentException("Job type is required.");
                }
                jobType = JobType.valueOf(jobTypeStr.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid job type. Allowed values: FULL_TIME, PART_TIME, INTERNSHIP, REMOTE.");
            }

            LocalDate deadline;
            try {
                if (deadlineStr == null || deadlineStr.trim().isEmpty()) {
                    throw new IllegalArgumentException("Application deadline is required.");
                }
                deadline = LocalDate.parse(deadlineStr.trim());
            } catch (Exception e) {
                throw new IllegalArgumentException("Valid application deadline (YYYY-MM-DD) is required.");
            }

            Job job = new Job(0, company.getId(), title.trim(), description.trim(), location.trim(),
                    salaryMin, salaryMax, jobType, "2+ Years", "Bachelor's Degree", deadline, JobStatus.ACTIVE);

            String[] selectedSkillIds = request.getParameterValues("skills");
            List<Skill> requiredSkills = new ArrayList<>();
            if (selectedSkillIds != null) {
                for (String sId : selectedSkillIds) {
                    try {
                        int skillId = Integer.parseInt(sId);
                        Skill s = skillService.getSkillById(skillId);
                        if (s != null) requiredSkills.add(s);
                    } catch (Exception ignored) {}
                }
            }

            jobService.createJob(job, requiredSkills);

            request.getSession().setAttribute("myJobsSuccessMessage", "Job vacancy '" + title + "' posted successfully!");
            response.sendRedirect(request.getContextPath() + "/my-jobs");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to post job vacancy for userId=" + userId, e);
            request.getSession().setAttribute("postJobErrorMessage", "Failed to post job vacancy: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/post-job");
        }
    }
}
