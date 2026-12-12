
package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.InsuranceProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InsuranceProductRepository
        extends JpaRepository<InsuranceProduct, UUID> {

        List<InsuranceProduct> findByActiveTrue();
}
