package com.company.insurance.payment.dto;

import com.company.insurance.payment.entity.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Request payload for recording a manual insurance premium payment.")
public class PaymentRequest {

    @NotNull(message = "Policy period ID is required")
    @Schema(
        description = "Unique identifier of the policy period.",
        example = "550e8400-e29b-41d4-a716-446655440000",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private UUID policyPeriodId;

    @NotNull(message = "Payment method is required")
    @Schema(
        description = "Payment method used by the customer.",
        example = "UPI",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private PaymentMethod paymentMethod;

    @NotNull(message = "Payment amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Payment amount must be greater than zero"
    )
    @Digits(
        integer = 10,
        fraction = 2,
        message = "Payment amount must have at most 10 integer digits and 2 decimal places"
    )
    @Schema(
        description = "Payment amount in INR.",
        example = "15000.00",
        minimum = "0.01",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private BigDecimal amount;

    @Size(max = 100, message = "External reference cannot exceed 100 characters")
    @Schema(
        description = "Optional external bank or transaction reference.",
        example = "UPI-TXN-20270101001"
    )
    private String externalReference;

    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    @Schema(
        description = "Optional remarks for payment audit history.",
        example = "Initial premium payment"
    )
    private String remarks;

    public PaymentRequest() {
    }

    public PaymentRequest(
            UUID policyPeriodId,
            PaymentMethod paymentMethod,
            BigDecimal amount,
            String externalReference,
            String remarks) {

        this.policyPeriodId = policyPeriodId;
        this.paymentMethod = paymentMethod;
        this.amount = amount;
        this.externalReference = externalReference;
        this.remarks = remarks;
    }

    public UUID getPolicyPeriodId() {
        return policyPeriodId;
    }

    public void setPolicyPeriodId(UUID policyPeriodId) {
        this.policyPeriodId = policyPeriodId;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getExternalReference() {
        return externalReference;
    }

    public void setExternalReference(String externalReference) {
        this.externalReference = externalReference;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}