package com.example.jigoe_marketers.service;

import com.example.jigoe_marketers.dao.CommissionRecordRepository;
import com.example.jigoe_marketers.dao.ReferralRepository;
import com.example.jigoe_marketers.dao.TermActivityRepository;
import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.BillingCycle;
import com.example.jigoe_marketers.model.CommissionRecord;
import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.TermActivity;
import com.example.jigoe_marketers.model.User;
import com.example.jigoe_marketers.model.Withdrawal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CommissionService {

    private final UserRepository users;
    private final ReferralRepository referrals;
    private final TermActivityRepository activities;
    private final CommissionRecordRepository commissions;
    private final WithdrawalRepository withdrawals;

    // application.properties (all optional, default 20%):
    //   jigoe.commission.subscription-rate=0.20
    //   jigoe.commission.scratch-card-rate=0.20
    // The old single property jigoe.commission.rate still works as the fallback for both.
    @Value("${jigoe.commission.subscription-rate:${jigoe.commission.rate:0.20}}")
    private BigDecimal subscriptionRate;

    @Value("${jigoe.commission.scratch-card-rate:${jigoe.commission.rate:0.20}}")
    private BigDecimal scratchCardRate;

    // ---------- Referrals ----------

    // You call this when a school's registration form arrives with a marketer's referral code
    @Transactional
    public Referral registerReferral(User marketer, String schoolName) {
        if (referrals.existsBySchoolNameIgnoreCase(schoolName)) {
            throw new IllegalStateException("This school is already linked to a marketer");
        }
        Referral referral = new Referral();
        referral.setMarketer(marketer);
        referral.setSchoolName(schoolName);
        return referrals.save(referral);
    }

    // ---------- Scratch cards ----------

    // The school uses Jigoe free; students buy scratch cards to check results.
    // You call this each time you update how many cards a school has bought this term.
    // Pass the NEW RUNNING TOTAL, not just the new cards. Commission is paid only on the difference,
    // so entering the same total twice never pays twice.
    @Transactional
    public Optional<CommissionRecord> updateCardsSold(Long referralId, String termLabel, int totalStudents,
                                                      int cardsSoldTotal, BigDecimal jigooePricePerCard) {
        requireTerm(termLabel);
        if (totalStudents <= 0) {
            throw new IllegalArgumentException("Total students must be greater than zero");
        }
        if (jigooePricePerCard == null || jigooePricePerCard.signum() <= 0) {
            throw new IllegalArgumentException("Jigoe price per card must be greater than zero");
        }
        Referral referral = findReferral(referralId);
        TermActivity activity = activityFor(referral, termLabel);

        int newCards = cardsSoldTotal - activity.getCardsSold();
        if (newCards < 0) {
            throw new IllegalArgumentException("Cards sold is lower than the " + activity.getCardsSold()
                    + " already recorded for this term");
        }
        activity.setTotalStudents(totalStudents);
        activity.setCardsSold(cardsSoldTotal);
        activity.setUpdatedAt(LocalDateTime.now());
        activities.save(activity);

        if (newCards == 0) {
            return Optional.empty();
        }
        BigDecimal amount = jigooePricePerCard.multiply(BigDecimal.valueOf(newCards));
        return Optional.of(createRecord(referral, amount, CommissionRecord.Source.SCRATCH_CARDS, scratchCardRate,
                termLabel, null, null, newCards, jigooePricePerCard, newCards + " new cards sold"));
    }

    // ---------- Subscriptions ----------

    // You call this when a school pays its subscription. Use the amount the school actually paid.
    // TERMLY: one payment per term. MONTHLY: one payment per month (pass month as "2027-01").
    // A period can only be recorded once per school, so a double submit never pays twice.
    @Transactional
    public CommissionRecord recordSubscription(Long referralId, String termLabel, BillingCycle cycle,
                                               String month, int totalStudents,
                                               BigDecimal amountPaid, String note) {
        requireTerm(termLabel);
        if (cycle == null) {
            throw new IllegalArgumentException("Choose whether the school pays monthly or per term");
        }
        if (totalStudents <= 0) {
            throw new IllegalArgumentException("Total students must be greater than zero");
        }
        Referral referral = findReferral(referralId);
        String periodLabel = periodLabel(cycle, termLabel, month);

        if (commissions.existsByReferralAndSourceAndPeriodLabel(
                referral, CommissionRecord.Source.SUBSCRIPTION, periodLabel)) {
            throw new IllegalStateException("A subscription payment for " + periodLabel
                    + " is already recorded for this school");
        }

        TermActivity activity = activityFor(referral, termLabel);
        activity.setTotalStudents(totalStudents);
        activity.setUpdatedAt(LocalDateTime.now());
        activities.save(activity);

        referral.setBillingCycle(cycle);
        return createRecord(referral, amountPaid, CommissionRecord.Source.SUBSCRIPTION, subscriptionRate,
                termLabel, cycle, periodLabel, null, null, note);
    }

    // ---------- Balance and withdrawals ----------

    // Earned minus anything already requested or paid out
    public BigDecimal availableBalance(User marketer) {
        BigDecimal earned = commissions.totalEarned(marketer);
        BigDecimal taken = withdrawals.totalByStatuses(
                marketer, List.of(Withdrawal.Status.REQUESTED, Withdrawal.Status.PAID));
        return earned.subtract(taken);
    }

    // The marketer clicks Withdraw
    @Transactional
    public Withdrawal requestWithdrawal(Long marketerId, BigDecimal amount) {
        // Locks this marketer's row until the transaction ends, so a second click has to wait
        // and then fails the "already waiting" check instead of slipping through
        User marketer = users.findByIdForUpdate(marketerId)
                .orElseThrow(() -> new IllegalArgumentException("Marketer not found"));

        if (marketer.getBankDetails() == null || marketer.getBankDetails().isBlank()) {
            throw new IllegalStateException("Add your bank details before withdrawing");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (withdrawals.existsByMarketerAndStatus(marketer, Withdrawal.Status.REQUESTED)) {
            throw new IllegalStateException("You already have a withdrawal waiting to be paid");
        }
        if (amount.compareTo(availableBalance(marketer)) > 0) {
            throw new IllegalStateException("Amount is more than your available balance");
        }
        Withdrawal withdrawal = new Withdrawal();
        withdrawal.setMarketer(marketer);
        withdrawal.setAmount(amount);
        withdrawal.setBankDetails(marketer.getBankDetails());
        return withdrawals.save(withdrawal);
    }

    // You send the money yourself, then call this
    @Transactional
    public Withdrawal markPaid(Long withdrawalId, String reference) {
        Withdrawal w = openWithdrawal(withdrawalId);
        w.setStatus(Withdrawal.Status.PAID);
        w.setPaidAt(LocalDateTime.now());
        w.setReference(reference);
        return withdrawals.save(w);
    }

    // Rejected withdrawals stop counting against the marketer's balance
    @Transactional
    public Withdrawal reject(Long withdrawalId, String reason) {
        Withdrawal w = openWithdrawal(withdrawalId);
        w.setStatus(Withdrawal.Status.REJECTED);
        w.setReference(reason);
        return withdrawals.save(w);
    }

    // ---------- Helpers ----------

    // Commission = rate x amount received, rounded to 2 decimal places
    private CommissionRecord createRecord(Referral referral, BigDecimal amountReceived,
                                          CommissionRecord.Source source, BigDecimal rate,
                                          String termLabel, BillingCycle cycle, String periodLabel,
                                          Integer units, BigDecimal unitPrice, String note) {
        if (amountReceived == null || amountReceived.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        CommissionRecord record = new CommissionRecord();
        record.setMarketer(referral.getMarketer());
        record.setReferral(referral);
        record.setTermLabel(termLabel);
        record.setBillingCycle(cycle);
        record.setPeriodLabel(periodLabel);
        record.setAmountReceived(amountReceived);
        record.setRate(rate);
        record.setCommissionAmount(amountReceived.multiply(rate).setScale(2, RoundingMode.HALF_UP));
        record.setSource(source);
        record.setUnits(units);
        record.setUnitPrice(unitPrice);
        record.setNote(note);

        // The school's status follows how it last paid
        referral.setStatus(source == CommissionRecord.Source.SUBSCRIPTION
                ? Referral.Status.SUBSCRIBED : Referral.Status.SCRATCH_CARDS);
        referrals.save(referral);

        return commissions.save(record);
    }

    private String periodLabel(BillingCycle cycle, String termLabel, String month) {
        if (cycle == BillingCycle.TERMLY) {
            return termLabel;
        }
        if (month == null || month.isBlank()) {
            throw new IllegalArgumentException("Pick the month this payment covers");
        }
        try {
            YearMonth ym = YearMonth.parse(month.trim());
            return termLabel + " - " + ym.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Pick a valid month");
        }
    }

    private void requireTerm(String termLabel) {
        if (termLabel == null || termLabel.isBlank()) {
            throw new IllegalArgumentException("Enter the term, e.g. 2026/2027 Term 1");
        }
    }

    private Referral findReferral(Long id) {
        return referrals.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Referral not found"));
    }

    private TermActivity activityFor(Referral referral, String termLabel) {
        return activities.findByReferralAndTermLabel(referral, termLabel).orElseGet(() -> {
            TermActivity a = new TermActivity();
            a.setReferral(referral);
            a.setTermLabel(termLabel);
            return a;
        });
    }

    private Withdrawal openWithdrawal(Long id) {
        Withdrawal w = withdrawals.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Withdrawal not found"));
        if (w.getStatus() != Withdrawal.Status.REQUESTED) {
            throw new IllegalStateException("This withdrawal has already been handled");
        }
        return w;
    }
}