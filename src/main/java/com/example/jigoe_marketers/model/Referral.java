package com.example.jigoe_marketers.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// One row per school a marketer brought in.
// You create this when a school's registration form arrives with a marketer's referral code.
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Referral {
    // REGISTERED: linked, nothing paid yet
    // SUBSCRIBED: school pays a subscription
    // SCRATCH_CARDS: school uses the software free and earns commission through scratch cards
    public enum Status { REGISTERED, SUBSCRIBED, SCRATCH_CARDS }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User marketer;

    @Column(nullable = false)
    private String schoolName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.REGISTERED;

    // Set when a subscription payment is recorded; empty for scratch card schools
    @Enumerated(EnumType.STRING)
    private BillingCycle billingCycle;

    private LocalDateTime createdAt = LocalDateTime.now();
}