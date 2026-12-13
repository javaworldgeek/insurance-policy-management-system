package com.company.insurance.policy.repository;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.policy.entity.Customer;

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

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import(TestcontainersConfiguration.class)
class CustomerRepositoryTest {

    @Autowired
    private CustomerRepository customerRepository;

    // 1. Save customer and verify generated fields
    @Test
    void shouldSaveCustomerSuccessfully() {

        Customer customer = buildCustomer(uniqueEmail("john"));

        Customer savedCustomer =
                customerRepository.saveAndFlush(customer);

        assertThat(savedCustomer.getId()).isNotNull();
        assertThat(savedCustomer.getFirstName()).isEqualTo("John");
        assertThat(savedCustomer.getLastName()).isEqualTo("Smith");
        assertThat(savedCustomer.getEmail()).isEqualTo(customer.getEmail());

        // Verify @PrePersist lifecycle callback
        assertThat(savedCustomer.getCreatedAt()).isNotNull();
        assertThat(savedCustomer.getUpdatedAt()).isNotNull();
    }

    // 2. Find customer by ID
    @Test
    void shouldFindCustomerById() {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("find")));

        UUID customerId = savedCustomer.getId();

        var result = customerRepository.findById(customerId);

        assertThat(result).isPresent();
        assertThat(result.get().getEmail())
                .isEqualTo(savedCustomer.getEmail());
    }

    // 3. Retrieve all customers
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

    // 4. Delete customer by ID
    @Test
    void shouldDeleteCustomerById() {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("delete")));

        UUID customerId = savedCustomer.getId();

        customerRepository.deleteById(customerId);
        customerRepository.flush();

        assertThat(customerRepository.existsById(customerId))
                .isFalse();
    }

    // 5. Enforce unique email constraint
    @Test
    void shouldRejectDuplicateEmail() {

        String email = uniqueEmail("duplicate");

        customerRepository.saveAndFlush(
                buildCustomer(email));

        Customer duplicateCustomer = buildCustomer(email);

        assertThatThrownBy(
                () -> customerRepository.saveAndFlush(duplicateCustomer)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    // 6. Verify @PreUpdate lifecycle callback
    @Test
    void shouldUpdateUpdatedAtWhenCustomerIsModified()
            throws InterruptedException {

        Customer savedCustomer =
                customerRepository.saveAndFlush(
                        buildCustomer(uniqueEmail("update")));

        LocalDateTime originalUpdatedAt =
                savedCustomer.getUpdatedAt();

        // Ensure timestamp difference
        Thread.sleep(20);

        savedCustomer.setFirstName("Jonathan");

        Customer updatedCustomer =
                customerRepository.saveAndFlush(savedCustomer);

        assertThat(updatedCustomer.getFirstName())
                .isEqualTo("Jonathan");

        assertThat(updatedCustomer.getUpdatedAt())
                .isAfter(originalUpdatedAt);
    }

    // Helper method to create customer
    private Customer buildCustomer(String email) {

        return new Customer(
                "John",
                "Smith",
                email,
                "9876543210"
        );
    }

    // Generate unique email for each test
    private String uniqueEmail(String prefix) {

        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }
}