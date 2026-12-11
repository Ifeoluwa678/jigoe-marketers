package com.example.jigoe_marketers.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Created when a marketer clicks Withdraw. You pay them manually, then mark it PAID.
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Withdrawal {
    public enum Status { REQUESTED, PAID, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User marketer;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.REQUESTED;

    // Copied from the marketer when they request, so you pay the account they asked for
    // even if they edit their bank details afterwards
    @Column(length = 1000)
    private String bankDetails;

    private LocalDateTime requestedAt = LocalDateTime.now();

    // Filled in when you mark it PAID
    private LocalDateTime paidAt;

    // Transfer reference (when paid) or reason (when rejected)
    private String reference;
}