package com.example.jigoe_marketers.config;

import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.model.Role;
import com.example.jigoe_marketers.model.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Creates your super admin account the first time the app starts, if none exists yet.
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${jigoe.admin.name:Super Admin}")
    private String name;

    @Value("${jigoe.admin.email:}")
    private String email;

    @Value("${jigoe.admin.phone:}")
    private String phone;

    @Value("${jigoe.admin.password:}")
    private String password;

    @Override
    public void run(String... args) {
        if (users.existsByRole(Role.SUPERADMIN)) {
            return;
        }
        if (email.isBlank() || phone.isBlank() || password.isBlank()) {
            log.warn("No super admin exists. Set jigoe.admin.email, jigoe.admin.phone and "
                    + "jigoe.admin.password to create one.");
            return;
        }
        User admin = new User();
        admin.setName(name);
        admin.setEmail(email.trim().toLowerCase());
        admin.setPhone(phone.trim());
        admin.setPassword(encoder.encode(password));
        admin.setReferralCode("JGE-ADMIN");
        admin.setRole(Role.SUPERADMIN);
        users.save(admin);
        log.info("Super admin created for {}", admin.getEmail());
    }
}