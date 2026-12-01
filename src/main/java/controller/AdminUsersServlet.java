package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.User;
import model.enums.UserRole;
import service.UserService;
import util.AuthUtil;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Admin Controller for user account management and activation/deactivation.
 */
@WebServlet("/admin/users")
public class AdminUsersServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(AdminUsersServlet.class.getName());

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "admin-users");
        request.setAttribute("pageTitle", "User Accounts Administration");

        try {
            List<User> users = userService.getAllUsers();
            request.setAttribute("users", users);
            request.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error retrieving users list", e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error retrieving users: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String userIdParam = request.getParameter("userId");
        String action = request.getParameter("action");
        Integer currentAdminId = AuthUtil.getCurrentUserId(request);

        try {
            if (userIdParam == null || userIdParam.trim().isEmpty()) {
                request.getSession().setAttribute("adminErrorMessage", "User ID is required.");
                response.sendRedirect(request.getContextPath() + "/admin/users");
                return;
            }
            int userId = Integer.parseInt(userIdParam.trim());
            User targetUser = userService.findUserById(userId);
            if (targetUser == null) {
                request.getSession().setAttribute("adminErrorMessage", "User #" + userId + " does not exist.");
                response.sendRedirect(request.getContextPath() + "/admin/users");
                return;
            }

            if ("activate".equals(action)) {
                userService.activateUser(userId);
                request.getSession().setAttribute("adminSuccessMessage", "User #" + userId + " activated successfully.");
            } else if ("deactivate".equals(action)) {
                if (targetUser.getRole() == UserRole.ADMIN || (currentAdminId != null && currentAdminId == userId)) {
                    request.getSession().setAttribute("adminErrorMessage", "Administrator accounts cannot be deactivated.");
                } else {
                    userService.deactivateUser(userId);
                    request.getSession().setAttribute("adminSuccessMessage", "User #" + userId + " deactivated successfully.");
                }
            } else {
                request.getSession().setAttribute("adminErrorMessage", "Invalid action requested.");
            }
        } catch (NumberFormatException e) {
            request.getSession().setAttribute("adminErrorMessage", "Invalid User ID.");
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to update user status for userId=" + userIdParam, e);
            request.getSession().setAttribute("adminErrorMessage", "Failed to update user status: " + e.getMessage());
        }

        response.sendRedirect(request.getContextPath() + "/admin/users");
    }
}
