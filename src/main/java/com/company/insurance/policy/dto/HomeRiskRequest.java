package com.company.insurance.policy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class HomeRiskRequest {

    @NotBlank(message = "Property type is required")
    @Pattern(
            regexp = "APARTMENT|INDEPENDENT_HOUSE",
            message = "Property type must be APARTMENT or INDEPENDENT_HOUSE"
    )
    private String propertyType;

    @NotBlank(message = "Property usage is required")
    @Pattern(
            regexp = "RESIDENTIAL|COMMERCIAL",
            message = "Property usage must be RESIDENTIAL or COMMERCIAL"
    )
    private String propertyUsage;

    @NotNull(message = "Construction year is required")
    @Min(value = 1801, message = "Construction year must be valid")
    private Integer constructionYear;

    @NotNull(message = "Property value is required")
    @DecimalMin(value = "0.01", message = "Property value must be greater than zero")
    @Digits(
            integer = 12,
            fraction = 2,
            message = "Property value must have at most 12 integer digits and 2 decimal places"
    )
    private BigDecimal propertyValue;

    @NotBlank(message = "Property location is required")
    @Size(max = 255, message = "Property location cannot exceed 255 characters")
    private String propertyLocation;

    @NotNull(message = "Previous claims count is required")
    @Min(value = 0, message = "Previous claims count cannot be negative")
    private Integer previousClaimsCount;

    public HomeRiskRequest() {
    }

    public String getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
    }

    public String getPropertyUsage() {
        return propertyUsage;
    }

    public void setPropertyUsage(String propertyUsage) {
        this.propertyUsage = propertyUsage;
    }

    public Integer getConstructionYear() {
        return constructionYear;
    }

    public void setConstructionYear(Integer constructionYear) {
        this.constructionYear = constructionYear;
    }

    public BigDecimal getPropertyValue() {
        return propertyValue;
    }

    public void setPropertyValue(BigDecimal propertyValue) {
        this.propertyValue = propertyValue;
    }

    public String getPropertyLocation() {
        return propertyLocation;
    }

    public void setPropertyLocation(String propertyLocation) {
        this.propertyLocation = propertyLocation;
    }

    public Integer getPreviousClaimsCount() {
        return previousClaimsCount;
    }

    public void setPreviousClaimsCount(Integer previousClaimsCount) {
        this.previousClaimsCount = previousClaimsCount;
    }
}