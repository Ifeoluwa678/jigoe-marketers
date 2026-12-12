package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.service.MarketerService;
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
@RequestMapping("/super-admin/marketers")
@RequiredArgsConstructor
public class AdminMarketerController {

    private final MarketerService marketers;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("marketers", marketers.allMarketers());
        return "super-admin/marketers";
    }

    @PostMapping
    public String create(@RequestParam String name,
                         @RequestParam String email,
                         @RequestParam String phone,
                         RedirectAttributes redirect) {
        try {
            MarketerService.CreatedMarketer created = marketers.createMarketer(name, email, phone);
            // Flash attributes show once after the redirect, then disappear
            redirect.addFlashAttribute("createdName", created.marketer().getName());
            redirect.addFlashAttribute("createdEmail", created.marketer().getEmail());
            redirect.addFlashAttribute("createdCode", created.marketer().getReferralCode());
            redirect.addFlashAttribute("createdPassword", created.temporaryPassword());
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/marketers";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            String name = marketers.deleteMarketer(id);
            redirect.addFlashAttribute("success", name + " was deleted.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/marketers";
    }
}