package com.company.insurance.payment.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "payment_allocations",
    indexes = {
        @Index(name = "idx_payment_allocation_payment", columnList = "payment_id"),
        @Index(name = "idx_payment_allocation_obligation", columnList = "premium_obligation_id")
    }
)
@Getter
@Setter
public class PaymentAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "premium_obligation_id", nullable = false)
    private PremiumObligation premiumObligation;

    @Column(name = "allocated_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal allocatedAmount;

    @Column(name = "allocated_at", nullable = false)
    private LocalDateTime allocatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_type", nullable = false, length = 20)
    private AllocationType allocationType = AllocationType.ALLOCATION;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversal_of_allocation_id")
    private PaymentAllocation reversalOfAllocation;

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
