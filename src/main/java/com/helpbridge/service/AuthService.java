package com.helpbridge.service;

import com.helpbridge.dao.UserDao;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.UserAccount;

/** Checks usernames and passwords. */
public class AuthService {

    private final UserDao userDao = new UserDao();

    public UserAccount login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException("Please enter your username and password.");
        }
        UserDao.Credentials cred = userDao.findCredentials(username.trim())
                .filter(c -> PasswordUtil.matches(c.salt(), password, c.hash()))
                .orElseThrow(() -> new ValidationException("Incorrect username or password."));
        if (!cred.active()) {
            throw new ValidationException("This account has been deactivated. Please contact your administrator.");
        }
        return userDao.findById(cred.userId())
                .orElseThrow(() -> new ValidationException("Account not found."));
    }

    public void changePassword(UserAccount user, String currentPassword, String newPassword, String confirm) {
        UserDao.Credentials cred = userDao.findCredentials(user.getUsername())
                .orElseThrow(() -> new ValidationException("Account not found."));
        if (!PasswordUtil.matches(cred.salt(), currentPassword == null ? "" : currentPassword, cred.hash())) {
            throw new ValidationException("Your current password is incorrect.");
        }
        Validators.password(newPassword);
        Validators.check(newPassword.equals(confirm), "The new passwords do not match.");
        userDao.changePassword(user.getId(), newPassword);
    }
}
