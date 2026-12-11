
package com.company.insurance.policy.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class PolicyApplicationResponse {

    private UUID id;

    private String applicationNumber;

    private UUID customerId;

    private String customerName;

    private UUID productId;

    private String productName;

    private String status;

    private LocalDate requestedStartDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    // Default constructor
    public PolicyApplicationResponse() {
    }

    // Parameterized constructor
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

    // Getters and Setters

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getApplicationNumber() {
        return applicationNumber;
    }

    public void setApplicationNumber(String applicationNumber) {
        this.applicationNumber = applicationNumber;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public void setCustomerId(UUID customerId) {
        this.customerId = customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getRequestedStartDate() {
        return requestedStartDate;
    }

    public void setRequestedStartDate(LocalDate requestedStartDate) {
        this.requestedStartDate = requestedStartDate;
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