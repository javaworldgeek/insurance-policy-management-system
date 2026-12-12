
package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.CustomerRequest;
import com.company.insurance.policy.dto.CustomerResponse;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.exception.CustomerNotFoundException;
import com.company.insurance.policy.repository.CustomerRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Customer Service Unit Tests")
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private MeterRegistry meterRegistry;

    @Mock
    private Counter customerCreatedCounter;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {

        // Configure the metric registry mock
        when(meterRegistry.counter(
                "insurance.customers.created",
                "module", "customer"
        )).thenReturn(customerCreatedCounter);

        // Manually construct the service after configuring mocks
        customerService = new CustomerService(
                customerRepository,
                meterRegistry
        );
    }

    @Test
    @DisplayName("Should create customer successfully")
    void shouldCreateCustomerSuccessfully() {

        // Arrange
        CustomerRequest request = new CustomerRequest(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );

        UUID customerId = UUID.randomUUID();

        Customer savedCustomer = new Customer(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );

        savedCustomer.setId(customerId);

        when(customerRepository.save(any(Customer.class)))
                .thenReturn(savedCustomer);

        // Act
        CustomerResponse response =
                customerService.createCustomer(request);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(customerId);
        assertThat(response.getFirstName()).isEqualTo("John");
        assertThat(response.getLastName()).isEqualTo("Smith");
        assertThat(response.getEmail())
                .isEqualTo("john.smith@example.com");
        assertThat(response.getPhone()).isEqualTo("9876543210");

        verify(customerRepository, times(1))
                .save(any(Customer.class));

        verify(customerCreatedCounter, times(1))
                .increment();
    }

    @Test
    @DisplayName("Should map customer request to entity correctly")
    void shouldMapCustomerRequestToEntityCorrectly() {

        // Arrange
        CustomerRequest request = new CustomerRequest(
                "David",
                "Miller",
                "david@example.com",
                "9876500000"
        );

        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> {
                    Customer customer = invocation.getArgument(0);
                    customer.setId(UUID.randomUUID());
                    return customer;
                });

        // Act
        customerService.createCustomer(request);

        // Assert
        ArgumentCaptor<Customer> customerCaptor =
                ArgumentCaptor.forClass(Customer.class);

        verify(customerRepository).save(customerCaptor.capture());

        Customer capturedCustomer = customerCaptor.getValue();

        assertThat(capturedCustomer.getFirstName()).isEqualTo("David");
        assertThat(capturedCustomer.getLastName()).isEqualTo("Miller");
        assertThat(capturedCustomer.getEmail())
                .isEqualTo("david@example.com");
        assertThat(capturedCustomer.getPhone())
                .isEqualTo("9876500000");
    }

    @Test
    @DisplayName("Should not increment metric when customer creation fails")
    void shouldNotIncrementMetricWhenCustomerCreationFails() {

        // Arrange
        CustomerRequest request = new CustomerRequest(
                "John",
                "Smith",
                "john@example.com",
                "9876543210"
        );

        when(customerRepository.save(any(Customer.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Duplicate customer email"
                ));

        // Act and Assert
        assertThrows(
                DataIntegrityViolationException.class,
                () -> customerService.createCustomer(request)
        );

        verify(customerRepository).save(any(Customer.class));

        verify(customerCreatedCounter, never()).increment();
    }

    @Test
    @DisplayName("Should return customer when customer ID exists")
    void shouldReturnCustomerWhenCustomerIdExists() {

        // Arrange
        UUID customerId = UUID.randomUUID();

        Customer customer = new Customer(
                "Robert",
                "Brown",
                "robert@example.com",
                "9876500000"
        );

        customer.setId(customerId);

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.of(customer));

        // Act
        CustomerResponse response =
                customerService.getCustomerById(customerId);

        // Assert
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(customerId);
        assertThat(response.getFirstName()).isEqualTo("Robert");
        assertThat(response.getLastName()).isEqualTo("Brown");
        assertThat(response.getEmail())
                .isEqualTo("robert@example.com");

        verify(customerRepository, times(1))
                .findById(customerId);
    }

    @Test
    @DisplayName("Should throw exception when customer does not exist")
    void shouldThrowExceptionWhenCustomerDoesNotExist() {

        // Arrange
        UUID customerId = UUID.randomUUID();

        when(customerRepository.findById(customerId))
                .thenReturn(Optional.empty());

        // Act and Assert
        assertThrows(
                CustomerNotFoundException.class,
                () -> customerService.getCustomerById(customerId)
        );

        verify(customerRepository, times(1))
                .findById(customerId);
    }

    @Test
    @DisplayName("Should return all customers")
    void shouldReturnAllCustomers() {

        // Arrange
        Customer customer1 = new Customer(
                "John",
                "Smith",
                "john@example.com",
                "9876543210"
        );

        customer1.setId(UUID.randomUUID());

        Customer customer2 = new Customer(
                "David",
                "Miller",
                "david@example.com",
                "9876500000"
        );

        customer2.setId(UUID.randomUUID());

        when(customerRepository.findAll())
                .thenReturn(List.of(customer1, customer2));

        // Act
        List<CustomerResponse> responses =
                customerService.getAllCustomers();

        // Assert
        assertThat(responses).hasSize(2);

        assertThat(responses)
                .extracting(CustomerResponse::getFirstName)
                .containsExactly("John", "David");

        assertThat(responses)
                .extracting(CustomerResponse::getEmail)
                .containsExactly(
                        "john@example.com",
                        "david@example.com"
                );

        verify(customerRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("Should return empty list when no customers exist")
    void shouldReturnEmptyListWhenNoCustomersExist() {

        // Arrange
        when(customerRepository.findAll())
                .thenReturn(List.of());

        // Act
        List<CustomerResponse> responses =
                customerService.getAllCustomers();

        // Assert
        assertThat(responses).isNotNull().isEmpty();

        verify(customerRepository, times(1)).findAll();
    }
}