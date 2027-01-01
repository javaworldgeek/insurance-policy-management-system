package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.payment.dto.PaymentRequest;
import com.company.insurance.payment.dto.PaymentResponse;
import com.company.insurance.payment.entity.IdempotencyRecord;
import com.company.insurance.payment.entity.IdempotencyStatus;
import com.company.insurance.payment.entity.PaymentMethod;
import com.company.insurance.payment.repository.IdempotencyRecordRepository;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PaymentStatusHistoryRepository;
import com.company.insurance.payment.service.IdempotentPaymentService;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.entity.PolicyApplication;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.entity.PolicyVersion;
import com.company.insurance.policy.repository.CustomerRepository;
import com.company.insurance.policy.repository.InsuranceProductRepository;
import com.company.insurance.policy.repository.PolicyApplicationRepository;
import com.company.insurance.policy.repository.PolicyPeriodRepository;
import com.company.insurance.policy.repository.PolicyRepository;
import com.company.insurance.policy.repository.PolicyVersionRepository;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class IdempotencyIntegrationTest {

    @Autowired
    private IdempotentPaymentService idempotentPaymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentStatusHistoryRepository paymentStatusHistoryRepository;

    @Autowired
    private IdempotencyRecordRepository idempotencyRecordRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private InsuranceProductRepository insuranceProductRepository;

    @Autowired
    private PolicyApplicationRepository policyApplicationRepository;

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private PolicyPeriodRepository policyPeriodRepository;

    @Autowired
    private PolicyVersionRepository policyVersionRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldCreatePaymentAndIdempotencyRecordForNewRequest() {

        PolicyPeriod period = createPolicyPeriod();

        PaymentRequest request = createPaymentRequest(
                period.getId(),
                "15000.00",
                "UPI-INT-001"
        );

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();
        long recordsBefore = idempotencyRecordRepository.count();

        PaymentResponse response =
                idempotentPaymentService.recordManualPayment(
                        request, "IDEM-NEW-001");

        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getAmount())
                .isEqualByComparingTo("15000.00");

        assertThat(paymentRepository.count())
                .isEqualTo(paymentsBefore + 1);

        assertThat(paymentStatusHistoryRepository.count())
                .isEqualTo(historiesBefore + 1);

        assertThat(idempotencyRecordRepository.count())
                .isEqualTo(recordsBefore + 1);

        IdempotencyRecord record =
                idempotencyRecordRepository
                        .findByOperationTypeAndIdempotencyKeyForUpdate(
                                "MANUAL_PAYMENT",
                                "IDEM-NEW-001")
                        .orElseThrow();

        assertThat(record.getStatus())
                .isEqualTo(IdempotencyStatus.COMPLETED);

        assertThat(record.getResourceId())
                .isEqualTo(response.getId());

        assertThat(record.getResponseStatus())
                .isEqualTo(HttpStatus.CREATED.value());
    }

    @Test
    void shouldReplayOriginalResponseForRepeatedRequest() {

        PolicyPeriod period = createPolicyPeriod();

        PaymentRequest request = createPaymentRequest(
                period.getId(),
                "15000.00",
                "UPI-INT-002"
        );

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();
        long recordsBefore = idempotencyRecordRepository.count();

        PaymentResponse firstResponse =
                idempotentPaymentService.recordManualPayment(
                        request, "IDEM-REPLAY-001");

        PaymentResponse secondResponse =
                idempotentPaymentService.recordManualPayment(
                        request, "IDEM-REPLAY-001");

        assertThat(secondResponse.getId())
                .isEqualTo(firstResponse.getId());

        assertThat(secondResponse.getPaymentNumber())
                .isEqualTo(firstResponse.getPaymentNumber());

        assertThat(paymentRepository.count())
                .isEqualTo(paymentsBefore + 1);

        assertThat(paymentStatusHistoryRepository.count())
                .isEqualTo(historiesBefore + 1);

        assertThat(idempotencyRecordRepository.count())
                .isEqualTo(recordsBefore + 1);
    }

    @Test
    void shouldRejectSameKeyWithDifferentPayload() {

        PolicyPeriod period = createPolicyPeriod();

        PaymentRequest firstRequest = createPaymentRequest(
                period.getId(),
                "15000.00",
                "UPI-INT-003"
        );

        PaymentRequest differentRequest = createPaymentRequest(
                period.getId(),
                "20000.00",
                "UPI-INT-003"
        );

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();

        idempotentPaymentService.recordManualPayment(
                firstRequest, "IDEM-MISMATCH-001");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> idempotentPaymentService.recordManualPayment(
                        differentRequest, "IDEM-MISMATCH-001")
        );

        assertThat(exception.getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThat(paymentRepository.count())
                .isEqualTo(paymentsBefore + 1);

        assertThat(paymentStatusHistoryRepository.count())
                .isEqualTo(historiesBefore + 1);
    }

    @Test
    void shouldAllowIndependentRequestsWithDifferentKeys() {

        PolicyPeriod period = createPolicyPeriod();

        PaymentRequest firstRequest = createPaymentRequest(
                period.getId(),
                "10000.00",
                "UPI-INT-004"
        );

        PaymentRequest secondRequest = createPaymentRequest(
                period.getId(),
                "12000.00",
                "UPI-INT-005"
        );

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();
        long recordsBefore = idempotencyRecordRepository.count();

        PaymentResponse firstResponse =
                idempotentPaymentService.recordManualPayment(
                        firstRequest, "IDEM-INDEPENDENT-001");

        PaymentResponse secondResponse =
                idempotentPaymentService.recordManualPayment(
                        secondRequest, "IDEM-INDEPENDENT-002");

        assertThat(firstResponse.getId())
                .isNotEqualTo(secondResponse.getId());

        assertThat(paymentRepository.count())
                .isEqualTo(paymentsBefore + 2);

        assertThat(paymentStatusHistoryRepository.count())
                .isEqualTo(historiesBefore + 2);

        assertThat(idempotencyRecordRepository.count())
                .isEqualTo(recordsBefore + 2);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackIdempotencyRecordWhenPaymentCreationFails() {

        UUID nonexistentPolicyPeriodId = UUID.randomUUID();

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();
        long idempotencyRecordsBefore = idempotencyRecordRepository.count();

        PaymentRequest request = createPaymentRequest(
                nonexistentPolicyPeriodId,
                "15000.00",
                "UPI-INT-006"
        );

        assertThrows(
                ResponseStatusException.class,
                () -> idempotentPaymentService.recordManualPayment(
                        request, "IDEM-ROLLBACK-001")
        );

        assertThat(paymentRepository.count())
                .isEqualTo(paymentsBefore);

        assertThat(paymentStatusHistoryRepository.count())
                .isEqualTo(historiesBefore);

        assertThat(idempotencyRecordRepository.count())
                .isEqualTo(idempotencyRecordsBefore);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldCreateOnlyOnePaymentForConcurrentRequestsWithSameKey()
            throws Exception {

        /*
         * Create and commit the policy fixture independently.
         * Both worker threads must be able to access this data.
         */
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        PolicyPeriod period = transactionTemplate.execute(
                status -> createPolicyPeriod()
        );

        assertThat(period).isNotNull();

        PaymentRequest request = createPaymentRequest(
                period.getId(),
                "15000.00",
                "UPI-CONCURRENT-001"
        );

        String idempotencyKey = "IDEM-CONCURRENT-001";

        long paymentsBefore = paymentRepository.count();
        long historiesBefore = paymentStatusHistoryRepository.count();
        long recordsBefore = idempotencyRecordRepository.count();

        CyclicBarrier barrier = new CyclicBarrier(2);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            var firstRequest = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);

                return idempotentPaymentService.recordManualPayment(
                        request,
                        idempotencyKey
                );
            });

            var secondRequest = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);

                return idempotentPaymentService.recordManualPayment(
                        request,
                        idempotencyKey
                );
            });

            PaymentResponse firstResponse =
                    firstRequest.get(30, TimeUnit.SECONDS);

            PaymentResponse secondResponse =
                    secondRequest.get(30, TimeUnit.SECONDS);

            assertThat(firstResponse.getId())
                    .isEqualTo(secondResponse.getId());

            assertThat(firstResponse.getPaymentNumber())
                    .isEqualTo(secondResponse.getPaymentNumber());

            assertThat(paymentRepository.count())
                    .isEqualTo(paymentsBefore + 1);

            assertThat(paymentStatusHistoryRepository.count())
                    .isEqualTo(historiesBefore + 1);

            assertThat(idempotencyRecordRepository.count())
                    .isEqualTo(recordsBefore + 1);

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private PaymentRequest createPaymentRequest(
            UUID policyPeriodId,
            String amount,
            String externalReference) {

        return new PaymentRequest(
                policyPeriodId,
                PaymentMethod.UPI,
                new BigDecimal(amount),
                externalReference,
                "Idempotency integration test"
        );
    }

    private PolicyPeriod createPolicyPeriod() {

        Customer customer = new Customer(
                "Integration",
                "Customer",
                "idempotency-" + UUID.randomUUID() + "@example.com",
                "9876543210"
        );

        customer = customerRepository.saveAndFlush(customer);

        InsuranceProduct product = new InsuranceProduct();

        product.setProductCode(
                "IDEM-" + UUID.randomUUID().toString().substring(0, 8));

        product.setProductName("Idempotency Integration Product");
        product.setPremiumRate(new BigDecimal("0.012500"));
        product.setMinimumCoverageAmount(new BigDecimal("100000.00"));
        product.setMaximumCoverageAmount(new BigDecimal("5000000.00"));
        product.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        product.setActive(true);

        product = insuranceProductRepository.saveAndFlush(product);

        PolicyApplication application = new PolicyApplication();

        application.setApplicationNumber(
                "APP-IDEM-" + UUID.randomUUID().toString().substring(0, 8));

        application.setCustomer(customer);
        application.setInsuranceProduct(product);
        application.setStatus("SUBMITTED");
        application.setRequestedStartDate(LocalDate.of(2027, 1, 1));
        application.setRequestedEndDate(LocalDate.of(2027, 12, 31));
        application.setRequestedCoverageAmount(
                new BigDecimal("1000000.00"));

        application = policyApplicationRepository.saveAndFlush(application);

        Policy policy = new Policy();

        policy.setPolicyNumber(
                "POL-IDEM-" + UUID.randomUUID().toString().substring(0, 8));

        policy.setApplication(application);
        policy.setCustomer(customer);
        policy.setInsuranceProduct(product);
        policy.setStartDate(LocalDate.of(2027, 1, 1));
        policy.setEndDate(LocalDate.of(2027, 12, 31));
        policy.setPremium(new BigDecimal("12500.00"));
        policy.setCoverageAmount(new BigDecimal("1000000.00"));
        policy.setIssuedAt(LocalDateTime.now());
        policy.setStatus("ACTIVE");

        policy = policyRepository.saveAndFlush(policy);

        PolicyPeriod period = new PolicyPeriod();

        period.setPolicy(policy);
        period.setTermNumber(1);
        period.setStartDate(LocalDate.of(2027, 1, 1));
        period.setEndDate(LocalDate.of(2027, 12, 31));
        period.setPremium(new BigDecimal("12500.00"));
        period.setCoverageAmount(new BigDecimal("1000000.00"));
        period.setStatus("ACTIVE");
        period.setIssuedAt(LocalDateTime.now());

        period = policyPeriodRepository.saveAndFlush(period);

        Map<String, Object> snapshot = new LinkedHashMap<>();

        snapshot.put("policyId", policy.getId().toString());
        snapshot.put("policyNumber", policy.getPolicyNumber());
        snapshot.put("termNumber", period.getTermNumber());
        snapshot.put("startDate", period.getStartDate().toString());
        snapshot.put("endDate", period.getEndDate().toString());
        snapshot.put("premium", period.getPremium());
        snapshot.put("coverageAmount", period.getCoverageAmount());
        snapshot.put("status", period.getStatus());
        snapshot.put("issuedAt", period.getIssuedAt().toString());

        PolicyVersion version = new PolicyVersion();

        version.setPolicyPeriod(period);
        version.setVersionNumber(1);
        version.setSnapshotType("INITIAL");
        version.setPolicySnapshot(snapshot);

        policyVersionRepository.saveAndFlush(version);

        return period;
    }
}