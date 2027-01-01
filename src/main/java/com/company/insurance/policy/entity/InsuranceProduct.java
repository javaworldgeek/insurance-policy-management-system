package com.company.insurance.policy.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "insurance_products")
@Getter
@Setter
public class InsuranceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "product_code",
            nullable = false,
            unique = true)
    private String productCode;

    @Column(name = "product_name", nullable = false)
    private String productName;

    // Configurable premium pricing

    @Column(name = "premium_rate",
            nullable = false,
            precision = 8,
            scale = 6)
    private BigDecimal premiumRate;

    // Product eligibility configuration

    @Column(name = "minimum_coverage_amount",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal minimumCoverageAmount;

    @Column(name = "maximum_coverage_amount",
            nullable = false,
            precision = 14,
            scale = 2)
    private BigDecimal maximumCoverageAmount;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "active", nullable = false)
    private Boolean active;

    // Audit fields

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

    @OneToMany(mappedBy = "insuranceProduct", fetch = FetchType.LAZY)
    private List<PolicyApplication> applications = new ArrayList<>();
}