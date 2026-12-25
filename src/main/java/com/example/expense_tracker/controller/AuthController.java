package com.example.expense_tracker.controller;

import com.example.expense_tracker.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               @RequestParam String email,
                               Model model) {
        if (userService.existsByUsername(username)) {
            model.addAttribute("error", "Пользователь с таким логином уже существует");
            return "auth/register";
        }
        userService.registerUser(username, password, email);
        return "redirect:/login?success";
    }

    @GetMapping("/forgot-password")
    public String showForgotPasswordForm() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String processForgotPassword(@RequestParam String email,
                                        jakarta.servlet.http.HttpServletRequest request,
                                        Model model) {
        try {
            String siteURL = request.getRequestURL().toString().replace(request.getServletPath(), "");
            userService.createPasswordResetTokenForUser(email, siteURL);
            model.addAttribute("success", "Письмо с инструкцией отправлено на вашу почту!");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", "Пользователь с такой почтой не найден");
        } catch (Exception e) {
            model.addAttribute("error", "Ошибка отправки письма. Проверьте настройки почты (см. консоль)");
            System.err.println("ОШИБКА ПОЧТЫ: " + e.getMessage());
        }
        return "auth/forgot-password";
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm(@RequestParam String token, Model model) {
        if (userService.validatePasswordResetToken(token)) {
            model.addAttribute("token", token);
            return "auth/reset-password";
        }
        model.addAttribute("error", "Ссылка недействительна или срок её действия истек");
        return "auth/login";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam String token,
                                       @RequestParam String newPassword,
                                       Model model) {
        if (userService.validatePasswordResetToken(token)) {
            userService.changeUserPassword(token, newPassword);
            return "redirect:/login?passwordReset";
        }
        model.addAttribute("error", "Ошибка сброса пароля");
        return "auth/login";
    }
}