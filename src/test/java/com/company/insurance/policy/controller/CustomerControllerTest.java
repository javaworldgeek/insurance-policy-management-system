
package com.company.insurance.policy.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.policy.dto.Customer360Response;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.service.Customer360Service;
import com.company.insurance.policy.service.CustomerService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import(GlobalExceptionHandler.class)
class CustomerControllerTest {

    private static final String BASE_URL = "/api/v1/customers";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private Customer360Service customer360Service;

    // 1. Create customer successfully
    @Test
    void shouldCreateCustomerSuccessfully() throws Exception {

        UUID customerId = UUID.randomUUID();

        CustomerResponse response = buildCustomerResponse(customerId);

        when(customerService.createCustomer(any()))
                .thenReturn(response);

        String requestJson = """
                {
                    "firstName": "John",
                    "lastName": "Smith",
                    "email": "john.smith@example.com",
                    "phone": "9876543210"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.email").value("john.smith@example.com"));

        verify(customerService).createCustomer(any());
    }

    // 2. Retrieve customer by ID
    @Test
    void shouldReturnCustomerWhenIdExists() throws Exception {

        UUID customerId = UUID.randomUUID();

        when(customerService.getCustomerById(customerId))
                .thenReturn(buildCustomerResponse(customerId));

        mockMvc.perform(get(BASE_URL + "/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.email").value("john.smith@example.com"));

        verify(customerService).getCustomerById(customerId);
    }

    // 3. Return 404 when customer does not exist
    @Test
    void shouldReturn404WhenCustomerDoesNotExist() throws Exception {

        UUID customerId = UUID.randomUUID();

        when(customerService.getCustomerById(customerId))
                .thenThrow(new CustomerNotFoundException(customerId));

        mockMvc.perform(get(BASE_URL + "/" + customerId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    // 4. Retrieve all customers
    @Test
    void shouldReturnAllCustomers() throws Exception {

        UUID firstCustomerId = UUID.randomUUID();
        UUID secondCustomerId = UUID.randomUUID();

        when(customerService.getAllCustomers())
                .thenReturn(List.of(
                        buildCustomerResponse(firstCustomerId),
                        buildCustomerResponse(secondCustomerId)
                ));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(firstCustomerId.toString()))
                .andExpect(jsonPath("$[1].id").value(secondCustomerId.toString()));

        verify(customerService).getAllCustomers();
    }

    // 5. Return empty list when no customers exist
    @Test
    void shouldReturnEmptyListWhenNoCustomersExist() throws Exception {

        when(customerService.getAllCustomers())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // 6. Reject invalid customer request
    @Test
    void shouldReturn400WhenCustomerRequestIsInvalid() throws Exception {

        String invalidRequestJson = """
                {
                    "firstName": "",
                    "lastName": "Smith",
                    "email": "invalid-email",
                    "phone": "9876543210"
                }
                """;

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Validation failed"));
    }

    // 7. Reject malformed JSON
    @Test
    void shouldReturn400WhenJsonIsMalformed() throws Exception {

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Malformed or invalid JSON request body"));
    }

    // 8. Retrieve consolidated Customer 360 information
    @Test
    void shouldReturnCustomer360ResponseSuccessfully() throws Exception {

        UUID customerId = UUID.randomUUID();

        CustomerResponse customerResponse =
                buildCustomerResponse(customerId);

        Customer360Response customer360Response =
                new Customer360Response(
                        customerResponse,
                        List.of(),
                        List.of()
                );

        when(customer360Service.getCustomer360(customerId))
                .thenReturn(customer360Response);

        mockMvc.perform(get(BASE_URL + "/" + customerId + "/360"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.id")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.customer.firstName")
                        .value("John"))
                .andExpect(jsonPath("$.customer.lastName")
                        .value("Smith"))
                .andExpect(jsonPath("$.applications.length()")
                        .value(0))
                .andExpect(jsonPath("$.policies.length()")
                        .value(0));

        verify(customer360Service).getCustomer360(customerId);
    }

    // Helper method to build CustomerResponse
    private CustomerResponse buildCustomerResponse(UUID customerId) {

        CustomerResponse response = new CustomerResponse();

        response.setId(customerId);
        response.setFirstName("John");
        response.setLastName("Smith");
        response.setEmail("john.smith@example.com");
        response.setPhone("9876543210");
        response.setCreatedAt(LocalDateTime.now());
        response.setUpdatedAt(LocalDateTime.now());

        return response;
    }
}