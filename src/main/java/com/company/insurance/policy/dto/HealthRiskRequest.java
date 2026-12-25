package com.company.insurance.policy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Schema(
        name = "HealthRiskRequest",
        description = "Health insurance risk information supplied for a policy application."
)
public class HealthRiskRequest {

    @Schema(
            description = "Indicates whether the family medical declaration has been made.",
            example = "true",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Family medical declaration is required")
    private Boolean familyMedicalDeclaration;

    @Schema(
            description = "Number of previous claims reported for the family. Must be zero or greater.",
            example = "1",
            minimum = "0",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Previous family claims count is required")
    @Min(value = 0, message = "Previous family claims count cannot be negative")
    private Integer previousFamilyClaimsCount;

    @Schema(
            description = "Insured family members included in the health risk assessment. At least one member is required, with a maximum of 20.",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotEmpty(message = "At least one insured member is required")
    @Size(max = 20, message = "Maximum 20 insured members are allowed")
    @Valid
    private List<HealthRiskMemberRequest> members = new ArrayList<>();

    public HealthRiskRequest() {
    }

    public Boolean getFamilyMedicalDeclaration() {
        return familyMedicalDeclaration;
    }

    public void setFamilyMedicalDeclaration(Boolean familyMedicalDeclaration) {
        this.familyMedicalDeclaration = familyMedicalDeclaration;
    }

    public Integer getPreviousFamilyClaimsCount() {
        return previousFamilyClaimsCount;
    }

    public void setPreviousFamilyClaimsCount(Integer previousFamilyClaimsCount) {
        this.previousFamilyClaimsCount = previousFamilyClaimsCount;
    }

    public List<HealthRiskMemberRequest> getMembers() {
        return members;
    }

    public void setMembers(List<HealthRiskMemberRequest> members) {
        this.members = members;
    }

    @Schema(
            name = "HealthRiskMemberRequest",
            description = "Health risk information for an individual insured member."
    )
    public static class HealthRiskMemberRequest {

        @Schema(
                description = "Name of the insured member.",
                example = "John Smith",
                maxLength = 150,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Member name is required")
        @Size(max = 150, message = "Member name cannot exceed 150 characters")
        private String memberName;

        @Schema(
                description = "Relationship of the insured member to the policyholder.",
                example = "SELF",
                allowableValues = {"SELF", "SPOUSE", "CHILD", "PARENT"},
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotBlank(message = "Relationship is required")
        @Pattern(
                regexp = "SELF|SPOUSE|CHILD|PARENT",
                message = "Relationship must be SELF, SPOUSE, CHILD or PARENT"
        )
        private String relationship;

        @Schema(
                description = "Date of birth of the insured member.",
                example = "1992-05-15",
                type = "string",
                format = "date",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Date of birth is required")
        private LocalDate dateOfBirth;

        @Schema(
                description = "Indicates whether the insured member has pre-existing medical conditions.",
                example = "false",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Pre-existing conditions declaration is required")
        private Boolean preExistingConditions;

        @Schema(
                description = "Number of previous claims reported by this insured member. Must be zero or greater.",
                example = "0",
                minimum = "0",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "Previous claims count is required")
        @Min(value = 0, message = "Previous claims count cannot be negative")
        private Integer previousClaimsCount;

        public HealthRiskMemberRequest() {
        }

        public String getMemberName() {
            return memberName;
        }

        public void setMemberName(String memberName) {
            this.memberName = memberName;
        }

        public String getRelationship() {
            return relationship;
        }

        public void setRelationship(String relationship) {
            this.relationship = relationship;
        }

        public LocalDate getDateOfBirth() {
            return dateOfBirth;
        }

        public void setDateOfBirth(LocalDate dateOfBirth) {
            this.dateOfBirth = dateOfBirth;
        }

        public Boolean getPreExistingConditions() {
            return preExistingConditions;
        }

        public void setPreExistingConditions(Boolean preExistingConditions) {
            this.preExistingConditions = preExistingConditions;
        }

        public Integer getPreviousClaimsCount() {
            return previousClaimsCount;
        }

        public void setPreviousClaimsCount(Integer previousClaimsCount) {
            this.previousClaimsCount = previousClaimsCount;
        }
    }
}