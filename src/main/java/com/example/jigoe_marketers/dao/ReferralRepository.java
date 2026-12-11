package com.example.jigoe_marketers.dao;

import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReferralRepository extends JpaRepository<Referral, Long> {
    List<Referral> findByMarketerOrderByCreatedAtDesc(User marketer);

    List<Referral> findAllByOrderByCreatedAtDesc();

    boolean existsBySchoolNameIgnoreCase(String schoolName);
}