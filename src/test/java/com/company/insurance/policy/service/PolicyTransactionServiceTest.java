package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.CancellationRequest;
import com.company.insurance.policy.dto.MtaRequest;
import com.company.insurance.policy.dto.OosRequest;
import com.company.insurance.policy.dto.PolicyTransactionResponse;
import com.company.insurance.policy.dto.RenewalRequest;
import com.company.insurance.policy.dto.ReinstatementRequest;
import com.company.insurance.policy.entity.Customer;
import com.company.insurance.policy.entity.InsuranceProduct;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.entity.PolicyTransaction;
import com.company.insurance.policy.entity.PolicyVersion;
import com.company.insurance.policy.repository.PolicyPeriodRepository;
import com.company.insurance.policy.repository.PolicyRepository;
import com.company.insurance.policy.repository.PolicyTransactionRepository;
import com.company.insurance.policy.repository.PolicyVersionRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PolicyTransactionServiceTest {

    @Mock
    private PolicyRepository policyRepository;

    @Mock
    private PolicyPeriodRepository policyPeriodRepository;

    @Mock
    private PolicyTransactionRepository policyTransactionRepository;

    @Mock
    private PolicyVersionRepository policyVersionRepository;

    private PolicySnapshotService policySnapshotService;

    private PolicyTransactionService policyTransactionService;

    private UUID policyId;
    private UUID periodId;

    private Policy policy;
    private PolicyPeriod activePeriod;
    private LocalDate effectiveDate;

    @BeforeEach
    void setUp() {

        policySnapshotService = new PolicySnapshotService(
                policyVersionRepository
        );

        policyTransactionService = new PolicyTransactionService(
                policyRepository,
                policyPeriodRepository,
                policyTransactionRepository,
                policyVersionRepository,
                policySnapshotService
        );

        policyId = UUID.randomUUID();
        periodId = UUID.randomUUID();

        Customer customer = new Customer(
                "John",
                "Smith",
                "john.smith@example.com",
                "9876543210"
        );
        customer.setId(UUID.randomUUID());

        InsuranceProduct product = new InsuranceProduct();
        product.setId(UUID.randomUUID());
        product.setProductCode("MOTOR-001");
        product.setProductName("Comprehensive Motor Insurance");
        product.setActive(true);

        policy = new Policy();
        policy.setId(policyId);
        policy.setPolicyNumber("POL-2026-000001");
        policy.setCustomer(customer);
        policy.setInsuranceProduct(product);
        policy.setCreatedAt(LocalDateTime.now());
        policy.setUpdatedAt(LocalDateTime.now());

        effectiveDate = LocalDate.of(2027, 6, 1);

        activePeriod = new PolicyPeriod();
        activePeriod.setId(periodId);
        activePeriod.setPolicy(policy);
        activePeriod.setTermNumber(1);
        activePeriod.setStartDate(LocalDate.of(2027, 1, 1));
        activePeriod.setEndDate(LocalDate.of(2027, 12, 31));
        activePeriod.setPremium(new BigDecimal("12500.00"));
        activePeriod.setCoverageAmount(new BigDecimal("1000000.00"));
        activePeriod.setStatus("ACTIVE");
        activePeriod.setIssuedAt(LocalDateTime.now());
    }

    // ---------------------------------------------------------------------
    // MTA unit tests
    // ---------------------------------------------------------------------

    @Test
    void processMta_shouldUpdatePremiumAndCreateBeforeAndAfterSnapshots() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(effectiveDate);
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Additional coverage requirement");

        PolicyVersion initialVersion = new PolicyVersion();
        initialVersion.setVersionNumber(1);

        PolicyVersion beforeVersion = new PolicyVersion();
        beforeVersion.setVersionNumber(2);

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(initialVersion), Optional.of(beforeVersion));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processMta(policyId, request);

        assertNotNull(response);
        assertEquals("MTA", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(policyId, response.getPolicyId());
        assertEquals(effectiveDate, response.getEffectiveDate());
        assertEquals(periodId, response.getSourcePeriodId());
        assertEquals(periodId, response.getResultingPeriodId());

        assertMoneyEquals("14000.00", activePeriod.getPremium());
        assertMoneyEquals("1000000.00", activePeriod.getCoverageAmount());

        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(2))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> savedVersions = versionCaptor.getAllValues();
        assertEquals(2, savedVersions.size());

        PolicyVersion beforeSnapshot = savedVersions.get(0);
        PolicyVersion afterSnapshot = savedVersions.get(1);

        assertEquals(2, beforeSnapshot.getVersionNumber());
        assertEquals("BEFORE", beforeSnapshot.getSnapshotType());
        assertMoneyEquals(
                "12500.00",
                (BigDecimal) beforeSnapshot.getPolicySnapshot().get("premium")
        );

        assertEquals(3, afterSnapshot.getVersionNumber());
        assertEquals("AFTER", afterSnapshot.getSnapshotType());
        assertMoneyEquals(
                "14000.00",
                (BigDecimal) afterSnapshot.getPolicySnapshot().get("premium")
        );

        verify(policyRepository).findById(policyId);
        verify(policyPeriodRepository)
                .findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE");
        verify(policyPeriodRepository).save(activePeriod);
        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
    }

    @Test
    void processMta_shouldRejectEffectiveDateOutsidePolicyPeriod() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Premium revision");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processMta(policyId, request)
        );

        assertEquals(
                "MTA effective date must be within the active policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        assertMoneyEquals("12500.00", activePeriod.getPremium());
    }

    @Test
    void processMta_shouldThrowExceptionWhenPolicyDoesNotExist() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(effectiveDate);
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Premium revision");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processMta(policyId, request)
        );

        assertEquals("Policy not found: " + policyId, exception.getMessage());

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatusForUpdate(any(UUID.class), anyString());
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processMta_shouldThrowExceptionWhenNoActivePolicyPeriodExists() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(effectiveDate);
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Premium revision");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processMta(policyId, request)
        );

        assertEquals(
                "No active policy period found for policy: " + policyId,
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyRepository).findById(policyId);
    }

    @Test
    void processMta_shouldUpdateCoverageWithoutChangingPremium() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(effectiveDate);
        request.setRevisedCoverageAmount(new BigDecimal("1500000.00"));
        request.setReason("Increase in insured coverage");

        PolicyVersion initialVersion = new PolicyVersion();
        initialVersion.setVersionNumber(1);

        PolicyVersion beforeVersion = new PolicyVersion();
        beforeVersion.setVersionNumber(2);

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(initialVersion), Optional.of(beforeVersion));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processMta(policyId, request);

        assertNotNull(response);
        assertEquals("MTA", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());

        assertMoneyEquals("1500000.00", activePeriod.getCoverageAmount());
        assertMoneyEquals("12500.00", activePeriod.getPremium());

        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(2))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> savedVersions = versionCaptor.getAllValues();

        assertEquals("BEFORE", savedVersions.get(0).getSnapshotType());
        assertEquals("AFTER", savedVersions.get(1).getSnapshotType());

        assertMoneyEquals(
                "1000000.00",
                (BigDecimal) savedVersions.get(0)
                        .getPolicySnapshot().get("coverageAmount")
        );

        assertMoneyEquals(
                "1500000.00",
                (BigDecimal) savedVersions.get(1)
                        .getPolicySnapshot().get("coverageAmount")
        );

        verify(policyPeriodRepository).save(activePeriod);
    }

    @Test
    void processMta_shouldFailWhenInitialPolicyVersionIsMissing() {

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(effectiveDate);
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Premium revision");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processMta(policyId, request)
        );

        assertTrue(exception.getMessage().contains("No initial policy version found"));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        assertMoneyEquals("12500.00", activePeriod.getPremium());

        // Mockito does not simulate the database transaction rollback.
        verify(policyTransactionRepository).save(any(PolicyTransaction.class));
    }

    // ---------------------------------------------------------------------
    // Renewal unit tests
    // ---------------------------------------------------------------------

    @Test
    void processRenewal_shouldExpireCurrentPeriodAndCreateNextActivePeriod() {

        RenewalRequest request = validRenewalRequest();

        PolicyVersion initialVersion = version(1);
        PolicyVersion beforeVersion = version(2);

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdOrderByTermNumberDesc(policyId))
                .thenReturn(List.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(initialVersion), Optional.of(beforeVersion));

        mockTransactionSaveWithGeneratedFields();

        when(policyPeriodRepository.saveAndFlush(any(PolicyPeriod.class)))
                .thenAnswer(invocation -> {
                    PolicyPeriod newPeriod = invocation.getArgument(0);
                    if (newPeriod.getId() == null) {
                        newPeriod.setId(UUID.randomUUID());
                    }
                    return newPeriod;
                });

        PolicyTransactionResponse response =
                policyTransactionService.processRenewal(policyId, request);

        assertNotNull(response);
        assertEquals("RENEWAL", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(policyId, response.getPolicyId());
        assertEquals(LocalDate.of(2028, 1, 1), response.getEffectiveDate());
        assertEquals(periodId, response.getSourcePeriodId());
        assertNotNull(response.getResultingPeriodId());
        assertNotEquals(periodId, response.getResultingPeriodId());

        // The existing term is expired, not deleted.
        assertEquals("EXPIRED", activePeriod.getStatus());
        assertEquals(1, activePeriod.getTermNumber());

        ArgumentCaptor<PolicyPeriod> periodCaptor =
                ArgumentCaptor.forClass(PolicyPeriod.class);

        verify(policyPeriodRepository).save(periodCaptor.capture());
        assertSame(activePeriod, periodCaptor.getValue());

        ArgumentCaptor<PolicyPeriod> newPeriodCaptor =
                ArgumentCaptor.forClass(PolicyPeriod.class);

        verify(policyPeriodRepository).saveAndFlush(newPeriodCaptor.capture());

        PolicyPeriod newPeriod = newPeriodCaptor.getValue();
        assertEquals(2, newPeriod.getTermNumber());
        assertEquals(LocalDate.of(2028, 1, 1), newPeriod.getStartDate());
        assertEquals(LocalDate.of(2028, 12, 31), newPeriod.getEndDate());
        assertMoneyEquals("14000.00", newPeriod.getPremium());
        assertMoneyEquals("1500000.00", newPeriod.getCoverageAmount());
        assertEquals("ACTIVE", newPeriod.getStatus());
        assertEquals(response.getResultingPeriodId(), newPeriod.getId());

        // Renewal history: old-period BEFORE, old-period AFTER, new-period INITIAL.
        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(3))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> snapshots = versionCaptor.getAllValues();

        assertEquals("BEFORE", snapshots.get(0).getSnapshotType());
        assertEquals(2, snapshots.get(0).getVersionNumber());
        assertEquals(periodId, snapshots.get(0).getPolicyPeriod().getId());
        assertEquals("ACTIVE", snapshots.get(0).getPolicySnapshot().get("status"));

        assertEquals("AFTER", snapshots.get(1).getSnapshotType());
        assertEquals(3, snapshots.get(1).getVersionNumber());
        assertEquals(periodId, snapshots.get(1).getPolicyPeriod().getId());
        assertEquals("EXPIRED", snapshots.get(1).getPolicySnapshot().get("status"));

        assertEquals("INITIAL", snapshots.get(2).getSnapshotType());
        assertEquals(1, snapshots.get(2).getVersionNumber());
        assertEquals(newPeriod.getId(), snapshots.get(2).getPolicyPeriod().getId());
        assertEquals("ACTIVE", snapshots.get(2).getPolicySnapshot().get("status"));

        // All three snapshots must reference the renewal transaction.
        assertSame(snapshots.get(0).getTransaction(), snapshots.get(1).getTransaction());
        assertSame(snapshots.get(1).getTransaction(), snapshots.get(2).getTransaction());
        assertEquals("COMPLETED", snapshots.get(2).getTransaction().getStatus());

        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
    }

    @Test
    void processRenewal_shouldRejectEffectiveDateThatIsNotTheDayAfterExpiry() {

        RenewalRequest request = validRenewalRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 2));

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdOrderByTermNumberDesc(policyId))
                .thenReturn(List.of(activePeriod));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processRenewal(policyId, request)
        );

        assertEquals(
                "Renewal effective date must be the day after "
                        + "the current policy period ends: 2028-01-01",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).save(any(PolicyPeriod.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("ACTIVE", activePeriod.getStatus());
    }

    @Test
    void processRenewal_shouldThrowExceptionWhenPolicyDoesNotExist() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processRenewal(
                        policyId,
                        validRenewalRequest()
                )
        );

        assertEquals("Policy not found: " + policyId, exception.getMessage());

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatusForUpdate(any(UUID.class), anyString());
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processRenewal_shouldThrowExceptionWhenNoActivePolicyPeriodExists() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processRenewal(
                        policyId,
                        validRenewalRequest()
                )
        );

        assertEquals(
                "No active policy period found for policy: " + policyId,
                exception.getMessage()
        );

        verify(policyPeriodRepository, never())
                .findByPolicyIdOrderByTermNumberDesc(policyId);
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processRenewal_shouldRejectWhenActivePeriodIsNotLatestTerm() {

        PolicyPeriod laterPeriod = new PolicyPeriod();
        laterPeriod.setId(UUID.randomUUID());
        laterPeriod.setPolicy(policy);
        laterPeriod.setTermNumber(2);
        laterPeriod.setStartDate(LocalDate.of(2028, 1, 1));
        laterPeriod.setEndDate(LocalDate.of(2028, 12, 31));
        laterPeriod.setStatus("EXPIRED");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdOrderByTermNumberDesc(policyId))
                .thenReturn(List.of(laterPeriod, activePeriod));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processRenewal(
                        policyId,
                        validRenewalRequest()
                )
        );

        assertEquals(
                "The active policy period is not the latest term",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        assertEquals("ACTIVE", activePeriod.getStatus());
    }

    @Test
    void processRenewal_shouldFailWhenInitialPolicyVersionIsMissing() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdOrderByTermNumberDesc(policyId))
                .thenReturn(List.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processRenewal(
                        policyId,
                        validRenewalRequest()
                )
        );

        assertTrue(exception.getMessage().contains("No initial policy version found"));

        // The transaction save is attempted before version validation.
        // Mockito does not execute the @Transactional rollback.
        verify(policyTransactionRepository).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).save(any(PolicyPeriod.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));

        assertEquals("ACTIVE", activePeriod.getStatus());
        assertMoneyEquals("12500.00", activePeriod.getPremium());
    }


    // ---------------------------------------------------------------------
    // Cancellation unit tests
    // ---------------------------------------------------------------------

    @Test
    void processCancellation_shouldCancelActivePeriodAndCreateBeforeAndAfterSnapshots() {

        CancellationRequest request = validCancellationRequest();

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(version(1)), Optional.of(version(2)));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processCancellation(policyId, request);

        assertNotNull(response);
        assertEquals("CANCELLATION", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(policyId, response.getPolicyId());
        assertEquals(request.getEffectiveDate(), response.getEffectiveDate());
        assertEquals(periodId, response.getSourcePeriodId());
        assertEquals(periodId, response.getResultingPeriodId());

        assertEquals("CANCELLED", activePeriod.getStatus());
        assertMoneyEquals("12500.00", activePeriod.getPremium());
        assertMoneyEquals("1000000.00", activePeriod.getCoverageAmount());

        verify(policyPeriodRepository).saveAndFlush(activePeriod);

        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(2))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> snapshots = versionCaptor.getAllValues();

        assertEquals(2, snapshots.size());

        PolicyVersion beforeSnapshot = snapshots.get(0);
        PolicyVersion afterSnapshot = snapshots.get(1);

        assertEquals(2, beforeSnapshot.getVersionNumber());
        assertEquals("BEFORE", beforeSnapshot.getSnapshotType());
        assertEquals("ACTIVE", beforeSnapshot.getPolicySnapshot().get("status"));

        assertEquals(3, afterSnapshot.getVersionNumber());
        assertEquals("AFTER", afterSnapshot.getSnapshotType());
        assertEquals("CANCELLED", afterSnapshot.getPolicySnapshot().get("status"));

        assertSame(beforeSnapshot.getTransaction(), afterSnapshot.getTransaction());
        assertEquals("COMPLETED", afterSnapshot.getTransaction().getStatus());

        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
    }

    @Test
    void processCancellation_shouldRejectEffectiveDateBeforePolicyPeriod() {

        CancellationRequest request = validCancellationRequest();
        request.setEffectiveDate(LocalDate.of(2026, 12, 31));

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processCancellation(policyId, request)
        );

        assertEquals(
                "Cancellation effective date must be within the active policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("ACTIVE", activePeriod.getStatus());
    }

    @Test
    void processCancellation_shouldRejectEffectiveDateAfterPolicyPeriod() {

        CancellationRequest request = validCancellationRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processCancellation(policyId, request)
        );

        assertEquals(
                "Cancellation effective date must be within the active policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("ACTIVE", activePeriod.getStatus());
    }

    @Test
    void processCancellation_shouldThrowExceptionWhenPolicyDoesNotExist() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processCancellation(
                        policyId,
                        validCancellationRequest()
                )
        );

        assertEquals("Policy not found: " + policyId, exception.getMessage());

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatusForUpdate(any(UUID.class), anyString());
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processCancellation_shouldThrowExceptionWhenNoActivePolicyPeriodExists() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processCancellation(
                        policyId,
                        validCancellationRequest()
                )
        );

        assertEquals(
                "No active policy period found for policy: " + policyId,
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
    }

    @Test
    void processCancellation_shouldFailWhenInitialPolicyVersionIsMissing() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processCancellation(
                        policyId,
                        validCancellationRequest()
                )
        );

        assertTrue(exception.getMessage().contains("No initial policy version found"));

        verify(policyTransactionRepository).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("ACTIVE", activePeriod.getStatus());
    }


    // ---------------------------------------------------------------------
    // Reinstatement unit tests
    // ---------------------------------------------------------------------

    @Test
    void processReinstatement_shouldReactivateCancelledPeriodAndCreateBeforeAndAfterSnapshots() {

        ReinstatementRequest request = validReinstatementRequest();
        activePeriod.setStatus("CANCELLED");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(version(3)), Optional.of(version(4)));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processReinstatement(policyId, request);

        assertNotNull(response);
        assertEquals("REINSTATEMENT", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(policyId, response.getPolicyId());
        assertEquals(request.getEffectiveDate(), response.getEffectiveDate());
        assertEquals(periodId, response.getSourcePeriodId());
        assertEquals(periodId, response.getResultingPeriodId());

        // Reinstatement reactivates the same period without changing its terms.
        assertEquals("ACTIVE", activePeriod.getStatus());
        assertEquals(1, activePeriod.getTermNumber());
        assertEquals(LocalDate.of(2027, 1, 1), activePeriod.getStartDate());
        assertEquals(LocalDate.of(2027, 12, 31), activePeriod.getEndDate());
        assertMoneyEquals("12500.00", activePeriod.getPremium());
        assertMoneyEquals("1000000.00", activePeriod.getCoverageAmount());

        verify(policyPeriodRepository).saveAndFlush(activePeriod);

        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(2))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> snapshots = versionCaptor.getAllValues();

        PolicyVersion beforeSnapshot = snapshots.get(0);
        PolicyVersion afterSnapshot = snapshots.get(1);

        assertEquals(4, beforeSnapshot.getVersionNumber());
        assertEquals("BEFORE", beforeSnapshot.getSnapshotType());
        assertEquals("CANCELLED", beforeSnapshot.getPolicySnapshot().get("status"));

        assertEquals(5, afterSnapshot.getVersionNumber());
        assertEquals("AFTER", afterSnapshot.getSnapshotType());
        assertEquals("ACTIVE", afterSnapshot.getPolicySnapshot().get("status"));

        assertSame(beforeSnapshot.getTransaction(), afterSnapshot.getTransaction());
        assertEquals("COMPLETED", afterSnapshot.getTransaction().getStatus());

        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
    }

    @Test
    void processReinstatement_shouldRejectEffectiveDateBeforeOriginalPeriod() {

        ReinstatementRequest request = validReinstatementRequest();
        request.setEffectiveDate(LocalDate.of(2026, 12, 31));
        activePeriod.setStatus("CANCELLED");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processReinstatement(policyId, request)
        );

        assertEquals(
                "Reinstatement effective date must be within the original policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("CANCELLED", activePeriod.getStatus());
    }

    @Test
    void processReinstatement_shouldRejectEffectiveDateAfterOriginalPeriod() {

        ReinstatementRequest request = validReinstatementRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));
        activePeriod.setStatus("CANCELLED");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processReinstatement(policyId, request)
        );

        assertEquals(
                "Reinstatement effective date must be within the original policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("CANCELLED", activePeriod.getStatus());
    }

    @Test
    void processReinstatement_shouldThrowExceptionWhenPolicyDoesNotExist() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processReinstatement(
                        policyId,
                        validReinstatementRequest()
                )
        );

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatusForUpdate(any(UUID.class), anyString());
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processReinstatement_shouldThrowExceptionWhenNoCancelledPolicyPeriodExists() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processReinstatement(
                        policyId,
                        validReinstatementRequest()
                )
        );

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatus(policyId, "ACTIVE");
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processReinstatement_shouldRejectWhenAnotherActivePeriodExists() {

        activePeriod.setStatus("CANCELLED");

        PolicyPeriod anotherActivePeriod = new PolicyPeriod();
        anotherActivePeriod.setId(UUID.randomUUID());
        anotherActivePeriod.setPolicy(policy);
        anotherActivePeriod.setTermNumber(2);
        anotherActivePeriod.setStatus("ACTIVE");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(policyId, "ACTIVE"))
                .thenReturn(Optional.of(anotherActivePeriod));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processReinstatement(
                        policyId,
                        validReinstatementRequest()
                )
        );

        assertEquals(
                "Cannot reinstate because an active policy period already exists",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        assertEquals("CANCELLED", activePeriod.getStatus());
    }

    @Test
    void processReinstatement_shouldFailWhenInitialPolicyVersionIsMissing() {

        activePeriod.setStatus("CANCELLED");

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED"))
                .thenReturn(Optional.of(activePeriod));

        when(policyPeriodRepository.findByPolicyIdAndStatus(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processReinstatement(
                        policyId,
                        validReinstatementRequest()
                )
        );

        assertTrue(exception.getMessage().contains("No initial policy version found"));

        verify(policyTransactionRepository).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).saveAndFlush(any(PolicyPeriod.class));
        assertEquals("CANCELLED", activePeriod.getStatus());
    }


    // ---------------------------------------------------------------------
    // OOS unit tests
    // ---------------------------------------------------------------------

    @Test
    void processOos_shouldApplyChangesWhenNoLaterCompletedTransactionExists() {

        OosRequest request = validOosRequest();

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyTransactionRepository
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate()))
                .thenReturn(false);

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(version(1)), Optional.of(version(2)));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processOos(policyId, request);

        assertNotNull(response);
        assertEquals("OOS", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(policyId, response.getPolicyId());
        assertEquals(request.getEffectiveDate(), response.getEffectiveDate());
        assertEquals(periodId, response.getSourcePeriodId());
        assertEquals(periodId, response.getResultingPeriodId());

        assertMoneyEquals("14000.00", activePeriod.getPremium());
        assertMoneyEquals("1000000.00", activePeriod.getCoverageAmount());

        ArgumentCaptor<PolicyVersion> versionCaptor =
                ArgumentCaptor.forClass(PolicyVersion.class);

        verify(policyVersionRepository, times(2))
                .saveAndFlush(versionCaptor.capture());

        List<PolicyVersion> snapshots = versionCaptor.getAllValues();

        assertEquals(2, snapshots.size());
        assertEquals(2, snapshots.get(0).getVersionNumber());
        assertEquals("BEFORE", snapshots.get(0).getSnapshotType());
        assertMoneyEquals(
                "12500.00",
                (BigDecimal) snapshots.get(0).getPolicySnapshot().get("premium")
        );

        assertEquals(3, snapshots.get(1).getVersionNumber());
        assertEquals("AFTER", snapshots.get(1).getSnapshotType());
        assertMoneyEquals(
                "14000.00",
                (BigDecimal) snapshots.get(1).getPolicySnapshot().get("premium")
        );

        assertSame(snapshots.get(0).getTransaction(), snapshots.get(1).getTransaction());
        assertEquals("COMPLETED", snapshots.get(1).getTransaction().getStatus());

        verify(policyPeriodRepository).save(activePeriod);
        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
    }

    @Test
    void processOos_shouldRejectWhenLaterMtaExists() {

        OosRequest request = validOosRequest();

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyTransactionRepository
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate()))
                .thenReturn(true);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processOos(policyId, request)
        );

        assertEquals(
                "OOS transaction cannot be processed because a "
                        + "later-dated completed transaction already exists",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).save(any(PolicyPeriod.class));

        assertMoneyEquals("12500.00", activePeriod.getPremium());
        assertMoneyEquals("1000000.00", activePeriod.getCoverageAmount());
    }

    @Test
    void processOos_shouldRejectWhenLaterCancellationExists() {

        OosRequest request = validOosRequest();

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        when(policyTransactionRepository
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate()))
                .thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processOos(policyId, request)
        );

        verify(policyTransactionRepository)
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate());

        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).save(any(PolicyPeriod.class));
    }

    @Test
    void processOos_shouldRejectEffectiveDateOutsidePolicyPeriod() {

        OosRequest request = validOosRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processOos(policyId, request)
        );

        assertEquals(
                "OOS effective date must be within the active policy period",
                exception.getMessage()
        );

        verify(policyTransactionRepository, never())
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        any(UUID.class), anyString(), any(LocalDate.class));
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
        verify(policyPeriodRepository, never()).save(any(PolicyPeriod.class));
    }

    @Test
    void processOos_shouldThrowExceptionWhenPolicyDoesNotExist() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> policyTransactionService.processOos(policyId, validOosRequest())
        );

        assertEquals("Policy not found: " + policyId, exception.getMessage());

        verify(policyPeriodRepository, never())
                .findByPolicyIdAndStatusForUpdate(any(UUID.class), anyString());
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processOos_shouldThrowExceptionWhenNoActivePolicyPeriodExists() {

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> policyTransactionService.processOos(policyId, validOosRequest())
        );

        assertEquals(
                "No active policy period found for policy: " + policyId,
                exception.getMessage()
        );

        verify(policyTransactionRepository, never())
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        any(UUID.class), anyString(), any(LocalDate.class));
        verify(policyTransactionRepository, never()).save(any(PolicyTransaction.class));
        verify(policyVersionRepository, never()).saveAndFlush(any(PolicyVersion.class));
    }

    @Test
    void processOos_shouldAllowSameEffectiveDateAsExistingTransaction() {

        OosRequest request = validOosRequest();

        when(policyRepository.findById(policyId))
                .thenReturn(Optional.of(policy));

        when(policyPeriodRepository.findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE"))
                .thenReturn(Optional.of(activePeriod));

        // The repository query uses greater-than, so an equal date is not a conflict.
        when(policyTransactionRepository
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate()))
                .thenReturn(false);

        when(policyVersionRepository.findTopByPolicyPeriodIdOrderByVersionNumberDesc(periodId))
                .thenReturn(Optional.of(version(1)), Optional.of(version(2)));

        mockTransactionSaveWithGeneratedFields();

        PolicyTransactionResponse response =
                policyTransactionService.processOos(policyId, request);

        assertNotNull(response);
        assertEquals("OOS", response.getTransactionType());
        assertEquals("COMPLETED", response.getStatus());
        assertEquals(request.getEffectiveDate(), response.getEffectiveDate());

        verify(policyTransactionRepository)
                .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                        periodId, "COMPLETED", request.getEffectiveDate());

        verify(policyTransactionRepository, times(2))
                .save(any(PolicyTransaction.class));
        verify(policyVersionRepository, times(2))
                .saveAndFlush(any(PolicyVersion.class));
    }

    // ---------------------------------------------------------------------
    // Test helpers
    // ---------------------------------------------------------------------



    private OosRequest validOosRequest() {
        OosRequest request = new OosRequest();
        request.setEffectiveDate(LocalDate.of(2027, 4, 1));
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Correct policy details effective from an earlier date");
        return request;
    }

    private ReinstatementRequest validReinstatementRequest() {
        ReinstatementRequest request = new ReinstatementRequest();
        request.setEffectiveDate(LocalDate.of(2027, 7, 1));
        request.setReason("Customer cleared outstanding requirements");
        return request;
    }

    private CancellationRequest validCancellationRequest() {
        CancellationRequest request = new CancellationRequest();
        request.setEffectiveDate(LocalDate.of(2027, 6, 30));
        request.setReason("Customer requested policy cancellation");
        return request;
    }

    private RenewalRequest validRenewalRequest() {
        RenewalRequest request = new RenewalRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));
        request.setNewEndDate(LocalDate.of(2028, 12, 31));
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setRevisedCoverageAmount(new BigDecimal("1500000.00"));
        request.setReason("Annual policy renewal");
        return request;
    }

    private PolicyVersion version(int versionNumber) {
        PolicyVersion version = new PolicyVersion();
        version.setVersionNumber(versionNumber);
        return version;
    }

    private void mockTransactionSaveWithGeneratedFields() {
        when(policyTransactionRepository.save(any(PolicyTransaction.class)))
                .thenAnswer(invocation -> {
                    PolicyTransaction transaction = invocation.getArgument(0);

                    if (transaction.getId() == null) {
                        transaction.setId(UUID.randomUUID());
                    }

                    if (transaction.getCreatedAt() == null) {
                        transaction.setCreatedAt(LocalDateTime.now());
                    }

                    return transaction;
                });
    }

    private void assertMoneyEquals(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}