package com.example.jigoe_marketers.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// One row each time you record money Jigoe received from a referred school.
// The marketer's balance is calculated from these rows, never stored as a number that can drift.
@Entity
@Getter
@Setter
@NoArgsConstructor
public class CommissionRecord {
    public enum Source { SUBSCRIPTION, SCRATCH_CARDS }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User marketer;

    @ManyToOne(optional = false)
    private Referral referral;

    @Column(nullable = false)
    private String termLabel;

    // Subscriptions only: monthly or per term
    @Enumerated(EnumType.STRING)
    private BillingCycle billingCycle;

    // Subscriptions only: the period this payment covers, e.g. "2026/2027 Term 1"
    // or "2026/2027 Term 1 - Jan 2027". One subscription commission per school per period.
    private String periodLabel;

    // What Jigoe actually received (subscription payment, or Jigoe's price x new cards)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amountReceived;

    // The rate used at the time, kept so changing the rate later never alters old records
    @Column(nullable = false, precision = 5, scale = 4)
    private BigDecimal rate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal commissionAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Source source;

    // Scratch cards only: how many new cards this record covers and Jigoe's price per card,
    // so the marketer can see "40 cards x NGN 1,000"
    private Integer units;

    @Column(precision = 12, scale = 2)
    private BigDecimal unitPrice;

    private String note;

    private LocalDateTime createdAt = LocalDateTime.now();
}