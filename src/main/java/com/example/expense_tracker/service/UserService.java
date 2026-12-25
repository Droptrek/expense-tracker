package com.example.expense_tracker.service;

import com.example.expense_tracker.model.User;

public interface UserService {
    void registerUser(String username, String password, String email);
    User findByUsername(String username);
    boolean existsByUsername(String username);

    void changeUsername(String currentUsername, String newUsername);
    void changePassword(String username, String newPassword);
    void deleteUser(String username);
    void createPasswordResetTokenForUser(String email, String siteURL) throws Exception;
    boolean validatePasswordResetToken(String token);
    void changeUserPassword(String token, String newPassword);
}