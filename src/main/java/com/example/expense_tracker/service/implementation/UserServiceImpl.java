package com.example.expense_tracker.service.implementation;

import com.example.expense_tracker.model.User;
import com.example.expense_tracker.repository.UserRepository;
import com.example.expense_tracker.service.UserService;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    @Override
    public void registerUser(String username, String password, String email) {
        User user = new User(username, passwordEncoder.encode(password));
        user.setEmail(email);
        userRepository.save(user);
    }

    @Override
    public User findByUsername(String username) {
        return userRepository.findByUsername(username).orElseThrow();
    }

    @Override
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    @Override
    public void changeUsername(String currentUsername, String newUsername) {
        User user = findByUsername(currentUsername);
        user.setUsername(newUsername);
        userRepository.save(user);
    }

    @Override
    public void changePassword(String username, String newPassword) {
        User user = findByUsername(username);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Override
    public void deleteUser(String username) {
        User user = findByUsername(username);
        userRepository.delete(user);
    }

    @Override
    public void createPasswordResetTokenForUser(String email, String siteURL) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь с такой почтой не найден"));

        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setTokenExpiryDate(LocalDateTime.now().plusMinutes(30));
        userRepository.save(user);

        String resetUrl = siteURL + "/reset-password?token=" + token;

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom("expense.tracker.diploma@mail.ru");

        message.setTo(user.getEmail());
        message.setSubject("Восстановление пароля - Трекер расходов");
        message.setText("Здравствуйте!\n\nВы запросили сброс пароля.\n" +
                "Для смены пароля перейдите по ссылке (действует 30 минут):\n" +
                resetUrl + "\n\nЕсли вы не запрашивали сброс, просто проигнорируйте это письмо.");

        mailSender.send(message);
    }

    @Override
    public boolean validatePasswordResetToken(String token) {
        User user = userRepository.findByResetToken(token).orElse(null);
        if (user == null) return false;
        return user.getTokenExpiryDate().isAfter(LocalDateTime.now());
    }

    @Override
    public void changeUserPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Неверный или просроченный токен"));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setTokenExpiryDate(null);
        userRepository.save(user);
    }
}