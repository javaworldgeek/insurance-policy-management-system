package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.payment.entity.AllocationType;
import com.company.insurance.payment.entity.ObligationSourceType;
import com.company.insurance.payment.entity.ObligationStatus;
import com.company.insurance.payment.entity.ObligationType;
import com.company.insurance.payment.entity.Payment;
import com.company.insurance.payment.entity.PaymentAllocation;
import com.company.insurance.payment.entity.PaymentCollectionSource;
import com.company.insurance.payment.entity.PaymentMethod;
import com.company.insurance.payment.entity.PaymentStatus;
import com.company.insurance.payment.entity.PremiumObligation;
import com.company.insurance.payment.repository.PaymentAllocationRepository;
import com.company.insurance.payment.repository.PaymentRepository;
import com.company.insurance.payment.repository.PremiumObligationRepository;
import com.company.insurance.payment.service.ObligationBalanceService;
import com.company.insurance.payment.service.PaymentAllocationReversalService;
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
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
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
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        TestcontainersConfiguration.class,
        PaymentAllocationReversalService.class,
        ObligationBalanceService.class
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PaymentAllocationConcurrencyIntegrationTest {

    private static final BigDecimal ORIGINAL_ALLOCATION =
            new BigDecimal("600.00");

    private static final BigDecimal REVERSAL_REQUEST =
            new BigDecimal("400.00");

    @Autowired
    private PaymentAllocationReversalService reversalService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentAllocationRepository paymentAllocationRepository;

    @Autowired
    private PremiumObligationRepository premiumObligationRepository;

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
    void shouldPreventConcurrentOverReversalOfOriginalAllocation()
            throws Exception {

        /*
         * Arrange:
         * Commit the fixture before starting worker threads.
         * The workers must be able to see this data independently.
         */
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        UUID originalAllocationId =
                transactionTemplate.execute(status -> createTestScenario());

        assertThat(originalAllocationId).isNotNull();

        /*
         * Two worker threads wait at the barrier.
         * Both proceed when they have reached the starting point.
         */
        CyclicBarrier startBarrier = new CyclicBarrier(2);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<ReversalResult> requestA = executor.submit(
                    () -> executeReversal(
                            originalAllocationId,
                            startBarrier
                    )
            );

            Future<ReversalResult> requestB = executor.submit(
                    () -> executeReversal(
                            originalAllocationId,
                            startBarrier
                    )
            );

            ReversalResult resultA =
                    requestA.get(30, TimeUnit.SECONDS);

            ReversalResult resultB =
                    requestB.get(30, TimeUnit.SECONDS);

            /*
             * Assert:
             * Exactly one request succeeds.
             * The other request receives HTTP 409 Conflict.
             */
            long successfulRequests =
                    countStatus(resultA, resultB, 200);

            long rejectedRequests =
                    countStatus(resultA, resultB, 409);

            assertThat(successfulRequests).isEqualTo(1);
            assertThat(rejectedRequests).isEqualTo(1);

            /*
             * Verify the actual PostgreSQL ledger.
             */
            var reversalEntries =
                    paymentAllocationRepository
                            .findByReversalOfAllocationId(
                                    originalAllocationId
                            );

            assertThat(reversalEntries).hasSize(1);

            PaymentAllocation reversal = reversalEntries.get(0);

            assertThat(reversal.getAllocationType())
                    .isEqualTo(AllocationType.REVERSAL);

            assertThat(reversal.getAllocatedAmount())
                    .isEqualByComparingTo("400.00");

            assertThat(reversal.getReversalOfAllocation().getId())
                    .isEqualTo(originalAllocationId);

            /*
             * Verify the original allocation was not modified.
             */
            PaymentAllocation original =
                    paymentAllocationRepository.findById(
                            originalAllocationId
                    ).orElseThrow();

            assertThat(original.getAllocationType())
                    .isEqualTo(AllocationType.ALLOCATION);

            assertThat(original.getAllocatedAmount())
                    .isEqualByComparingTo("600.00");

            /*
             * Verify total reversal never exceeds original allocation.
             */
            BigDecimal totalReversed = reversalEntries.stream()
                    .map(PaymentAllocation::getAllocatedAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            assertThat(totalReversed)
                    .isEqualByComparingTo("400.00");

            BigDecimal remainingReversible =
                    original.getAllocatedAmount().subtract(totalReversed);

            assertThat(remainingReversible)
                    .isEqualByComparingTo("200.00");

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    private ReversalResult executeReversal(
            UUID originalAllocationId,
            CyclicBarrier startBarrier) {

        try {
            startBarrier.await(10, TimeUnit.SECONDS);

            reversalService.reverseAllocation(
                    originalAllocationId,
                    REVERSAL_REQUEST
            );

            return new ReversalResult(200);

        } catch (ResponseStatusException exception) {

            return new ReversalResult(
                    exception.getStatusCode().value()
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Unexpected concurrent reversal failure",
                    exception
            );
        }
    }

    private long countStatus(
            ReversalResult first,
            ReversalResult second,
            int expectedStatus) {

        return java.util.stream.Stream.of(first, second)
                .filter(result -> result.statusCode() == expectedStatus)
                .count();
    }

    private UUID createTestScenario() {

        PolicyPeriod period = createPolicyPeriod();

        Payment payment = new Payment();

        payment.setPaymentNumber(
                "PAY-CON-" + UUID.randomUUID()
        );
        payment.setPolicyPeriod(period);
        payment.setCollectionSource(PaymentCollectionSource.MANUAL);
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setAmount(new BigDecimal("600.00"));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setReceivedAt(LocalDateTime.now());

        payment = paymentRepository.saveAndFlush(payment);

        PremiumObligation obligation = new PremiumObligation();

        obligation.setObligationNumber(
                "OBL-CON-" + UUID.randomUUID()
        );
        obligation.setPolicyPeriod(period);
        obligation.setSourceType(ObligationSourceType.NEW_BUSINESS);
        obligation.setObligationType(ObligationType.CHARGE);
        obligation.setAmount(new BigDecimal("1000.00"));
        obligation.setCurrency("INR");
        obligation.setEffectiveDate(LocalDate.of(2027, 1, 1));
        obligation.setDueDate(LocalDate.of(2027, 1, 15));
        obligation.setStatus(ObligationStatus.PARTIALLY_SETTLED);

        obligation = premiumObligationRepository.saveAndFlush(obligation);

        PaymentAllocation originalAllocation = new PaymentAllocation();

        originalAllocation.setPayment(payment);
        originalAllocation.setPremiumObligation(obligation);
        originalAllocation.setAllocatedAmount(ORIGINAL_ALLOCATION);
        originalAllocation.setAllocationType(AllocationType.ALLOCATION);

        originalAllocation =
                paymentAllocationRepository.saveAndFlush(originalAllocation);

        return originalAllocation.getId();
    }

    private PolicyPeriod createPolicyPeriod() {

        Customer customer = new Customer(
                "Integration",
                "Customer",
                "concurrency-" + UUID.randomUUID() + "@example.com",
                "9876543210"
        );

        customer = customerRepository.saveAndFlush(customer);

        InsuranceProduct product = new InsuranceProduct();

        product.setProductCode(
                "CON-" + UUID.randomUUID().toString().substring(0, 8)
        );
        product.setProductName("Concurrency Integration Product");
        product.setPremiumRate(new BigDecimal("0.012500"));
        product.setMinimumCoverageAmount(new BigDecimal("100000.00"));
        product.setMaximumCoverageAmount(new BigDecimal("5000000.00"));
        product.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        product.setEffectiveTo(null);
        product.setActive(true);

        product = insuranceProductRepository.saveAndFlush(product);

        PolicyApplication application = new PolicyApplication();

        application.setApplicationNumber(
                "APP-CON-" + UUID.randomUUID().toString().substring(0, 8)
        );
        application.setCustomer(customer);
        application.setInsuranceProduct(product);
        application.setStatus("SUBMITTED");
        application.setRequestedStartDate(LocalDate.of(2027, 1, 1));
        application.setRequestedEndDate(LocalDate.of(2027, 12, 31));
        application.setRequestedCoverageAmount(
                new BigDecimal("1000000.00")
        );

        application = policyApplicationRepository.saveAndFlush(application);

        Policy policy = new Policy();

        policy.setPolicyNumber(
                "POL-CON-" + UUID.randomUUID().toString().substring(0, 8)
        );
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

        Map<String, Object> initialSnapshot = new LinkedHashMap<>();

        initialSnapshot.put("policyId", policy.getId().toString());
        initialSnapshot.put("policyNumber", policy.getPolicyNumber());
        initialSnapshot.put("termNumber", period.getTermNumber());
        initialSnapshot.put("startDate", period.getStartDate().toString());
        initialSnapshot.put("endDate", period.getEndDate().toString());
        initialSnapshot.put("premium", period.getPremium());
        initialSnapshot.put("coverageAmount", period.getCoverageAmount());
        initialSnapshot.put("status", period.getStatus());
        initialSnapshot.put("issuedAt", period.getIssuedAt().toString());

        PolicyVersion initialVersion = new PolicyVersion();

        initialVersion.setPolicyPeriod(period);
        initialVersion.setVersionNumber(1);
        initialVersion.setSnapshotType("INITIAL");
        initialVersion.setPolicySnapshot(initialSnapshot);

        policyVersionRepository.saveAndFlush(initialVersion);

        return period;
    }

    private record ReversalResult(int statusCode) {
    }
}