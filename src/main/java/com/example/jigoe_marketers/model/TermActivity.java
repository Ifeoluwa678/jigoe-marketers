package com.example.jigoe_marketers.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// One row per referred school per term. You keep the student count and the cards sold up to date;
// the marketer can see these numbers next to their commission.
@Entity
@Getter
@Setter
@NoArgsConstructor
public class TermActivity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Referral referral;

    // e.g. "2026/2027 Term 1"
    @Column(nullable = false)
    private String termLabel;

    // The same total shown on the school's Jigoe landing page
    private Integer totalStudents;

    // Running total of cards bought this term (replacement cards count too)
    @Column(nullable = false)
    private Integer cardsSold = 0;

    private LocalDateTime updatedAt = LocalDateTime.now();
}