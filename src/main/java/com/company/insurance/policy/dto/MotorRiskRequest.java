package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Schema(
        name = "MotorRiskRequest",
        description = "Vehicle details supplied for a motor insurance risk assessment."
)
public class MotorRiskRequest {

    @Schema(
            description = "Registration number of the vehicle.",
            example = "TN38AB1234",
            maxLength = 20,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Vehicle registration number is required")
    @Size(max = 20, message = "Vehicle registration number cannot exceed 20 characters")
    private String vehicleRegistrationNumber;

    @Schema(
            description = "Manufacturer of the vehicle.",
            example = "Hyundai",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Vehicle make is required")
    @Size(max = 100, message = "Vehicle make cannot exceed 100 characters")
    private String vehicleMake;

    @Schema(
            description = "Model of the vehicle.",
            example = "Creta",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Vehicle model is required")
    @Size(max = 100, message = "Vehicle model cannot exceed 100 characters")
    private String vehicleModel;

    @Schema(
            description = "Year in which the vehicle was manufactured.",
            example = "2023",
            minimum = "1886",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Manufacturing year is required")
    @Min(value = 1886, message = "Manufacturing year must be valid")
    private Integer manufacturingYear;

    @Schema(
            description = "Declared value of the vehicle. Must be greater than zero, with up to 12 integer digits and 2 decimal places.",
            example = "1250000.00",
            minimum = "0.01",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Vehicle value is required")
    @DecimalMin(value = "0.01", message = "Vehicle value must be greater than zero")
    @Digits(integer = 12, fraction = 2, message = "Vehicle value must have up to 12 integer digits and 2 decimal places")
    private BigDecimal vehicleValue;

    @Schema(
            description = "Intended usage of the vehicle.",
            example = "PRIVATE",
            allowableValues = {"PRIVATE", "COMMERCIAL"},
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Vehicle usage is required")
    @Pattern(
            regexp = "PRIVATE|COMMERCIAL",
            message = "Vehicle usage must be PRIVATE or COMMERCIAL"
    )
    private String vehicleUsage;

    @Schema(
            description = "Number of previous claims associated with the vehicle. Must be zero or greater.",
            example = "1",
            minimum = "0",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Previous claims count is required")
    @Min(value = 0, message = "Previous claims count cannot be negative")
    private Integer previousClaimsCount;
}