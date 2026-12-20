package com.company.insurance.policy.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class MotorRiskRequest {

    @NotBlank(message = "Vehicle registration number is required")
    @Size(max = 20, message = "Vehicle registration number cannot exceed 20 characters")
    private String vehicleRegistrationNumber;

    @NotBlank(message = "Vehicle make is required")
    @Size(max = 100, message = "Vehicle make cannot exceed 100 characters")
    private String vehicleMake;

    @NotBlank(message = "Vehicle model is required")
    @Size(max = 100, message = "Vehicle model cannot exceed 100 characters")
    private String vehicleModel;

    @NotNull(message = "Manufacturing year is required")
    @Min(value = 1886, message = "Manufacturing year must be valid")
    private Integer manufacturingYear;

    @NotNull(message = "Vehicle value is required")
    @DecimalMin(value = "0.01", message = "Vehicle value must be greater than zero")
    @Digits(integer = 12, fraction = 2, message = "Vehicle value must have up to 12 integer digits and 2 decimal places")
    private BigDecimal vehicleValue;

    @NotBlank(message = "Vehicle usage is required")
    @Pattern(
            regexp = "PRIVATE|COMMERCIAL",
            message = "Vehicle usage must be PRIVATE or COMMERCIAL"
    )
    private String vehicleUsage;

    @NotNull(message = "Previous claims count is required")
    @Min(value = 0, message = "Previous claims count cannot be negative")
    private Integer previousClaimsCount;
}