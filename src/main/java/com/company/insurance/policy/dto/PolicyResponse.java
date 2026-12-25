package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        description = "Policy details enriched with information from the selected policy period and associated insurance product."
)
public class PolicyResponse {

    @Schema(
            description = "Unique identifier of the policy.",
            example = "550e8400-e29b-41d4-a716-446655440000"
    )
    private UUID id;

    @Schema(
            description = "Unique business policy number.",
            example = "POL-2027-000001"
    )
    private String policyNumber;

    @Schema(
            description = "Unique identifier of the customer who owns the policy.",
            example = "123e4567-e89b-12d3-a456-426614174000"
    )
    private UUID customerId;

    @Schema(
            description = "Unique identifier of the insurance product associated with the policy.",
            example = "987e6543-e21b-12d3-a456-426614174000"
    )
    private UUID productId;

    @Schema(
            description = "Name of the insurance product associated with the policy.",
            example = "Comprehensive Motor Insurance"
    )
    private String productName;

    @Schema(
            description = "Start date of the selected policy period.",
            example = "2027-01-01"
    )
    private LocalDate startDate;

    @Schema(
            description = "End date of the selected policy period.",
            example = "2027-12-31"
    )
    private LocalDate endDate;

    @Schema(
            description = "Premium amount for the selected policy period.",
            example = "12500.00"
    )
    private BigDecimal premium;

    @Schema(
            description = "Status of the selected policy period. The service prioritizes an ACTIVE period and otherwise falls back to the latest term.",
            example = "ACTIVE"
    )
    private String status;

    @Schema(
            description = "Timestamp when the policy record was created.",
            example = "2027-01-01T10:30:00"
    )
    private LocalDateTime createdAt;

    @Schema(
            description = "Timestamp when the policy record was last updated.",
            example = "2027-04-01T14:45:00"
    )
    private LocalDateTime updatedAt;

    public PolicyResponse() {
    }

    public PolicyResponse(
            UUID id,
            String policyNumber,
            UUID customerId,
            UUID productId,
            String productName,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal premium,
            String status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.policyNumber = policyNumber;
        this.customerId = customerId;
        this.productId = productId;
        this.productName = productName;
        this.startDate = startDate;
        this.endDate = endDate;
        this.premium = premium;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public UUID getProductId() {
        return productId;
    }

    public void setProductId(UUID productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getPremium() {
        return premium;
    }

    public void setPremium(BigDecimal premium) {
        this.premium = premium;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}