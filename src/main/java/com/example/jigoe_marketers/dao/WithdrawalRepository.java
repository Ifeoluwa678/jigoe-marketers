package com.example.jigoe_marketers.dao;

import com.example.jigoe_marketers.model.User;
import com.example.jigoe_marketers.model.Withdrawal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface WithdrawalRepository extends JpaRepository<Withdrawal, Long> {
    List<Withdrawal> findByMarketerOrderByRequestedAtDesc(User marketer);

    List<Withdrawal> findByStatusOrderByRequestedAtAsc(Withdrawal.Status status);

    List<Withdrawal> findByStatusNotOrderByRequestedAtDesc(Withdrawal.Status status);

    boolean existsByMarketerAndStatus(User marketer, Withdrawal.Status status);

    @Query("select coalesce(sum(w.amount), 0) from Withdrawal w " +
            "where w.marketer = :marketer and w.status in :statuses")
    BigDecimal totalByStatuses(@Param("marketer") User marketer,
                               @Param("statuses") Collection<Withdrawal.Status> statuses);
}