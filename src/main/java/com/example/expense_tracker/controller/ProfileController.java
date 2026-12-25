package com.example.expense_tracker.controller;

import com.example.expense_tracker.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public String showProfile(Authentication authentication, Model model) {
        model.addAttribute("username", authentication.getName());
        return "profile/profile";
    }

    @PostMapping("/profile/change-username")
    public String changeUsername(@RequestParam String newUsername,
                                 Authentication authentication,
                                 Model model,
                                 HttpServletRequest request,
                                 HttpServletResponse response) { // Добавили response

        if (newUsername == null || newUsername.isBlank()) {
            model.addAttribute("error", "Логин не может быть пустым");
            model.addAttribute("username", authentication.getName());
            return "profile/profile";
        }
        if (userService.existsByUsername(newUsername)) {
            model.addAttribute("error", "Этот логин уже занят другим пользователем");
            model.addAttribute("username", authentication.getName());
            return "profile/profile";
        }

        userService.changeUsername(authentication.getName(), newUsername);

        new SecurityContextLogoutHandler().logout(request, response, authentication);

        return "redirect:/login?usernameChanged";
    }

    @PostMapping("/profile/change-password")
    public String changePassword(@RequestParam String newPassword,
                                 Authentication authentication,
                                 Model model) {
        if (newPassword == null || newPassword.length() < 4) {
            model.addAttribute("error", "Пароль должен быть не короче 4 символов");
            model.addAttribute("username", authentication.getName());
            return "profile/profile";
        }

        userService.changePassword(authentication.getName(), newPassword);
        model.addAttribute("success", "Пароль успешно изменен!");
        model.addAttribute("username", authentication.getName());
        return "profile/profile";
    }

    @PostMapping("/profile/delete")
    public String deleteAccount(Authentication authentication,
                                HttpServletRequest request,
                                HttpServletResponse response) {

        userService.deleteUser(authentication.getName());

        new SecurityContextLogoutHandler().logout(request, response, authentication);

        return "redirect:/login?accountDeleted";
    }
}