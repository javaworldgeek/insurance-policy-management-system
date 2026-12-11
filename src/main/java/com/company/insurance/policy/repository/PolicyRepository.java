
package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.Policy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PolicyRepository
        extends JpaRepository<Policy, UUID> {

        // Retrieve all policies belonging to a customer
        List<Policy> findByCustomer_Id(UUID customerId);
}
