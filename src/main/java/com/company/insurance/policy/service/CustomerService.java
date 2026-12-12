
package com.company.insurance.policy.service;

import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.repository.CustomerRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CustomerService {

    private static final Logger log =
            LoggerFactory.getLogger(CustomerService.class);

    private final CustomerRepository customerRepository;
    private final Counter customerCreatedCounter;

    // Constructor injection
    public CustomerService(
            CustomerRepository customerRepository,
            MeterRegistry meterRegistry) {

        this.customerRepository = customerRepository;

        this.customerCreatedCounter = meterRegistry.counter(
                "insurance.customers.created",
                "module", "customer"
        );
    }

    // 1. Create Customer
    public CustomerResponse createCustomer(CustomerRequest request) {

        log.info("Creating a new customer");

        // Convert Request DTO to Entity
        Customer customer = new Customer();

        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());

        // Save customer in database
        Customer savedCustomer = customerRepository.save(customer);

        // Increment metric after successful save
        customerCreatedCounter.increment();

        log.info(
                "Customer created successfully | customerId={}",
                savedCustomer.getId()
        );

        // Convert Entity to Response DTO
        return mapToResponse(savedCustomer);
    }

    // 2. Get Customer By ID
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(UUID customerId) {

        log.info("Fetching customer with id: {}", customerId);

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(customerId));

        return mapToResponse(customer);
    }

    // 3. Get All Customers
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {

        log.debug("Fetching all customers");

        return customerRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Entity to Response DTO conversion
    private CustomerResponse mapToResponse(Customer customer) {

        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getCreatedAt(),
                customer.getUpdatedAt()
        );
    }
}