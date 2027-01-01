package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.Policy;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface PolicyRepository
        extends JpaRepository<Policy, UUID> {

    @EntityGraph(attributePaths = {"customer", "insuranceProduct"})
    List<Policy> findByCustomer_Id(UUID customerId);

    @Query(
        value = "SELECT nextval('public.policy_number_seq')",
        nativeQuery = true
    )
    Long getNextPolicyNumberSequence();
}
