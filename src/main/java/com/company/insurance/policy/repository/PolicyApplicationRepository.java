
package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PolicyApplicationRepository
        extends JpaRepository<PolicyApplication, UUID> {

        // Find applications belonging to a customer
        List<PolicyApplication> findByCustomer_Id(UUID customerId);

        // Find applications by status
        List<PolicyApplication> findByStatusIgnoreCase(String status);
}
