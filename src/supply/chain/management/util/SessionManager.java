package supply.chain.management.util;

import supply.chain.management.model.User;
import supply.chain.management.model.UserRole;

/**
 * Holds the currently authenticated user session.
 */
public final class SessionManager {

    private static User currentUser;

    private SessionManager() {
    }

    public static void login(User user) {
        currentUser = user;
        AppLogger.info("User logged in: " + user.getUsername() + " (" + user.getRole() + ")");
    }

    public static void logout() {
        if (currentUser != null) {
            AppLogger.info("User logged out: " + currentUser.getUsername());
        }
        currentUser = null;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static String getCurrentUsername() {
        return currentUser == null ? "system" : currentUser.getUsername();
    }

    public static UserRole getCurrentRole() {
        return currentUser == null ? null : currentUser.getRole();
    }

    public static boolean isAdmin() {
        return currentUser != null && currentUser.getRole() == UserRole.ADMIN;
    }

    public static boolean isManagerOrAdmin() {
        return currentUser != null &&
                (currentUser.getRole() == UserRole.ADMIN || currentUser.getRole() == UserRole.MANAGER);
    }
}
