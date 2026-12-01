package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Notification;
import service.NotificationService;
import util.AuthUtil;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller for user notification center and status management.
 */
@WebServlet("/notifications")
public class NotificationsServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(NotificationsServlet.class.getName());

    private final NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("activePage", "notifications");
        request.setAttribute("pageTitle", "Notification Center");

        int userId = AuthUtil.getCurrentUserId(request);

        try {
            List<Notification> notifications = notificationService.getUserNotifications(userId);
            request.setAttribute("notifications", notifications);
            request.getRequestDispatcher("/WEB-INF/views/jobseeker/notifications.jsp").forward(request, response);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error fetching notifications for userId=" + userId, e);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Error fetching notifications: " + e.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        Integer userId = AuthUtil.getCurrentUserId(request);
        if (userId == null || userId <= 0) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String notifIdParam = request.getParameter("notificationId");
        try {
            if (notifIdParam != null && !notifIdParam.trim().isEmpty()) {
                int notifId = Integer.parseInt(notifIdParam.trim());
                List<Notification> userNotifs = notificationService.getUserNotifications(userId);
                boolean ownsNotification = userNotifs.stream().anyMatch(n -> n.getId() == notifId);
                if (ownsNotification) {
                    notificationService.markAsRead(notifId);
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to mark notification as read: notificationId=" + notifIdParam, e);
        }

        response.sendRedirect(request.getContextPath() + "/notifications");
    }
}
