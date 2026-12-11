package com.example.jigoe_marketers.dao;

import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.TermActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TermActivityRepository extends JpaRepository<TermActivity, Long> {
    Optional<TermActivity> findByReferralAndTermLabel(Referral referral, String termLabel);

    List<TermActivity> findByReferralOrderByUpdatedAtDesc(Referral referral);
}