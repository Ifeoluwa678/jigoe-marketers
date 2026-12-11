package com.example.jigoe_marketers.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // After login, send each person to their own dashboard
    @GetMapping("/dashboard")
    public String defaultAfterLogin(Authentication authentication) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if (role.equals("ROLE_SUPERADMIN")) {
                return "redirect:/super-admin/dashboard";
            }
            if (role.equals("ROLE_MARKETER")) {
                return "redirect:/marketer/dashboard";
            }
        }
        return "redirect:/login?error";
    }
}