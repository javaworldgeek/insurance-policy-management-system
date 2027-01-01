package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Insurance product information exposed by product management APIs.")
public class InsuranceProductResponse {

    @Schema(description = "Unique insurance product identifier.", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Unique business code assigned to the insurance product.", example = "MOTOR-COMP")
    private String productCode;

    @Schema(description = "Display name of the insurance product.", example = "Comprehensive Motor Insurance")
    private String productName;

    @Schema(
            description = "Configured premium rate stored as a decimal fraction. For example, 0.012500 represents 1.25%.",
            example = "0.012500"
    )
    private BigDecimal premiumRate;

    @Schema(description = "Indicates whether the product is currently active and available for new applications.", example = "true")
    private Boolean active;

    @Schema(description = "Timestamp when the product record was created.", example = "2027-01-01T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp when the product record was last updated.", example = "2027-01-01T10:30:00")
    private LocalDateTime updatedAt;

    public InsuranceProductResponse() {
    }

    public InsuranceProductResponse(
            UUID id,
            String productCode,
            String productName,
            BigDecimal premiumRate,
            Boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.productCode = productCode;
        this.productName = productName;
        this.premiumRate = premiumRate;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getProductCode() { return productCode; }
    public void setProductCode(String productCode) { this.productCode = productCode; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public BigDecimal getPremiumRate() { return premiumRate; }
    public void setPremiumRate(BigDecimal premiumRate) { this.premiumRate = premiumRate; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
