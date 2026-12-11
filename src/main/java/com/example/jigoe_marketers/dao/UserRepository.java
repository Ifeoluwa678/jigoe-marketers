package com.example.jigoe_marketers.dao;

import com.example.jigoe_marketers.model.Role;
import com.example.jigoe_marketers.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByReferralCode(String referralCode);

    boolean existsByRole(Role role);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    boolean existsByReferralCode(String referralCode);

    List<User> findByRoleOrderByCreatedAtDesc(Role role);

    // Locks the row until the transaction ends, so two withdraw clicks cannot both pass the balance check
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}