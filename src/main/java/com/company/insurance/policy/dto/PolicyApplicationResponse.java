package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Policy application details, including associated customer and insurance product information.")
public class PolicyApplicationResponse {

    @Schema(description = "Unique policy application identifier.", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Unique business application reference number.", example = "APP-2027-000001")
    private String applicationNumber;

    @Schema(description = "Identifier of the customer who submitted the application.", example = "123e4567-e89b-12d3-a456-426614174000")
    private UUID customerId;

    @Schema(description = "Full name of the customer.", example = "John Smith")
    private String customerName;

    @Schema(description = "Identifier of the selected insurance product.", example = "987e6543-e21b-12d3-a456-426614174000")
    private UUID productId;

    @Schema(description = "Name of the selected insurance product.", example = "Comprehensive Motor Insurance")
    private String productName;

    @Schema(description = "Current status of the policy application.", example = "SUBMITTED")
    private String status;

    @Schema(description = "Requested policy start date.", example = "2027-01-01")
    private LocalDate requestedStartDate;

    @Schema(description = "Timestamp when the application record was created.", example = "2027-01-01T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp when the application record was last updated.", example = "2027-01-01T10:30:00")
    private LocalDateTime updatedAt;

    public PolicyApplicationResponse() {
    }

    public PolicyApplicationResponse(
            UUID id,
            String applicationNumber,
            UUID customerId,
            String customerName,
            UUID productId,
            String productName,
            String status,
            LocalDate requestedStartDate,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {

        this.id = id;
        this.applicationNumber = applicationNumber;
        this.customerId = customerId;
        this.customerName = customerName;
        this.productId = productId;
        this.productName = productName;
        this.status = status;
        this.requestedStartDate = requestedStartDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getApplicationNumber() { return applicationNumber; }
    public void setApplicationNumber(String applicationNumber) { this.applicationNumber = applicationNumber; }

    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getRequestedStartDate() { return requestedStartDate; }
    public void setRequestedStartDate(LocalDate requestedStartDate) { this.requestedStartDate = requestedStartDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}