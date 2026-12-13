
package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.repository.CustomerRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(TestcontainersConfiguration.class)
class CustomerRepositoryIntegrationTest {

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldSaveAndRetrieveCustomerFromPostgresContainer() {

        String email = uniqueEmail("integration");

        Customer savedCustomer =
                customerRepository.saveAndFlush(buildCustomer(email));

        assertThat(savedCustomer.getId()).isNotNull();

        var retrievedCustomer =
                customerRepository.findById(savedCustomer.getId());

        assertThat(retrievedCustomer).isPresent();
        assertThat(retrievedCustomer.get().getEmail()).isEqualTo(email);
        assertThat(retrievedCustomer.get().getFirstName())
                .isEqualTo("John");
    }

    @Test
    void shouldFindCustomerById() {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("find")));

        var result =
                customerRepository.findById(savedCustomer.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedCustomer.getId());
    }

    @Test
    void shouldReturnAllCustomers() {

        Customer firstCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("first")));

        Customer secondCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("second")));

        var customers = customerRepository.findAll();

        assertThat(customers)
                .extracting(Customer::getId)
                .contains(firstCustomer.getId(), secondCustomer.getId());
    }

    @Test
    void shouldDeleteCustomerById() {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("delete")));

        UUID customerId = savedCustomer.getId();

        customerRepository.deleteById(customerId);
        customerRepository.flush();

        assertThat(customerRepository.existsById(customerId)).isFalse();
    }

    @Test
    void shouldRejectDuplicateEmail() {

        String email = uniqueEmail("duplicate");

        customerRepository.saveAndFlush(buildCustomer(email));

        Customer duplicateCustomer = buildCustomer(email);

        assertThatThrownBy(
                () -> customerRepository.saveAndFlush(duplicateCustomer)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldPopulateAuditTimestampsWhenCustomerIsCreated() {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("audit")));

        assertThat(savedCustomer.getCreatedAt()).isNotNull();
        assertThat(savedCustomer.getUpdatedAt()).isNotNull();
    }

    @Test
    void shouldUpdateUpdatedAtWhenCustomerIsModified()
            throws InterruptedException {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("update")));

        LocalDateTime originalUpdatedAt =
                savedCustomer.getUpdatedAt();

        Thread.sleep(20);

        savedCustomer.setFirstName("Jonathan");

        Customer updatedCustomer =
                customerRepository.saveAndFlush(savedCustomer);

        assertThat(updatedCustomer.getFirstName())
                .isEqualTo("Jonathan");

        assertThat(updatedCustomer.getUpdatedAt())
                .isAfter(originalUpdatedAt);
    }

    private Customer buildCustomer(String email) {

        return new Customer(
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