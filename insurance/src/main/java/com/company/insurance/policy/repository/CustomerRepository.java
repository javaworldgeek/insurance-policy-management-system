
package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CustomerRepository
        extends JpaRepository<Customer, UUID> {
}
