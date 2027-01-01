package com.company.insurance.payment.dto;

import com.company.insurance.payment.entity.Payment;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Insurance premium payment details.")
public class PaymentResponse {

    private UUID id;
    private String paymentNumber;
    private UUID policyPeriodId;
    private String collectionSource;
    private String paymentMethod;
    private BigDecimal amount;
    private String currency;
    private String status;
    private String externalReference;
    private LocalDateTime receivedAt;
    private LocalDateTime createdAt;

    public PaymentResponse() {
    }

    public PaymentResponse(Payment payment) {
        this.id = payment.getId();
        this.paymentNumber = payment.getPaymentNumber();
        this.policyPeriodId = payment.getPolicyPeriod().getId();
        this.collectionSource = payment.getCollectionSource().name();
        this.paymentMethod = payment.getPaymentMethod().name();
        this.amount = payment.getAmount();
        this.currency = payment.getCurrency();
        this.status = payment.getStatus().name();
        this.externalReference = payment.getExternalReference();
        this.receivedAt = payment.getReceivedAt();
        this.createdAt = payment.getCreatedAt();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getPaymentNumber() { return paymentNumber; }
    public void setPaymentNumber(String paymentNumber) { this.paymentNumber = paymentNumber; }

    public UUID getPolicyPeriodId() { return policyPeriodId; }
    public void setPolicyPeriodId(UUID policyPeriodId) { this.policyPeriodId = policyPeriodId; }

    public String getCollectionSource() { return collectionSource; }
    public void setCollectionSource(String collectionSource) { this.collectionSource = collectionSource; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getExternalReference() { return externalReference; }
    public void setExternalReference(String externalReference) { this.externalReference = externalReference; }

    public LocalDateTime getReceivedAt() { return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) { this.receivedAt = receivedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
