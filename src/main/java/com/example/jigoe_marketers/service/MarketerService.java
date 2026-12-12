package com.example.jigoe_marketers.service;

import com.example.jigoe_marketers.dao.UserRepository;
import com.example.jigoe_marketers.dao.WithdrawalRepository;
import com.example.jigoe_marketers.model.Role;
import com.example.jigoe_marketers.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MarketerService {

    // No 0/O or 1/I so codes and passwords are easy to read out and type
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final SecureRandom random = new SecureRandom();
    private final UserRepository users;
    private final WithdrawalRepository withdrawals;
    private final PasswordEncoder encoder;

    // The temporary password is only available here, once. Only the hash is stored.
    public record CreatedMarketer(User marketer, String temporaryPassword) {}

    public List<User> allMarketers() {
        return users.findByRoleOrderByCreatedAtDesc(Role.MARKETER);
    }

    @Transactional
    public CreatedMarketer createMarketer(String name, String email, String phone) {
        String cleanName = name == null ? "" : name.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        String cleanPhone = phone == null ? "" : phone.trim();

        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Enter the marketer's name");
        }
        if (!cleanEmail.matches(EMAIL_PATTERN)) {
            throw new IllegalArgumentException("Enter a valid email address");
        }
        if (cleanPhone.length() < 7) {
            throw new IllegalArgumentException("Enter a valid phone number");
        }
        if (users.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalStateException("A user with that email already exists");
        }
        if (users.existsByPhone(cleanPhone)) {
            throw new IllegalStateException("A user with that phone number already exists");
        }

        String temporaryPassword = randomString(PASSWORD_CHARS, 10);

        User marketer = new User();
        marketer.setName(cleanName);
        marketer.setEmail(cleanEmail);
        marketer.setPhone(cleanPhone);
        marketer.setPassword(encoder.encode(temporaryPassword));
        marketer.setReferralCode(newReferralCode());
        marketer.setRole(Role.MARKETER);
        users.save(marketer);

        return new CreatedMarketer(marketer, temporaryPassword);
    }

    // The marketer saves where they want to be paid. Withdrawals copy this at request time.
    @Transactional
    public void updateBankDetails(Long marketerId, String details) {
        String clean = details == null ? "" : details.trim();
        if (clean.length() < 10) {
            throw new IllegalArgumentException("Enter your bank name, account number and account name");
        }
        User marketer = users.findById(marketerId)
                .orElseThrow(() -> new IllegalArgumentException("Marketer not found"));
        marketer.setBankDetails(clean);
    }

    // Only marketers with no records can be deleted, so payment history is never lost.
    @Transactional
    public String deleteMarketer(Long id) {
        User marketer = users.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Marketer not found"));
        if (marketer.getRole() != Role.MARKETER) {
            throw new IllegalArgumentException("Only marketer accounts can be deleted here");
        }
        String name = marketer.getName();
        if (!withdrawals.findByMarketerOrderByRequestedAtDesc(marketer).isEmpty()) {
            throw new IllegalStateException(name + " has withdrawal records, so the account can't be deleted.");
        }
        try {
            users.delete(marketer);
            users.flush(); // forces the database check now, so we can catch it
        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(name + " has schools or commission records, so the account can't be deleted.");
        }
        return name;
    }

    private String newReferralCode() {
        String code;
        do {
            code = "JGE-" + randomString(CODE_CHARS, 6);
        } while (users.existsByReferralCode(code));
        return code;
    }

    private String randomString(String chars, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }
}