package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.Withdrawal;
import com.example.jigoe_marketers.service.CommissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/super-admin/withdrawals")
@RequiredArgsConstructor
public class AdminWithdrawalController {

    private final CommissionService commissionService;
    private final WithdrawalRepository withdrawals;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("pending", withdrawals.findByStatusOrderByRequestedAtAsc(Withdrawal.Status.REQUESTED));
        model.addAttribute("history", withdrawals.findByStatusNotOrderByRequestedAtDesc(Withdrawal.Status.REQUESTED));
        return "super-admin/withdrawals";
    }

    @PostMapping("/{id}/paid")
    public String paid(@PathVariable Long id, @RequestParam(required = false) String reference,
                       RedirectAttributes redirect) {
        try {
            commissionService.markPaid(id, reference);
            redirect.addFlashAttribute("success", "Marked as paid.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/withdrawals";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam String reason, RedirectAttributes redirect) {
        try {
            commissionService.reject(id, reason);
            redirect.addFlashAttribute("success", "Withdrawal rejected. The amount is back in the marketer's balance.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/withdrawals";
    }
}