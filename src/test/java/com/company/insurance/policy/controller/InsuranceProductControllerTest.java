
package com.company.insurance.policy.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.policy.dto.InsuranceProductResponse;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.service.InsuranceProductService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InsuranceProductController.class)
@Import(GlobalExceptionHandler.class)
class InsuranceProductControllerTest {

    private static final String BASE_URL = "/api/v1/products";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InsuranceProductService insuranceProductService;

    // 1. Retrieve all products

    @Test
    void shouldReturnAllProducts() throws Exception {

        UUID productId = UUID.randomUUID();

        when(insuranceProductService.getAllProducts())
                .thenReturn(List.of(buildProductResponse(productId)));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$[0].productCode")
                        .value("HLT001"))
                .andExpect(jsonPath("$[0].productName")
                        .value("Health Insurance"))
                .andExpect(jsonPath("$[0].active")
                        .value(true));

        verify(insuranceProductService).getAllProducts();
    }

    // 2. Return empty product list

    @Test
    void shouldReturnEmptyListWhenNoProductsExist() throws Exception {

        when(insuranceProductService.getAllProducts())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(insuranceProductService).getAllProducts();
    }

    // 3. Retrieve product by ID

    @Test
    void shouldReturnProductWhenIdExists() throws Exception {

        UUID productId = UUID.randomUUID();

        when(insuranceProductService.getProductById(productId))
                .thenReturn(buildProductResponse(productId));

        mockMvc.perform(get(BASE_URL + "/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.productCode")
                        .value("HLT001"))
                .andExpect(jsonPath("$.productName")
                        .value("Health Insurance"))
                .andExpect(jsonPath("$.active")
                        .value(true));

        verify(insuranceProductService).getProductById(productId);
    }

    // 4. Return 404 when product does not exist

    @Test
    void shouldReturn404WhenProductDoesNotExist() throws Exception {

        UUID productId = UUID.randomUUID();

        when(insuranceProductService.getProductById(productId))
                .thenThrow(new InsuranceProductNotFoundException(productId));

        mockMvc.perform(get(BASE_URL + "/" + productId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        verify(insuranceProductService).getProductById(productId);
    }

    // 5. Retrieve active products

    @Test
    void shouldReturnActiveProducts() throws Exception {

        UUID productId = UUID.randomUUID();

        when(insuranceProductService.getActiveProducts())
                .thenReturn(List.of(buildProductResponse(productId)));

        mockMvc.perform(get(BASE_URL + "/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$[0].active")
                        .value(true));

        verify(insuranceProductService).getActiveProducts();
    }

    private InsuranceProductResponse buildProductResponse(UUID productId) {

        return new InsuranceProductResponse(
                productId,
                "HLT001",
                "Health Insurance",
                new BigDecimal("0.015000"),
                true,
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 2, 10, 0)
        );
    }
}