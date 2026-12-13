
package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.config.MetricsTestConfiguration;
import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.repository.CustomerRepository;
import com.company.insurance.policy.service.CustomerService;

import io.micrometer.core.instrument.MeterRegistry;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        TestcontainersConfiguration.class,
        MetricsTestConfiguration.class,
        CustomerService.class
})
class CustomerServiceIntegrationTest {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void shouldCreateCustomerSuccessfully() {

        CustomerRequest request = buildRequest(uniqueEmail("create"));

        CustomerResponse response =
                customerService.createCustomer(request);

        assertThat(response.getId()).isNotNull();
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Smith");
        assertThat(response.getEmail()).isEqualTo(request.getEmail());

        assertThat(customerRepository.existsById(response.getId()))
                .isTrue();
    }

    @Test
    void shouldGenerateIdAndAuditTimestampsWhenCustomerIsCreated() {

        CustomerResponse response =
                customerService.createCustomer(
                        buildRequest(uniqueEmail("audit"))
                );

        assertThat(response.getId()).isNotNull();
        assertThat(response.getCreatedAt()).isNotNull();
        assertThat(response.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldRetrieveCustomerById() {

        CustomerResponse createdCustomer =
                customerService.createCustomer(
                        buildRequest(uniqueEmail("retrieve"))
                );

        CustomerResponse retrievedCustomer =
                customerService.getCustomerById(createdCustomer.getId());

        assertThat(retrievedCustomer.getId())
                .isEqualTo(createdCustomer.getId());

        assertThat(retrievedCustomer.getEmail())
                .isEqualTo(createdCustomer.getEmail());
    }

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExist() {

        UUID unknownCustomerId = UUID.randomUUID();

        assertThatThrownBy(
                () -> customerService.getCustomerById(unknownCustomerId)
        ).isInstanceOf(CustomerNotFoundException.class)
         .hasMessageContaining(unknownCustomerId.toString());
    }

    @Test
    void shouldRetrieveAllCustomers() {

        String firstEmail = uniqueEmail("first");
        String secondEmail = uniqueEmail("second");

        customerService.createCustomer(buildRequest(firstEmail));
        customerService.createCustomer(buildRequest(secondEmail));

        List<CustomerResponse> customers =
                customerService.getAllCustomers();

        assertThat(customers)
                .extracting(CustomerResponse::getEmail)
                .contains(firstEmail, secondEmail);
    }

    @Test
    void shouldIncrementCustomerCreatedMetric() {

        double initialCount = meterRegistry.counter(
                "insurance.customers.created",
                "module", "customer"
        ).count();

        customerService.createCustomer(
                buildRequest(uniqueEmail("metric"))
        );

        double updatedCount = meterRegistry.counter(
                "insurance.customers.created",
                "module", "customer"
        ).count();

        assertThat(updatedCount).isEqualTo(initialCount + 1);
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