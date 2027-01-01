package com.company.insurance.payment.dto;

import com.company.insurance.payment.entity.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentCollectionResultRequest {

    @NotNull(message = "Payment status is required")
    private PaymentStatus status;

    @Size(max = 500, message = "Remarks cannot exceed 500 characters")
    private String remarks;
}