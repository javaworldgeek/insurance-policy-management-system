
package com.company.insurance.policy.controller;

import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.service.PolicyApplicationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/applications")
public class PolicyApplicationController {

    private final PolicyApplicationService policyApplicationService;

    // Constructor Injection
    public PolicyApplicationController(
            PolicyApplicationService policyApplicationService) {
        this.policyApplicationService = policyApplicationService;
    }

    // Get all applications
    @GetMapping
    public ResponseEntity<List<PolicyApplicationResponse>>
            getAllApplications() {

        return ResponseEntity.ok(
                policyApplicationService.getAllApplications()
        );
    }

    // Get application by ID
    @GetMapping("/{id}")
    public ResponseEntity<PolicyApplicationResponse>
            getApplicationById(@PathVariable UUID id) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationById(id)
        );
    }

    // Get applications by customer ID
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<PolicyApplicationResponse>>
            getApplicationsByCustomer(@PathVariable UUID customerId) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationsByCustomer(customerId)
        );
    }

    // Get applications by status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<PolicyApplicationResponse>>
            getApplicationsByStatus(@PathVariable String status) {

        return ResponseEntity.ok(
                policyApplicationService.getApplicationsByStatus(status)
        );
    }
}