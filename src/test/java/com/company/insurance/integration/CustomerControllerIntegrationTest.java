package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.repository.CustomerRepository;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CustomerControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldCreateCustomerSuccessfully() throws Exception {

        CustomerRequest request = buildRequest(uniqueEmail("create"));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Smith"))
                .andExpect(jsonPath("$.email").value(request.getEmail()));
    }

    @Test
    void shouldRetrieveCustomerById() throws Exception {

        Customer customer = customerRepository.save(
                new Customer(
                        "John",
                        "Smith",
                        uniqueEmail("retrieve"),
                        "9876543210"
                )
        );

        mockMvc.perform(get("/api/v1/customers/{id}", customer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customer.getId().toString()))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.email").value(customer.getEmail()));
    }

    @Test
    void shouldRetrieveAllCustomers() throws Exception {

        Customer firstCustomer = customerRepository.save(
                new Customer("John", "Smith", uniqueEmail("first"), "9876543210")
        );

        Customer secondCustomer = customerRepository.save(
                new Customer("Jane", "Doe", uniqueEmail("second"), "9876543211")
        );

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id",
                        hasItem(firstCustomer.getId().toString())))
                .andExpect(jsonPath("$[*].id",
                        hasItem(secondCustomer.getId().toString())));
    }

    @Test
    void shouldReturn404WhenCustomerDoesNotExist() throws Exception {

        UUID unknownCustomerId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/customers/{id}", unknownCustomerId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Customer not found with ID: " + unknownCustomerId));
    }

    @Test
    void shouldReturn400WhenCustomerRequestIsInvalid() throws Exception {

        CustomerRequest invalidRequest =
                new CustomerRequest("", "", "invalid-email", "9876543210");

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details",
                        hasItem(org.hamcrest.Matchers.containsString("firstName"))))
                .andExpect(jsonPath("$.details",
                        hasItem(org.hamcrest.Matchers.containsString("lastName"))))
                .andExpect(jsonPath("$.details",
                        hasItem(org.hamcrest.Matchers.containsString("email"))));
    }

    private CustomerRequest buildRequest(String email) {
        return new CustomerRequest(
                "John",
                "Smith",
                email,
                "9876543210"
        );
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }
}