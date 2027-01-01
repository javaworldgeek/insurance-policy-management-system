package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.InsuranceProductResponse;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.repository.InsuranceProductRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InsuranceProductServiceTest {

    @Mock
    private InsuranceProductRepository insuranceProductRepository;

    @InjectMocks
    private InsuranceProductService insuranceProductService;

    private UUID productId;
    private InsuranceProduct insuranceProduct;

    @BeforeEach
    void setUp() {

        productId = UUID.randomUUID();

        insuranceProduct = new InsuranceProduct();

        insuranceProduct.setId(productId);
        insuranceProduct.setProductCode("HLT001");
        insuranceProduct.setProductName("Health Insurance");
        insuranceProduct.setPremiumRate(
                new BigDecimal("0.015000")
        );
        insuranceProduct.setActive(true);

        insuranceProduct.setCreatedAt(
                LocalDateTime.of(2026, 12, 1, 10, 30)
        );

        insuranceProduct.setUpdatedAt(
                LocalDateTime.of(2026, 12, 2, 11, 30)
        );
    }

    // 1. Get all insurance products

    @Test
    void shouldReturnAllInsuranceProducts() {

        when(insuranceProductRepository.findAll())
                .thenReturn(List.of(insuranceProduct));

        List<InsuranceProductResponse> responses =
                insuranceProductService.getAllProducts();

        assertNotNull(responses);
        assertEquals(1, responses.size());

        InsuranceProductResponse response = responses.get(0);

        assertEquals(productId, response.getId());
        assertEquals("HLT001", response.getProductCode());
        assertEquals("Health Insurance", response.getProductName());

        assertEquals(
                new BigDecimal("0.015000"),
                response.getPremiumRate()
        );

        assertTrue(response.getActive());

        assertEquals(
                LocalDateTime.of(2026, 12, 1, 10, 30),
                response.getCreatedAt()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 2, 11, 30),
                response.getUpdatedAt()
        );

        verify(insuranceProductRepository).findAll();
    }

    // 2. No insurance products available

    @Test
    void shouldReturnEmptyListWhenNoProductsExist() {

        when(insuranceProductRepository.findAll())
                .thenReturn(List.of());

        List<InsuranceProductResponse> responses =
                insuranceProductService.getAllProducts();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(insuranceProductRepository).findAll();
    }

    // 3. Get insurance product by ID

    @Test
    void shouldReturnProductWhenIdExists() {

        when(insuranceProductRepository.findById(productId))
                .thenReturn(Optional.of(insuranceProduct));

        InsuranceProductResponse response =
                insuranceProductService.getProductById(productId);

        assertNotNull(response);

        assertEquals(productId, response.getId());
        assertEquals("HLT001", response.getProductCode());
        assertEquals("Health Insurance", response.getProductName());

        assertEquals(
                new BigDecimal("0.015000"),
                response.getPremiumRate()
        );

        assertTrue(response.getActive());

        assertEquals(
                LocalDateTime.of(2026, 12, 1, 10, 30),
                response.getCreatedAt()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 2, 11, 30),
                response.getUpdatedAt()
        );

        verify(insuranceProductRepository).findById(productId);
    }

    // 4. Product not found

    @Test
    void shouldThrowExceptionWhenProductDoesNotExist() {

        UUID unknownProductId = UUID.randomUUID();

        when(insuranceProductRepository.findById(unknownProductId))
                .thenReturn(Optional.empty());

        assertThrows(
                InsuranceProductNotFoundException.class,
                () -> insuranceProductService.getProductById(
                        unknownProductId
                )
        );

        verify(insuranceProductRepository)
                .findById(unknownProductId);
    }

    // 5. Get active insurance products

    @Test
    void shouldReturnActiveInsuranceProducts() {

        when(insuranceProductRepository.findByActiveTrue())
                .thenReturn(List.of(insuranceProduct));

        List<InsuranceProductResponse> responses =
                insuranceProductService.getActiveProducts();

        assertNotNull(responses);
        assertEquals(1, responses.size());

        InsuranceProductResponse response = responses.get(0);

        assertEquals(productId, response.getId());
        assertEquals("HLT001", response.getProductCode());
        assertEquals("Health Insurance", response.getProductName());

        assertEquals(
                new BigDecimal("0.015000"),
                response.getPremiumRate()
        );

        assertTrue(response.getActive());

        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());

        verify(insuranceProductRepository).findByActiveTrue();
    }

    // 6. No active insurance products

    @Test
    void shouldReturnEmptyListWhenNoActiveProductsExist() {

        when(insuranceProductRepository.findByActiveTrue())
                .thenReturn(List.of());

        List<InsuranceProductResponse> responses =
                insuranceProductService.getActiveProducts();

        assertNotNull(responses);
        assertTrue(responses.isEmpty());

        verify(insuranceProductRepository).findByActiveTrue();
    }
}