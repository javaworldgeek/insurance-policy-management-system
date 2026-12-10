
package com.company.insurance.policy.service;

import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    // Constructor injection
    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // 1. Create Customer
    public CustomerResponse createCustomer(CustomerRequest request) {

        // Convert Request DTO to Entity
        Customer customer = new Customer();

        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());

        // Save customer in database
        Customer savedCustomer = customerRepository.save(customer);

        // Convert Entity to Response DTO
        return mapToResponse(savedCustomer);
    }

    // 2. Get Customer By ID
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(UUID customerId) {

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() ->
                        new CustomerNotFoundException(customerId));

        return mapToResponse(customer);
    }

    // 3. Get All Customers
    @Transactional(readOnly = true)
    public List<CustomerResponse> getAllCustomers() {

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
