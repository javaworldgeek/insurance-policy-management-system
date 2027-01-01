package com.company.insurance.payment.entity;

import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.entity.PolicyTransaction;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "premium_obligations",
    indexes = {
        @Index(name = "idx_premium_obligation_period", columnList = "policy_period_id"),
        @Index(name = "idx_premium_obligation_status", columnList = "status"),
        @Index(name = "idx_premium_obligation_due_date", columnList = "due_date")
    }
)
@Getter
@Setter
public class PremiumObligation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "obligation_number", nullable = false, unique = true, length = 50)
    private String obligationNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_period_id", nullable = false)
    private PolicyPeriod policyPeriod;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_transaction_id")
    private PolicyTransaction sourceTransaction;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private ObligationSourceType sourceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "obligation_type", nullable = false, length = 15)
    private ObligationType obligationType;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private ObligationStatus status = ObligationStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
