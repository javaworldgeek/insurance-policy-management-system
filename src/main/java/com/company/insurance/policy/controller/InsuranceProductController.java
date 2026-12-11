
package com.company.insurance.policy.controller;

import com.company.insurance.policy.dto.InsuranceProductResponse;
import com.company.insurance.policy.service.InsuranceProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class InsuranceProductController {

    private final InsuranceProductService insuranceProductService;

    // Constructor Injection
    public InsuranceProductController(
            InsuranceProductService insuranceProductService) {
        this.insuranceProductService = insuranceProductService;
    }

    // Get all insurance products
    @GetMapping
    public ResponseEntity<List<InsuranceProductResponse>> getAllProducts() {

        return ResponseEntity.ok(
                insuranceProductService.getAllProducts()
        );
    }

    // Get insurance product by ID
    @GetMapping("/{id}")
    public ResponseEntity<InsuranceProductResponse> getProductById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                insuranceProductService.getProductById(id)
        );
    }

    // Get all active insurance products
    @GetMapping("/active")
    public ResponseEntity<List<InsuranceProductResponse>> getActiveProducts() {

        return ResponseEntity.ok(
                insuranceProductService.getActiveProducts()
        );
    }
}