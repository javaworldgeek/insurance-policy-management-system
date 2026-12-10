
package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.PolicyApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PolicyApplicationRepository
        extends JpaRepository<PolicyApplication, UUID> {
}
