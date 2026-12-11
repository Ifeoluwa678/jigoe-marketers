package com.example.jigoe_marketers.controller;

import com.example.jigoe_marketers.model.BillingCycle;
import com.example.jigoe_marketers.model.CommissionRecord;
import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.service.CommissionService;
import com.example.jigoe_marketers.service.SchoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.Optional;

@Controller
@RequestMapping("/super-admin/schools")
@RequiredArgsConstructor
public class AdminSchoolController {

    private final SchoolService schools;
    private final CommissionService commissionService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("schools", schools.allSchools());
        return "super-admin/schools";
    }

    // A school's registration form arrived with a referral code
    @PostMapping
    public String register(@RequestParam String schoolName,
                           @RequestParam String referralCode,
                           RedirectAttributes redirect) {
        try {
            Referral referral = schools.registerByCode(referralCode, schoolName);
            redirect.addFlashAttribute("success", "School linked to "
                    + referral.getMarketer().getName() + ". Record its payments below.");
            return "redirect:/super-admin/schools/" + referral.getId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/super-admin/schools";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Referral referral = schools.findSchool(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("referral", referral);
        model.addAttribute("terms", schools.termsFor(referral));
        model.addAttribute("records", schools.recordsFor(referral));
        return "super-admin/school-detail";
    }

    // Scratch cards: send the NEW RUNNING TOTAL of cards bought this term
    @PostMapping("/{id}/cards")
    public String updateCards(@PathVariable Long id,
                              @RequestParam String termLabel,
                              @RequestParam int totalStudents,
                              @RequestParam int cardsSold,
                              @RequestParam BigDecimal cardPrice,
                              RedirectAttributes redirect) {
        try {
            Optional<CommissionRecord> record = commissionService.updateCardsSold(
                    id, termLabel.trim(), totalStudents, cardsSold, cardPrice);
            if (record.isPresent()) {
                CommissionRecord r = record.get();
                redirect.addFlashAttribute("success", "Recorded " + r.getUnits() + " new cards. NGN "
                        + String.format("%,.2f", r.getCommissionAmount())
                        + " commission added for " + r.getMarketer().getName() + ".");
            } else {
                redirect.addFlashAttribute("success", "No new cards since the last update. Student count saved.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/schools/" + id;
    }

    // Subscription: the amount the school actually paid, monthly or per term
    @PostMapping("/{id}/subscription")
    public String recordSubscription(@PathVariable Long id,
                                     @RequestParam String termLabel,
                                     @RequestParam BillingCycle billingCycle,
                                     @RequestParam(required = false) String month,
                                     @RequestParam int totalStudents,
                                     @RequestParam BigDecimal amountPaid,
                                     @RequestParam(required = false) String note,
                                     RedirectAttributes redirect) {
        try {
            CommissionRecord r = commissionService.recordSubscription(
                    id, termLabel.trim(), billingCycle, month, totalStudents, amountPaid, note);
            redirect.addFlashAttribute("success", "Subscription for " + r.getPeriodLabel() + " recorded. NGN "
                    + String.format("%,.2f", r.getCommissionAmount())
                    + " commission added for " + r.getMarketer().getName() + ".");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/super-admin/schools/" + id;
    }
}