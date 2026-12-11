package com.example.jigoe_marketers.service;

import com.example.jigoe_marketers.dao.CommissionRecordRepository;
import com.example.jigoe_marketers.dao.ReferralRepository;
import com.example.jigoe_marketers.dao.TermActivityRepository;
import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.CommissionRecord;
import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.TermActivity;
import com.example.jigoe_marketers.model.User;
import com.example.jigoe_marketers.model.Withdrawal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// Collects everything a marketer sees on their dashboard
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ReferralRepository referrals;
    private final TermActivityRepository activities;
    private final CommissionRecordRepository commissions;
    private final WithdrawalRepository withdrawals;
    private final CommissionService commissionService;

    @Getter
    @AllArgsConstructor
    public static class SchoolSummary {
        private final Referral referral;
        private final List<TermActivity> terms;
        private final BigDecimal earned;
    }

    @Getter
    @AllArgsConstructor
    public static class MarketerDashboard {
        private final BigDecimal totalEarned;
        private final BigDecimal available;
        private final BigDecimal paidOut;
        private final BigDecimal pending;
        private final List<SchoolSummary> schools;
        private final List<CommissionRecord> records;
    }

    @Transactional(readOnly = true)
    public MarketerDashboard build(User marketer) {
        List<SchoolSummary> schools = new ArrayList<>();
        for (Referral referral : referrals.findByMarketerOrderByCreatedAtDesc(marketer)) {
            schools.add(new SchoolSummary(
                    referral,
                    activities.findByReferralOrderByUpdatedAtDesc(referral),
                    commissions.totalEarnedByReferral(referral)));
        }
        return new MarketerDashboard(
                commissions.totalEarned(marketer),
                commissionService.availableBalance(marketer),
                withdrawals.totalByStatuses(marketer, List.of(Withdrawal.Status.PAID)),
                withdrawals.totalByStatuses(marketer, List.of(Withdrawal.Status.REQUESTED)),
                schools,
                commissions.findByMarketerOrderByCreatedAtDesc(marketer));
    }
}