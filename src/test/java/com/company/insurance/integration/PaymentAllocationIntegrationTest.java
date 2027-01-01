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
import com.company.insurance.payment.service.PaymentAllocationService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        TestcontainersConfiguration.class,
        PaymentAllocationService.class,
        PaymentAllocationReversalService.class,
        ObligationBalanceService.class
})
class PaymentAllocationIntegrationTest {

    @Autowired
    private PaymentAllocationService paymentAllocationService;

    @Autowired
    private PaymentAllocationReversalService
            paymentAllocationReversalService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentAllocationRepository paymentAllocationRepository;

    @Autowired
    private PremiumObligationRepository premiumObligationRepository;

    @Autowired
    private ObligationBalanceService obligationBalanceService;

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

    @Test
    void shouldAllocatePaymentReversePartiallyAndPersistLedgerHistory() {

        // Arrange: create a valid policy period.
        PolicyPeriod period = createPolicyPeriod();

        Payment payment = createSuccessfulPayment(
                period,
                new BigDecimal("600.00")
        );

        PremiumObligation obligation = createChargeObligation(
                period,
                new BigDecimal("1000.00")
        );

        // Act 1: allocate the payment.
        var allocationResponse =
                paymentAllocationService.allocatePayment(payment.getId());

        paymentAllocationRepository.flush();
        premiumObligationRepository.flush();

        // Assert 1: allocation persisted.
        assertThat(allocationResponse.totalAllocatedAmount())
                .isEqualByComparingTo("600.00");

        assertThat(allocationResponse.unallocatedAmount())
                .isEqualByComparingTo("0.00");

        var originalAllocations =
                paymentAllocationRepository.findByPaymentId(payment.getId());

        assertThat(originalAllocations).hasSize(1);

        PaymentAllocation originalAllocation = originalAllocations.get(0);

        assertThat(originalAllocation.getAllocationType())
                .isEqualTo(AllocationType.ALLOCATION);

        assertThat(originalAllocation.getAllocatedAmount())
                .isEqualByComparingTo("600.00");

        assertThat(obligation.getStatus())
                .isEqualTo(ObligationStatus.PARTIALLY_SETTLED);

        // Act 2: reverse 200 from the original allocation.
        var reversalResponse =
                paymentAllocationReversalService.reverseAllocation(
                        originalAllocation.getId(),
                        new BigDecimal("200.00")
                );

        paymentAllocationRepository.flush();
        premiumObligationRepository.flush();

        // Assert 2: reversal response.
        assertThat(reversalResponse.reversedAmount())
                .isEqualByComparingTo("200.00");

        assertThat(reversalResponse.remainingReversibleAmount())
                .isEqualByComparingTo("400.00");

        assertThat(reversalResponse.updatedOutstandingAmount())
                .isEqualByComparingTo("600.00");

        // Assert 3: original allocation remains unchanged.
        PaymentAllocation persistedOriginal =
                paymentAllocationRepository.findById(
                        originalAllocation.getId()
                ).orElseThrow();

        assertThat(persistedOriginal.getAllocationType())
                .isEqualTo(AllocationType.ALLOCATION);

        assertThat(persistedOriginal.getAllocatedAmount())
                .isEqualByComparingTo("600.00");

        assertThat(persistedOriginal.getReversalOfAllocation())
                .isNull();

        // Assert 4: reversal is a separate ledger entry.
        var persistedAllocations =
                paymentAllocationRepository.findByPaymentId(payment.getId());

        assertThat(persistedAllocations).hasSize(2);

        PaymentAllocation reversal = persistedAllocations.stream()
                .filter(allocation ->
                        allocation.getAllocationType() == AllocationType.REVERSAL)
                .findFirst()
                .orElseThrow();

        assertThat(reversal.getAllocatedAmount())
                .isEqualByComparingTo("200.00");

        assertThat(reversal.getReversalOfAllocation().getId())
                .isEqualTo(originalAllocation.getId());

        assertThat(reversal.getPremiumObligation().getId())
                .isEqualTo(obligation.getId());

        // Assert 5: outstanding balance reflects the reversal.
        BigDecimal outstanding =
                obligationBalanceService.getOutstandingAmount(obligation);

        assertThat(outstanding).isEqualByComparingTo("600.00");

        // Assert 6: payment availability is restored by the reversal.
        BigDecimal availablePayment =
                obligationBalanceService.getAvailablePayment(payment);

        assertThat(availablePayment).isEqualByComparingTo("200.00");

        // Assert 7: obligation status reflects the outstanding balance.
        PremiumObligation persistedObligation =
                premiumObligationRepository.findById(obligation.getId())
                        .orElseThrow();

        assertThat(persistedObligation.getStatus())
                .isEqualTo(ObligationStatus.PARTIALLY_SETTLED);
    }

    private Payment createSuccessfulPayment(
            PolicyPeriod period,
            BigDecimal amount) {

        Payment payment = new Payment();

        payment.setPaymentNumber(
                "PAY-INT-" + UUID.randomUUID()
        );
        payment.setPolicyPeriod(period);
        payment.setCollectionSource(PaymentCollectionSource.MANUAL);
        payment.setPaymentMethod(PaymentMethod.UPI);
        payment.setAmount(amount);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setReceivedAt(LocalDateTime.now());

        return paymentRepository.saveAndFlush(payment);
    }

    private PremiumObligation createChargeObligation(
            PolicyPeriod period,
            BigDecimal amount) {

        PremiumObligation obligation = new PremiumObligation();

        obligation.setObligationNumber(
                "OBL-INT-" + UUID.randomUUID()
        );
        obligation.setPolicyPeriod(period);
        obligation.setSourceType(ObligationSourceType.NEW_BUSINESS);
        obligation.setObligationType(ObligationType.CHARGE);
        obligation.setAmount(amount);
        obligation.setCurrency("INR");
        obligation.setEffectiveDate(LocalDate.of(2027, 1, 1));
        obligation.setDueDate(LocalDate.of(2027, 1, 15));
        obligation.setStatus(ObligationStatus.OPEN);

        return premiumObligationRepository.saveAndFlush(obligation);
    }

    private PolicyPeriod createPolicyPeriod() {

        Customer customer = new Customer(
                "Integration",
                "Customer",
                "payment-" + UUID.randomUUID() + "@example.com",
                "9876543210"
        );

        customer = customerRepository.saveAndFlush(customer);

        InsuranceProduct product = new InsuranceProduct();

        product.setProductCode(
                "PAY-" + UUID.randomUUID().toString().substring(0, 8)
        );
        product.setProductName("Payment Integration Product");
        product.setPremiumRate(new BigDecimal("0.012500"));
        product.setMinimumCoverageAmount(new BigDecimal("100000.00"));
        product.setMaximumCoverageAmount(new BigDecimal("5000000.00"));
        product.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        product.setEffectiveTo(null);
        product.setActive(true);

        product = insuranceProductRepository.saveAndFlush(product);

        PolicyApplication application = new PolicyApplication();

        application.setApplicationNumber(
                "APP-PAY-" + UUID.randomUUID().toString().substring(0, 8)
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
                "POL-PAY-" + UUID.randomUUID().toString().substring(0, 8)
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
}