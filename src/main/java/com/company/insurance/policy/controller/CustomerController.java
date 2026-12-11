
package com.company.insurance.policy.controller;

import com.company.insurance.policy.dto.Customer360Response;
import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.service.Customer360Service;
import com.company.insurance.policy.service.CustomerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final Customer360Service customer360Service;

    // Constructor injection
    public CustomerController(
        CustomerService customerService,
        Customer360Service customer360Service) {

        this.customerService = customerService;
        this.customer360Service = customer360Service;
    }

    // 1. Create Customer
    @PostMapping
    public ResponseEntity<CustomerResponse> createCustomer(
            @RequestBody CustomerRequest request) {

        CustomerResponse response =
                customerService.createCustomer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get Customer By ID
    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> getCustomerById(
            @PathVariable UUID id) {

        CustomerResponse response =
                customerService.getCustomerById(id);

        return ResponseEntity.ok(response);
    }

    // 3. Get All Customers
    @GetMapping
    public ResponseEntity<List<CustomerResponse>> getAllCustomers() {

        List<CustomerResponse> customers =
                customerService.getAllCustomers();

        return ResponseEntity.ok(customers);
    }

    // 4. Get Customer 360 View
    @GetMapping("/{id}/360")
    public ResponseEntity<Customer360Response> getCustomer360(
            @PathVariable UUID id) {

        Customer360Response response =
                customer360Service.getCustomer360(id);

        return ResponseEntity.ok(response);
    }
}
