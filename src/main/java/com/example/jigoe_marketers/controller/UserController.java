package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.User;
import com.example.jigoe_marketers.model.Withdrawal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

// The marketer dashboard lives in MarketerController
@Controller
@RequiredArgsConstructor
public class UserController {

    private final UserRepository users;
    private final WithdrawalRepository withdrawals;

    @GetMapping("/super-admin/dashboard")
    public String superAdminDashboard(Authentication authentication, Model model) {
        User user = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("pendingWithdrawals",
                withdrawals.findByStatusOrderByRequestedAtAsc(Withdrawal.Status.REQUESTED).size());
        return "super-admin/dashboard";
    }
}