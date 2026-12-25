package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Customer details returned by customer management APIs.")
public class CustomerResponse {

    @Schema(description = "Unique customer identifier.", example = "550e8400-e29b-41d4-a716-446655440000")
    private UUID id;

    @Schema(description = "Customer's first name.", example = "John")
    private String firstName;

    @Schema(description = "Customer's last name.", example = "Smith")
    private String lastName;

    @Schema(description = "Customer's registered email address.", example = "john.smith@example.com")
    private String email;

    @Schema(description = "Customer's contact phone number. May be null.", example = "+919876543210", nullable = true)
    private String phone;

    @Schema(description = "Timestamp when the customer record was created.", example = "2027-01-01T10:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "Timestamp when the customer record was last updated.", example = "2027-01-01T10:30:00")
    private LocalDateTime updatedAt;

    public CustomerResponse() {
    }

    public CustomerResponse(UUID id, String firstName,
                            String lastName, String email,
                            String phone, LocalDateTime createdAt,
                            LocalDateTime updatedAt) {

        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}