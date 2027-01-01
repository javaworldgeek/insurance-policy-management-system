package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.InsuranceProductResponse;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.repository.InsuranceProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InsuranceProductService {

    private final InsuranceProductRepository insuranceProductRepository;

    // Constructor Injection
    public InsuranceProductService(
            InsuranceProductRepository insuranceProductRepository) {
        this.insuranceProductRepository = insuranceProductRepository;
    }

    // Get all insurance products
    public List<InsuranceProductResponse> getAllProducts() {

        return insuranceProductRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // Get insurance product by ID
    public InsuranceProductResponse getProductById(UUID id) {

        InsuranceProduct product = insuranceProductRepository
                .findById(id)
                .orElseThrow(() ->
                        new InsuranceProductNotFoundException(id));

        return mapToResponse(product);
    }

    // Get all active insurance products
    public List<InsuranceProductResponse> getActiveProducts() {

        return insuranceProductRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    // Entity to DTO mapping
    private InsuranceProductResponse mapToResponse(
            InsuranceProduct product) {

        return new InsuranceProductResponse(
                product.getId(),
                product.getProductCode(),
                product.getProductName(),
                product.getPremiumRate(),
                product.getActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}