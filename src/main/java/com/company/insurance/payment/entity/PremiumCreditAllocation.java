package com.company.insurance.payment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "premium_credit_allocations",
    indexes = {
        @Index(name = "idx_credit_allocation_credit", columnList = "credit_obligation_id"),
        @Index(name = "idx_credit_allocation_charge", columnList = "charge_obligation_id")
    }
)
@Getter
@Setter
public class PremiumCreditAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "credit_obligation_id", nullable = false)
    private PremiumObligation creditObligation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "charge_obligation_id", nullable = false)
    private PremiumObligation chargeObligation;

    @Column(name = "allocated_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal allocatedAmount;

    @Column(name = "allocated_at", nullable = false)
    private LocalDateTime allocatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_type", nullable = false, length = 20)
    private CreditAllocationType allocationType = CreditAllocationType.ALLOCATION;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversal_of_allocation_id")
    private PremiumCreditAllocation reversalOfAllocation;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();

        if (allocatedAt == null) {
            allocatedAt = now;
        }

        createdAt = now;
    }
}
