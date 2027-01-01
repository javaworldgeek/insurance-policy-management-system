package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyApplicationRepository
        extends JpaRepository<PolicyApplication, UUID> {

    // Find applications belonging to a customer
    List<PolicyApplication> findByCustomer_Id(UUID customerId);

    // Find applications by status
    List<PolicyApplication> findByStatusIgnoreCase(String status);

    // Generate the next application number sequence value
    @Query(
            value = "SELECT nextval('public.application_number_seq')",
            nativeQuery = true
    )
    Long getNextApplicationNumberSequence();

    // Retrieve and lock an application for lifecycle operations
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT application
            FROM PolicyApplication application
            WHERE application.id = :applicationId
            """)
    Optional<PolicyApplication> findByIdForUpdate(
            @Param("applicationId") UUID applicationId
    );
}