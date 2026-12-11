package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.User;
import com.example.jigoe_marketers.service.CommissionService;
import com.example.jigoe_marketers.service.DashboardService;
import com.example.jigoe_marketers.service.MarketerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/marketer")
@RequiredArgsConstructor
public class MarketerController {

    private final UserRepository users;
    private final DashboardService dashboard;
    private final CommissionService commissionService;
    private final MarketerService marketers;
    private final WithdrawalRepository withdrawals;

    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        User user = current(auth);
        model.addAttribute("user", user);
        model.addAttribute("dash", dashboard.build(user));
        model.addAttribute("withdrawals", withdrawals.findByMarketerOrderByRequestedAtDesc(user));
        return "marketer/dashboard";
    }

    @PostMapping("/withdraw")
    public String withdraw(Authentication auth, @RequestParam BigDecimal amount, RedirectAttributes redirect) {
        try {
            commissionService.requestWithdrawal(current(auth).getId(), amount);
            redirect.addFlashAttribute("success", "Withdrawal requested. You will be paid once it is processed.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/marketer/dashboard";
    }

    @PostMapping("/bank-details")
    public String bankDetails(Authentication auth, @RequestParam String bankDetails, RedirectAttributes redirect) {
        try {
            marketers.updateBankDetails(current(auth).getId(), bankDetails);
            redirect.addFlashAttribute("success", "Bank details saved.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/marketer/dashboard";
    }

    private User current(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
    }
}