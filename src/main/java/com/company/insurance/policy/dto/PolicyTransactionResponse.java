package com.company.insurance.policy.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class PolicyTransactionResponse {

    private UUID id;
    private String transactionNumber;
    private UUID policyId;
    private String transactionType;
    private String status;
    private LocalDate effectiveDate;
    private LocalDate transactionDate;
    private String reason;
    private UUID sourcePeriodId;
    private UUID resultingPeriodId;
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