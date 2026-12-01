package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Company;
import model.Recruiter;
import model.User;
import model.enums.UserStatus;
import service.CompanyService;
import service.RecruiterService;
import service.UserService;
import util.AuthUtil;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller managing Company Profile for recruiters.
 */
@WebServlet("/company-profile")
public class CompanyProfileServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CompanyProfileServlet.class.getName());

    private final CompanyService companyService = new CompanyService();
    private final RecruiterService recruiterService = new RecruiterService();
    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "company-profile");
        request.setAttribute("pageTitle", "Company Profile");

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

            request.setAttribute("recruiter", recruiter);
            request.setAttribute("company", company);

            request.getRequestDispatcher("/WEB-INF/views/recruiter/company-profile.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error loading company profile for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error loading company profile: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            User user = userService.findUserById(userId);
            Recruiter recruiter = recruiterService.getByUserId(userId);
            if (recruiter == null) {
                recruiter = new Recruiter();
                recruiter.setId(userId);
                recruiter.setStatus(UserStatus.ACTIVE);
                recruiter.setPhone("");
                recruiter.setDesignation("Senior Recruiter");
                if (user != null) {
                    if (user.getName() != null) recruiter.setName(user.getName());
                    if (user.getEmail() != null) recruiter.setEmail(user.getEmail());
                    if (user.getPasswordHash() != null && !user.getPasswordHash().trim().isEmpty()) {
                        recruiter.setPasswordHash(user.getPasswordHash());
                    }
                }
                recruiterService.createRecruiterProfile(recruiter);
                recruiter = recruiterService.getByUserId(userId);
            }

            if (recruiter == null) {
                request.getSession().setAttribute("companyErrorMessage", "Could not locate or create recruiter profile.");
                response.sendRedirect(request.getContextPath() + "/company-profile");
                return;
            }

            String companyName = request.getParameter("companyName");
            String industry = request.getParameter("industry");
            String location = request.getParameter("location");
            String description = request.getParameter("description");
            String website = request.getParameter("website");

            if (companyName == null || companyName.trim().isEmpty()) {
                request.getSession().setAttribute("companyErrorMessage", "Company name is required.");
                response.sendRedirect(request.getContextPath() + "/company-profile");
                return;
            }
            if (industry == null || industry.trim().isEmpty()) {
                request.getSession().setAttribute("companyErrorMessage", "Industry is required.");
                response.sendRedirect(request.getContextPath() + "/company-profile");
                return;
            }
            if (location == null || location.trim().isEmpty()) {
                request.getSession().setAttribute("companyErrorMessage", "Headquarters location is required.");
                response.sendRedirect(request.getContextPath() + "/company-profile");
                return;
            }

            List<Company> list = companyService.getCompanyByRecruiterId(recruiter.getRecruiterId());
            Company company = (list != null && !list.isEmpty()) ? list.get(0) : null;

            if (company == null) {
                company = new Company(0, recruiter.getRecruiterId(), companyName.trim(),
                        description != null ? description.trim() : "",
                        location.trim(),
                        website != null ? website.trim() : "",
                        industry.trim(), "10-50");
                companyService.createCompany(company);
            } else {
                company.setCompanyName(companyName.trim());
                company.setIndustry(industry.trim());
                company.setLocation(location.trim());
                company.setDescription(description != null ? description.trim() : "");
                company.setWebsite(website != null ? website.trim() : "");
                companyService.updateCompany(company);
            }

            request.getSession().setAttribute("companySuccessMessage", "Company profile updated successfully!");
            response.sendRedirect(request.getContextPath() + "/company-profile");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to save company profile for userId=" + userId, e);
            request.getSession().setAttribute("companyErrorMessage", "Failed to save company profile: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/company-profile");
        }
    }
}
