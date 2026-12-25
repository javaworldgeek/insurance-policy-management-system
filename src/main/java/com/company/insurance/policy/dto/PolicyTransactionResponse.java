package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(
        name = "PolicyTransactionResponse",
        description = "Response containing the details and audit references of a processed policy transaction."
)
public class PolicyTransactionResponse {

    @Schema(
            description = "Unique identifier of the policy transaction.",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    private UUID id;

    @Schema(
            description = "Business transaction reference number.",
            example = "TXN-2027-000001"
    )
    private String transactionNumber;

    @Schema(
            description = "Unique identifier of the policy associated with this transaction.",
            example = "550e8400-e29b-41d4-a716-446655440000"
    )
    private UUID policyId;

    @Schema(
            description = "Type of policy transaction processed.",
            example = "MTA",
            allowableValues = {"MTA", "RENEWAL", "CANCELLATION", "REINSTATEMENT", "OOS"}
    )
    private String transactionType;

    @Schema(
        description = "Transaction processing status. A transaction starts as PENDING and becomes COMPLETED after successful processing.",
        example = "COMPLETED",
        allowableValues = {"PENDING", "COMPLETED"}
    )
    private String status;

    @Schema(
            description = "Business effective date from which the transaction applies.",
            example = "2027-04-01"
    )
    private LocalDate effectiveDate;

    @Schema(
            description = "Date on which the transaction was processed.",
            example = "2027-04-01"
    )
    private LocalDate transactionDate;

    @Schema(
            description = "Business reason supplied when the transaction was requested.",
            example = "Customer requested increased coverage"
    )
    private String reason;

    @Schema(
            description = "Identifier of the policy period on which the transaction was based.",
            example = "3fa85f64-5717-4562-b3fc-2c963f66afa6"
    )
    private UUID sourcePeriodId;

    @Schema(
        description = "Identifier of the resulting policy period, when one is created by the transaction. May be null when the transaction does not create a new period.",
        example = "7fa85f64-5717-4562-b3fc-2c963f66afa7",
        nullable = true
    )
    private UUID resultingPeriodId;

    @Schema(
            description = "Timestamp when the transaction record was created.",
            example = "2027-04-01T10:30:00"
    )
    private LocalDateTime createdAt;

    public PolicyTransactionResponse() {
    }

    public PolicyTransactionResponse(
            UUID id,
            String transactionNumber,
            UUID policyId,
            String transactionType,
            String status,
            LocalDate effectiveDate,
            LocalDate transactionDate,
            String reason,
            UUID sourcePeriodId,
            UUID resultingPeriodId,
            LocalDateTime createdAt) {
        this.id = id;
        this.transactionNumber = transactionNumber;
        this.policyId = policyId;
        this.transactionType = transactionType;
        this.status = status;
        this.effectiveDate = effectiveDate;
        this.transactionDate = transactionDate;
        this.reason = reason;
        this.sourcePeriodId = sourcePeriodId;
        this.resultingPeriodId = resultingPeriodId;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getTransactionNumber() {
        return transactionNumber;
    }

    public void setTransactionNumber(String transactionNumber) {
        this.transactionNumber = transactionNumber;
    }

    public UUID getPolicyId() {
        return policyId;
    }

    public void setPolicyId(UUID policyId) {
        this.policyId = policyId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getEffectiveDate() {
        return effectiveDate;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDate transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public UUID getSourcePeriodId() {
        return sourcePeriodId;
    }

    public void setSourcePeriodId(UUID sourcePeriodId) {
        this.sourcePeriodId = sourcePeriodId;
    }

    public UUID getResultingPeriodId() {
        return resultingPeriodId;
    }

    public void setResultingPeriodId(UUID resultingPeriodId) {
        this.resultingPeriodId = resultingPeriodId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}