package com.aisqlassistant.controller;

import com.aisqlassistant.database.UserDAO;
import com.aisqlassistant.model.User;

/**
 * Thin controller layer between the login/registration UI and the
 * persistence layer, keeping Swing code free of direct DAO calls
 * (separation of UI from business logic).
 */
public class AuthController {

    private final UserDAO userDAO = new UserDAO();
    private User currentUser;

    /** @return null on success, error message otherwise */
    public String register(String username, String password, String confirmPassword) {
        if (!password.equals(confirmPassword)) {
            return "Passwords do not match.";
        }
        return userDAO.register(username, password);
    }

    /** @return true if login succeeded; currentUser is set on success */
    public boolean login(String username, String password) {
        User user = userDAO.login(username, password);
        if (user != null) {
            currentUser = user;
            return true;
        }
        return false;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }
}
