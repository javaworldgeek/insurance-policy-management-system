package com.company.insurance.policy.controller;

import com.company.insurance.exception.GlobalExceptionHandler;
import com.company.insurance.policy.dto.PolicyApplicationRequest;
import com.company.insurance.policy.dto.PolicyApplicationResponse;
import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.exception.InactiveInsuranceProductException;
import com.company.insurance.policy.exception.InsuranceProductNotFoundException;
import com.company.insurance.policy.exception.PolicyApplicationNotFoundException;
import com.company.insurance.policy.service.PolicyApplicationService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PolicyApplicationController.class)
@Import(GlobalExceptionHandler.class)
class PolicyApplicationControllerTest {

    private static final String BASE_URL = "/api/v1/applications";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PolicyApplicationService policyApplicationService;

    // 1. Retrieve all applications

    @Test
    void shouldReturnAllApplications() throws Exception {

        UUID applicationId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(policyApplicationService.getAllApplications())
                .thenReturn(List.of(
                        buildApplicationResponse(applicationId, customerId)
                ));

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(applicationId.toString()))
                .andExpect(jsonPath("$[0].applicationNumber")
                        .value("APP-2026-001"))
                .andExpect(jsonPath("$[0].customerName")
                        .value("John Smith"))
                .andExpect(jsonPath("$[0].productName")
                        .value("Health Insurance"))
                .andExpect(jsonPath("$[0].status")
                        .value("SUBMITTED"));

        verify(policyApplicationService).getAllApplications();
    }

    // 2. Return empty application list

    @Test
    void shouldReturnEmptyListWhenNoApplicationsExist() throws Exception {

        when(policyApplicationService.getAllApplications())
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(policyApplicationService).getAllApplications();
    }

    // 3. Retrieve application by ID

    @Test
    void shouldReturnApplicationWhenIdExists() throws Exception {

        UUID applicationId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(policyApplicationService.getApplicationById(applicationId))
                .thenReturn(
                        buildApplicationResponse(applicationId, customerId)
                );

        mockMvc.perform(get(BASE_URL + "/" + applicationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(applicationId.toString()))
                .andExpect(jsonPath("$.applicationNumber")
                        .value("APP-2026-001"))
                .andExpect(jsonPath("$.status")
                        .value("SUBMITTED"));

        verify(policyApplicationService)
                .getApplicationById(applicationId);
    }

    // 4. Return 404 when application does not exist

    @Test
    void shouldReturn404WhenApplicationDoesNotExist() throws Exception {

        UUID applicationId = UUID.randomUUID();

        when(policyApplicationService.getApplicationById(applicationId))
                .thenThrow(
                        new PolicyApplicationNotFoundException(applicationId)
                );

        mockMvc.perform(get(BASE_URL + "/" + applicationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        verify(policyApplicationService)
                .getApplicationById(applicationId);
    }

    // 5. Retrieve applications by customer ID

    @Test
    void shouldReturnApplicationsForCustomer() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();

        when(policyApplicationService.getApplicationsByCustomer(customerId))
                .thenReturn(List.of(
                        buildApplicationResponse(applicationId, customerId)
                ));

        mockMvc.perform(get(BASE_URL + "/customer/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$[0].applicationNumber")
                        .value("APP-2026-001"));

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);
    }

    // 6. Retrieve applications by status

    @Test
    void shouldReturnApplicationsByStatus() throws Exception {

        UUID applicationId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        when(policyApplicationService.getApplicationsByStatus("SUBMITTED"))
                .thenReturn(List.of(
                        buildApplicationResponse(applicationId, customerId)
                ));

        mockMvc.perform(get(BASE_URL + "/status/SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status")
                        .value("SUBMITTED"));

        verify(policyApplicationService)
                .getApplicationsByStatus("SUBMITTED");
    }

    // 7. Return empty list when customer has no applications

    @Test
    void shouldReturnEmptyListWhenCustomerHasNoApplications()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        when(policyApplicationService.getApplicationsByCustomer(customerId))
                .thenReturn(List.of());

        mockMvc.perform(get(BASE_URL + "/customer/" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(policyApplicationService)
                .getApplicationsByCustomer(customerId);
    }

    // 8. Create application successfully - HTTP 201

    @Test
    void shouldCreateApplicationSuccessfully() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID applicationId = UUID.randomUUID();

        PolicyApplicationResponse response =
                buildApplicationResponse(applicationId, customerId);

        when(policyApplicationService.createApplication(
                any(PolicyApplicationRequest.class)))
                .thenReturn(response);

        String requestJson = """
                {
                    "customerId": "%s",
                    "productId": "%s",
                    "requestedStartDate": "2027-01-01",
                    "requestedEndDate": "2027-12-31",
                    "requestedCoverageAmount": 5000000.00
                }
                """.formatted(customerId, productId);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id")
                        .value(applicationId.toString()))
                .andExpect(jsonPath("$.applicationNumber")
                        .value("APP-2026-001"))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.productId")
                        .exists())
                .andExpect(jsonPath("$.status")
                        .value("SUBMITTED"));

        verify(policyApplicationService)
                .createApplication(any(PolicyApplicationRequest.class));
    }

    // 9. Invalid request - HTTP 400

    @Test
    void shouldReturn400WhenCustomerIdIsMissing() throws Exception {

        UUID productId = UUID.randomUUID();

        String requestJson = """
                {
                    "productId": "%s",
                    "requestedStartDate": "2027-01-01",
                    "requestedCoverageAmount": 5000000.00
                }
                """.formatted(productId);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(policyApplicationService);
    }

    // 10. Unknown customer - HTTP 404

    @Test
    void shouldReturn404WhenCustomerDoesNotExist() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        when(policyApplicationService.createApplication(
                any(PolicyApplicationRequest.class)))
                .thenThrow(new CustomerNotFoundException(customerId));

        String requestJson = buildValidRequest(customerId, productId);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        verify(policyApplicationService)
                .createApplication(any(PolicyApplicationRequest.class));
    }

    // 11. Unknown product - HTTP 404

    @Test
    void shouldReturn404WhenProductDoesNotExist() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        when(policyApplicationService.createApplication(
                any(PolicyApplicationRequest.class)))
                .thenThrow(
                        new InsuranceProductNotFoundException(productId)
                );

        String requestJson = buildValidRequest(customerId, productId);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        verify(policyApplicationService)
                .createApplication(any(PolicyApplicationRequest.class));
    }

    // 12. Inactive product - HTTP 422

    @Test
    void shouldReturn422WhenProductIsInactive() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        when(policyApplicationService.createApplication(
                any(PolicyApplicationRequest.class)))
                .thenThrow(
                        new InactiveInsuranceProductException(productId)
                );

        String requestJson = buildValidRequest(customerId, productId);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error")
                        .value("UNPROCESSABLE_ENTITY"));

        verify(policyApplicationService)
                .createApplication(any(PolicyApplicationRequest.class));
    }

    // Helper method to build a valid request

    private String buildValidRequest(UUID customerId, UUID productId) {

        return """
                {
                    "customerId": "%s",
                    "productId": "%s",
                    "requestedStartDate": "2027-01-01",
                    "requestedEndDate": "2027-12-31",
                    "requestedCoverageAmount": 5000000.00
                }
                """.formatted(customerId, productId);
    }

    // Helper method to build application response

    private PolicyApplicationResponse buildApplicationResponse(
            UUID applicationId,
            UUID customerId) {

        return new PolicyApplicationResponse(
                applicationId,
                "APP-2026-001",
                customerId,
                "John Smith",
                UUID.randomUUID(),
                "Health Insurance",
                "SUBMITTED",
                LocalDate.of(2027, 1, 1),
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 2, 10, 0)
        );
    }
}