package com.example.jigoe_marketers.service;

import com.example.jigoe_marketers.dao.CommissionRecordRepository;
import com.example.jigoe_marketers.dao.ReferralRepository;
import com.example.jigoe_marketers.dao.TermActivityRepository;
import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.model.CommissionRecord;
import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.Role;
import com.example.jigoe_marketers.model.TermActivity;
import com.example.jigoe_marketers.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

// What the admin screens need for schools (referrals)
@Service
@RequiredArgsConstructor
public class SchoolService {

    private final UserRepository users;
    private final ReferralRepository referrals;
    private final TermActivityRepository activities;
    private final CommissionRecordRepository commissions;
    private final CommissionService commissionService;

    // A school's form arrived with a referral code: link the school to that marketer
    @Transactional
    public Referral registerByCode(String referralCode, String schoolName) {
        String code = referralCode == null ? "" : referralCode.trim().toUpperCase();
        String school = schoolName == null ? "" : schoolName.trim();
        if (school.isEmpty()) {
            throw new IllegalArgumentException("Enter the school's name");
        }
        User marketer = users.findByReferralCode(code)
                .filter(u -> u.getRole() == Role.MARKETER)
                .orElseThrow(() -> new IllegalArgumentException("No marketer has that referral code"));
        return commissionService.registerReferral(marketer, school);
    }

    public List<Referral> allSchools() {
        return referrals.findAllByOrderByCreatedAtDesc();
    }

    public Optional<Referral> findSchool(Long id) {
        return referrals.findById(id);
    }

    public List<TermActivity> termsFor(Referral referral) {
        return activities.findByReferralOrderByUpdatedAtDesc(referral);
    }

    public List<CommissionRecord> recordsFor(Referral referral) {
        return commissions.findByReferralOrderByCreatedAtDesc(referral);
    }
}