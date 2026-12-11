package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

@Controller
public class PasswordController {

    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    public PasswordController(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/marketer/password")
    @Transactional
    public String changePassword(@RequestParam String currentPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 Principal principal,
                                 RedirectAttributes redirect) {
        // The logged-in username is the marketer's email
        User user = entityManager
                .createQuery("select u from User u where lower(u.email) = lower(:email)", User.class)
                .setParameter("email", principal.getName())
                .getSingleResult();

        String error = null;
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            error = "Your current password is not correct.";
        } else if (newPassword.length() < 8) {
            error = "Your new password must be at least 8 characters.";
        } else if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            error = "Your new password is too long.";
        } else if (!newPassword.equals(confirmPassword)) {
            error = "The two new passwords do not match.";
        } else if (newPassword.equals(currentPassword)) {
            error = "Choose a password different from your current one.";
        }

        if (error != null) {
            redirect.addFlashAttribute("error", error);
        } else {
            // The entity is managed, so this is saved when the transaction commits
            user.setPassword(passwordEncoder.encode(newPassword));
            redirect.addFlashAttribute("success", "Password changed.");
        }
        return "redirect:/marketer/dashboard#profile";
    }
}