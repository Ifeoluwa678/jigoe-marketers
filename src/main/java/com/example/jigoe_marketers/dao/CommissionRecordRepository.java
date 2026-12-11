package com.example.jigoe_marketers.dao;

import com.example.jigoe_marketers.model.CommissionRecord;
import com.example.jigoe_marketers.model.Referral;
import com.example.jigoe_marketers.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface CommissionRecordRepository extends JpaRepository<CommissionRecord, Long> {
    List<CommissionRecord> findByMarketerOrderByCreatedAtDesc(User marketer);

    List<CommissionRecord> findByReferralOrderByCreatedAtDesc(Referral referral);

    // Stops the same subscription period being paid twice
    boolean existsByReferralAndSourceAndPeriodLabel(Referral referral, CommissionRecord.Source source,
                                                    String periodLabel);

    @Query("select coalesce(sum(c.commissionAmount), 0) from CommissionRecord c where c.marketer = :marketer")
    BigDecimal totalEarned(@Param("marketer") User marketer);

    @Query("select coalesce(sum(c.commissionAmount), 0) from CommissionRecord c where c.referral = :referral")
    BigDecimal totalEarnedByReferral(@Param("referral") Referral referral);
}