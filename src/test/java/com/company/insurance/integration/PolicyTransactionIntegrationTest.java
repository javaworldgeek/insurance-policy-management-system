package com.company.insurance.integration;

import com.company.insurance.config.TestcontainersConfiguration;
import com.company.insurance.policy.dto.CancellationRequest;
import com.company.insurance.policy.dto.MtaRequest;
import com.company.insurance.policy.dto.OosRequest;
import com.company.insurance.policy.dto.RenewalRequest;
import com.company.insurance.policy.dto.ReinstatementRequest;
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
import com.company.insurance.policy.repository.PolicyTransactionRepository;
import com.company.insurance.policy.repository.PolicyVersionRepository;
import com.company.insurance.policy.service.PolicySnapshotService;
import com.company.insurance.policy.service.PolicyTransactionService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Import({
        TestcontainersConfiguration.class,
        PolicyTransactionService.class,
        PolicySnapshotService.class
})
class PolicyTransactionIntegrationTest {

    @Autowired
    private PolicyTransactionService policyTransactionService;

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
    private PolicyTransactionRepository policyTransactionRepository;

    @Autowired
    private PolicyVersionRepository policyVersionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldProcessMtaAndPersistTransactionAndSnapshots() {

        // Arrange
        PolicyPeriod period = createPolicyPeriod();

        MtaRequest request = new MtaRequest();
        request.setEffectiveDate(LocalDate.of(2027, 6, 1));
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setReason("Premium revision after endorsement");

        // Act
        var response = policyTransactionService.processMta(
                period.getPolicy().getId(),
                request
        );

        // Force pending JPA changes to PostgreSQL
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        // Assert: transaction response
        assertThat(response).isNotNull();
        assertThat(response.getTransactionNumber()).startsWith("MTA-");
        assertThat(response.getTransactionType()).isEqualTo("MTA");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSourcePeriodId()).isEqualTo(period.getId());
        assertThat(response.getResultingPeriodId()).isEqualTo(period.getId());

        // Assert: transaction persisted as COMPLETED
        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE id = ?
                  AND transaction_type = 'MTA'
                  AND transaction_status = 'COMPLETED'
                """,
                Integer.class,
                response.getId()
        );

        assertThat(transactionCount).isEqualTo(1);

        // Assert: policy period premium updated
        BigDecimal updatedPremium = jdbcTemplate.queryForObject(
                """
                SELECT premium
                FROM policy_periods
                WHERE id = ?
                """,
                BigDecimal.class,
                period.getId()
        );

        assertThat(updatedPremium)
                .isEqualByComparingTo("14000.00");

        // Assert: BEFORE and AFTER snapshots persisted
        Integer snapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type IN ('BEFORE', 'AFTER')
                """,
                Integer.class,
                response.getId(),
                period.getId()
        );

        assertThat(snapshotCount).isEqualTo(2);

        // Assert: version sequence
        Integer beforeVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                Integer.class,
                response.getId()
        );

        Integer afterVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                Integer.class,
                response.getId()
        );

        assertThat(beforeVersion).isEqualTo(2);
        assertThat(afterVersion).isEqualTo(3);

        // Assert: JSONB snapshot contents
        String beforePremium = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'premium'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                String.class,
                response.getId()
        );

        String afterPremium = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'premium'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                String.class,
                response.getId()
        );

        assertThat(beforePremium).isEqualTo("12500.00");
        assertThat(afterPremium).isEqualTo("14000.00");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackEntireMtaWhenPolicyPeriodUpdateFails() {

        // Arrange: create valid policy data outside a test transaction
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        // Install a temporary PostgreSQL trigger that rejects period updates
        createPolicyPeriodUpdateFailureTrigger();

        try {
            MtaRequest request = new MtaRequest();
            request.setEffectiveDate(LocalDate.of(2027, 6, 1));
            request.setRevisedPremium(new BigDecimal("14000.00"));
            request.setReason("Testing transaction rollback");

            // Act & Assert: MTA must fail when PostgreSQL rejects the update
            assertThatThrownBy(() ->
                    policyTransactionService.processMta(policyId, request)
            ).isInstanceOf(RuntimeException.class);

            // Assert: original premium remains unchanged
            BigDecimal persistedPremium = jdbcTemplate.queryForObject(
                    """
                    SELECT premium
                    FROM policy_periods
                    WHERE id = ?
                    """,
                    BigDecimal.class,
                    periodId
            );

            assertThat(persistedPremium)
                    .isEqualByComparingTo("12500.00");

            // Assert: no MTA transaction was committed
            Integer transactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_transactions
                    WHERE policy_id = ?
                      AND transaction_type = 'MTA'
                    """,
                    Integer.class,
                    policyId
            );

            assertThat(transactionCount).isZero();

            // Assert: no BEFORE or AFTER snapshots were committed
            Integer transactionSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type IN ('BEFORE', 'AFTER')
                    """,
                    Integer.class,
                    periodId
            );

            assertThat(transactionSnapshotCount).isZero();

            // Assert: original INITIAL snapshot is still present
            Integer initialSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type = 'INITIAL'
                      AND version_number = 1
                    """,
                    Integer.class,
                    periodId
            );

            assertThat(initialSnapshotCount).isEqualTo(1);

        } finally {
            // Always remove the temporary database trigger
            dropPolicyPeriodUpdateFailureTrigger();
        }
    }


    @Test
    void shouldProcessRenewalAndPersistNewPolicyPeriodAndSnapshots() {

        // Arrange
        PolicyPeriod oldPeriod = createPolicyPeriod();
        UUID policyId = oldPeriod.getPolicy().getId();

        RenewalRequest request = createValidRenewalRequest();

        // Act
        var response = policyTransactionService.processRenewal(policyId, request);

        // Force pending JPA changes to PostgreSQL
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        // Assert: transaction response
        assertThat(response).isNotNull();
        assertThat(response.getTransactionNumber()).startsWith("REN-");
        assertThat(response.getTransactionType()).isEqualTo("RENEWAL");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSourcePeriodId()).isEqualTo(oldPeriod.getId());
        assertThat(response.getResultingPeriodId()).isNotNull();
        assertThat(response.getResultingPeriodId()).isNotEqualTo(oldPeriod.getId());

        // Assert: old period is expired
        String oldPeriodStatus = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM policy_periods
                WHERE id = ?
                """,
                String.class,
                oldPeriod.getId()
        );
        assertThat(oldPeriodStatus).isEqualTo("EXPIRED");

        // Assert: new period is active and contains renewed coverage
        Integer newTermNumber = jdbcTemplate.queryForObject(
                """
                SELECT term_number
                FROM policy_periods
                WHERE id = ?
                """,
                Integer.class,
                response.getResultingPeriodId()
        );
        String newPeriodStatus = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM policy_periods
                WHERE id = ?
                """,
                String.class,
                response.getResultingPeriodId()
        );
        LocalDate newStartDate = jdbcTemplate.queryForObject(
                """
                SELECT start_date
                FROM policy_periods
                WHERE id = ?
                """,
                LocalDate.class,
                response.getResultingPeriodId()
        );
        LocalDate newEndDate = jdbcTemplate.queryForObject(
                """
                SELECT end_date
                FROM policy_periods
                WHERE id = ?
                """,
                LocalDate.class,
                response.getResultingPeriodId()
        );
        BigDecimal newPremium = jdbcTemplate.queryForObject(
                """
                SELECT premium
                FROM policy_periods
                WHERE id = ?
                """,
                BigDecimal.class,
                response.getResultingPeriodId()
        );
        BigDecimal newCoverage = jdbcTemplate.queryForObject(
                """
                SELECT coverage_amount
                FROM policy_periods
                WHERE id = ?
                """,
                BigDecimal.class,
                response.getResultingPeriodId()
        );

        assertThat(newTermNumber).isEqualTo(2);
        assertThat(newPeriodStatus).isEqualTo("ACTIVE");
        assertThat(newStartDate).isEqualTo(LocalDate.of(2028, 1, 1));
        assertThat(newEndDate).isEqualTo(LocalDate.of(2028, 12, 31));
        assertThat(newPremium).isEqualByComparingTo("14000.00");
        assertThat(newCoverage).isEqualByComparingTo("1500000.00");

        // Assert: transaction persisted as COMPLETED
        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE id = ?
                  AND transaction_type = 'RENEWAL'
                  AND transaction_status = 'COMPLETED'
                """,
                Integer.class,
                response.getId()
        );
        assertThat(transactionCount).isEqualTo(1);

        // Assert: old-period BEFORE and AFTER snapshots
        Integer oldPeriodSnapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type IN ('BEFORE', 'AFTER')
                """,
                Integer.class,
                response.getId(),
                oldPeriod.getId()
        );
        assertThat(oldPeriodSnapshotCount).isEqualTo(2);

        Integer oldBeforeVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                Integer.class,
                response.getId(),
                oldPeriod.getId()
        );
        Integer oldAfterVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                Integer.class,
                response.getId(),
                oldPeriod.getId()
        );
        assertThat(oldBeforeVersion).isEqualTo(2);
        assertThat(oldAfterVersion).isEqualTo(3);

        String oldBeforeStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                String.class,
                response.getId(),
                oldPeriod.getId()
        );
        String oldAfterStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                String.class,
                response.getId(),
                oldPeriod.getId()
        );
        assertThat(oldBeforeStatus).isEqualTo("ACTIVE");
        assertThat(oldAfterStatus).isEqualTo("EXPIRED");

        // Assert: new period starts its own version sequence at INITIAL version 1
        Integer newInitialSnapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'INITIAL'
                  AND version_number = 1
                """,
                Integer.class,
                response.getId(),
                response.getResultingPeriodId()
        );
        assertThat(newInitialSnapshotCount).isEqualTo(1);

        String newInitialPremium = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'premium'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'INITIAL'
                """,
                String.class,
                response.getId(),
                response.getResultingPeriodId()
        );
        String newInitialCoverage = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'coverageAmount'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'INITIAL'
                """,
                String.class,
                response.getId(),
                response.getResultingPeriodId()
        );
        assertThat(newInitialPremium).isEqualTo("14000.00");
        assertThat(newInitialCoverage).isEqualTo("1500000.00");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackEntireRenewalWhenNewPolicyPeriodInsertFails() {

        // Arrange: create valid policy data outside a test transaction
        PolicyPeriod oldPeriod = createPolicyPeriod();
        UUID policyId = oldPeriod.getPolicy().getId();
        UUID oldPeriodId = oldPeriod.getId();

        // Install a temporary PostgreSQL trigger that rejects the new term insert.
        // This failure occurs after the old term and its snapshots have been modified.
        createPolicyPeriodInsertFailureTrigger();

        try {
            RenewalRequest request = createValidRenewalRequest();

            // Act & Assert: PostgreSQL rejects the new period insert.
            assertThatThrownBy(() ->
                    policyTransactionService.processRenewal(policyId, request)
            ).isInstanceOf(RuntimeException.class);

            // Assert: original period status is restored by transaction rollback.
            String persistedOldPeriodStatus = jdbcTemplate.queryForObject(
                    """
                    SELECT status
                    FROM policy_periods
                    WHERE id = ?
                    """,
                    String.class,
                    oldPeriodId
            );
            assertThat(persistedOldPeriodStatus).isEqualTo("ACTIVE");

            // Assert: no Renewal transaction was committed.
            Integer renewalTransactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_transactions
                    WHERE policy_id = ?
                      AND transaction_type = 'RENEWAL'
                    """,
                    Integer.class,
                    policyId
            );
            assertThat(renewalTransactionCount).isZero();

            // Assert: no Renewal BEFORE/AFTER snapshots were committed.
            Integer renewalSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type IN ('BEFORE', 'AFTER')
                    """,
                    Integer.class,
                    oldPeriodId
            );
            assertThat(renewalSnapshotCount).isZero();

            // Assert: original INITIAL snapshot remains intact.
            Integer initialSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type = 'INITIAL'
                      AND version_number = 1
                    """,
                    Integer.class,
                    oldPeriodId
            );
            assertThat(initialSnapshotCount).isEqualTo(1);

            // Assert: no second policy period was committed.
            Integer periodCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_periods
                    WHERE policy_id = ?
                    """,
                    Integer.class,
                    policyId
            );
            assertThat(periodCount).isEqualTo(1);

        } finally {
            // Always remove the temporary database trigger.
            dropPolicyPeriodInsertFailureTrigger();
        }
    }


    @Test
    void shouldProcessCancellationAndPersistTransactionAndSnapshots() {

        // Arrange
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();

        CancellationRequest request = createValidCancellationRequest();

        // Act
        var response = policyTransactionService.processCancellation(policyId, request);

        // Force pending JPA changes to PostgreSQL
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        // Assert: transaction response
        assertThat(response).isNotNull();
        assertThat(response.getTransactionNumber()).startsWith("CAN-");
        assertThat(response.getTransactionType()).isEqualTo("CANCELLATION");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSourcePeriodId()).isEqualTo(period.getId());
        assertThat(response.getResultingPeriodId()).isEqualTo(period.getId());

        // Assert: active period is cancelled; policy financial values remain unchanged
        String persistedStatus = jdbcTemplate.queryForObject(
                """
                SELECT status
                FROM policy_periods
                WHERE id = ?
                """,
                String.class,
                period.getId()
        );
        BigDecimal persistedPremium = jdbcTemplate.queryForObject(
                """
                SELECT premium
                FROM policy_periods
                WHERE id = ?
                """,
                BigDecimal.class,
                period.getId()
        );
        BigDecimal persistedCoverage = jdbcTemplate.queryForObject(
                """
                SELECT coverage_amount
                FROM policy_periods
                WHERE id = ?
                """,
                BigDecimal.class,
                period.getId()
        );

        assertThat(persistedStatus).isEqualTo("CANCELLED");
        assertThat(persistedPremium).isEqualByComparingTo("12500.00");
        assertThat(persistedCoverage).isEqualByComparingTo("1000000.00");

        // Assert: cancellation transaction persisted as COMPLETED
        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE id = ?
                  AND transaction_type = 'CANCELLATION'
                  AND transaction_status = 'COMPLETED'
                """,
                Integer.class,
                response.getId()
        );
        assertThat(transactionCount).isEqualTo(1);

        // Assert: exactly two cancellation snapshots were persisted
        Integer snapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type IN ('BEFORE', 'AFTER')
                """,
                Integer.class,
                response.getId(),
                period.getId()
        );
        assertThat(snapshotCount).isEqualTo(2);

        Integer beforeVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                Integer.class,
                response.getId()
        );
        Integer afterVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                Integer.class,
                response.getId()
        );

        assertThat(beforeVersion).isEqualTo(2);
        assertThat(afterVersion).isEqualTo(3);

        // Assert: snapshot JSONB records the state transition
        String beforeStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                String.class,
                response.getId()
        );
        String afterStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                String.class,
                response.getId()
        );

        assertThat(beforeStatus).isEqualTo("ACTIVE");
        assertThat(afterStatus).isEqualTo("CANCELLED");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackEntireCancellationWhenPolicyPeriodUpdateFails() {

        // Arrange: create valid policy data outside a test transaction
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        // Reuse the PostgreSQL trigger that rejects policy-period updates.
        createPolicyPeriodUpdateFailureTrigger();

        try {
            CancellationRequest request = createValidCancellationRequest();

            // Act & Assert: cancellation must fail when PostgreSQL rejects the update
            assertThatThrownBy(() ->
                    policyTransactionService.processCancellation(policyId, request)
            ).isInstanceOf(RuntimeException.class);

            // Assert: original period remains ACTIVE after rollback
            String persistedStatus = jdbcTemplate.queryForObject(
                    """
                    SELECT status
                    FROM policy_periods
                    WHERE id = ?
                    """,
                    String.class,
                    periodId
            );
            assertThat(persistedStatus).isEqualTo("ACTIVE");

            // Assert: no cancellation transaction was committed
            Integer transactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_transactions
                    WHERE policy_id = ?
                      AND transaction_type = 'CANCELLATION'
                    """,
                    Integer.class,
                    policyId
            );
            assertThat(transactionCount).isZero();

            // Assert: no cancellation BEFORE/AFTER snapshots were committed
            Integer transactionSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type IN ('BEFORE', 'AFTER')
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(transactionSnapshotCount).isZero();

            // Assert: original INITIAL snapshot remains intact
            Integer initialSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type = 'INITIAL'
                      AND version_number = 1
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(initialSnapshotCount).isEqualTo(1);

        } finally {
            // Always remove the temporary database trigger
            dropPolicyPeriodUpdateFailureTrigger();
        }
    }



    @Test
    void shouldProcessReinstatementAndPersistTransactionAndSnapshots() {

        // Arrange: create a cancelled policy period with its original INITIAL snapshot.
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        period.setStatus("CANCELLED");
        policyPeriodRepository.saveAndFlush(period);

        ReinstatementRequest request = createValidReinstatementRequest();

        // Act
        var response = policyTransactionService.processReinstatement(policyId, request);

        // Force pending JPA changes to PostgreSQL.
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        // Assert: transaction response.
        assertThat(response).isNotNull();
        assertThat(response.getTransactionNumber()).startsWith("REI-");
        assertThat(response.getTransactionType()).isEqualTo("REINSTATEMENT");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSourcePeriodId()).isEqualTo(periodId);
        assertThat(response.getResultingPeriodId()).isEqualTo(periodId);

        // Assert: same period is active again; coverage details are unchanged.
        String persistedStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM policy_periods WHERE id = ?",
                String.class,
                periodId
        );
        BigDecimal persistedPremium = jdbcTemplate.queryForObject(
                "SELECT premium FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        BigDecimal persistedCoverage = jdbcTemplate.queryForObject(
                "SELECT coverage_amount FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        LocalDate persistedStartDate = jdbcTemplate.queryForObject(
                "SELECT start_date FROM policy_periods WHERE id = ?",
                LocalDate.class,
                periodId
        );
        LocalDate persistedEndDate = jdbcTemplate.queryForObject(
                "SELECT end_date FROM policy_periods WHERE id = ?",
                LocalDate.class,
                periodId
        );

        assertThat(persistedStatus).isEqualTo("ACTIVE");
        assertThat(persistedPremium).isEqualByComparingTo("12500.00");
        assertThat(persistedCoverage).isEqualByComparingTo("1000000.00");
        assertThat(persistedStartDate).isEqualTo(LocalDate.of(2027, 1, 1));
        assertThat(persistedEndDate).isEqualTo(LocalDate.of(2027, 12, 31));

        // Assert: completed reinstatement transaction persisted.
        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE id = ?
                  AND transaction_type = 'REINSTATEMENT'
                  AND transaction_status = 'COMPLETED'
                """,
                Integer.class,
                response.getId()
        );
        assertThat(transactionCount).isEqualTo(1);

        // Assert: exactly two reinstatement snapshots persisted.
        Integer snapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type IN ('BEFORE', 'AFTER')
                """,
                Integer.class,
                response.getId(),
                periodId
        );
        assertThat(snapshotCount).isEqualTo(2);

        Integer beforeVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                Integer.class,
                response.getId(),
                periodId
        );
        Integer afterVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                Integer.class,
                response.getId(),
                periodId
        );

        assertThat(beforeVersion).isEqualTo(2);
        assertThat(afterVersion).isEqualTo(3);

        // Assert: JSONB snapshots record CANCELLED -> ACTIVE.
        String beforeStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                String.class,
                response.getId(),
                periodId
        );
        String afterStatus = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'status'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                String.class,
                response.getId(),
                periodId
        );

        assertThat(beforeStatus).isEqualTo("CANCELLED");
        assertThat(afterStatus).isEqualTo("ACTIVE");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackEntireReinstatementWhenPolicyPeriodUpdateFails() {

        // Arrange: create and cancel a policy period outside a test transaction.
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        period.setStatus("CANCELLED");
        policyPeriodRepository.saveAndFlush(period);

        // Install a temporary PostgreSQL trigger that rejects the reactivation update.
        createPolicyPeriodUpdateFailureTrigger();

        try {
            ReinstatementRequest request = createValidReinstatementRequest();

            // Act & Assert: PostgreSQL rejects the policy-period update.
            assertThatThrownBy(() ->
                    policyTransactionService.processReinstatement(policyId, request)
            ).isInstanceOf(RuntimeException.class);

            // Assert: cancelled status remains unchanged after rollback.
            String persistedStatus = jdbcTemplate.queryForObject(
                    "SELECT status FROM policy_periods WHERE id = ?",
                    String.class,
                    periodId
            );
            assertThat(persistedStatus).isEqualTo("CANCELLED");

            // Assert: no reinstatement transaction was committed.
            Integer transactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_transactions
                    WHERE policy_id = ?
                      AND transaction_type = 'REINSTATEMENT'
                    """,
                    Integer.class,
                    policyId
            );
            assertThat(transactionCount).isZero();

            // Assert: no reinstatement BEFORE/AFTER snapshots were committed.
            Integer transactionSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type IN ('BEFORE', 'AFTER')
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(transactionSnapshotCount).isZero();

            // Assert: original INITIAL snapshot remains intact.
            Integer initialSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type = 'INITIAL'
                      AND version_number = 1
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(initialSnapshotCount).isEqualTo(1);

        } finally {
            // Always remove the temporary database trigger.
            dropPolicyPeriodUpdateFailureTrigger();
        }
    }


    @Test
    void shouldProcessOosAndPersistTransactionAndSnapshots() {

        // Arrange
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        OosRequest request = createValidOosRequest();

        // Act
        var response = policyTransactionService.processOos(policyId, request);

        // Force pending JPA changes to PostgreSQL.
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        // Assert: transaction response.
        assertThat(response).isNotNull();
        assertThat(response.getTransactionNumber()).startsWith("OOS-");
        assertThat(response.getTransactionType()).isEqualTo("OOS");
        assertThat(response.getStatus()).isEqualTo("COMPLETED");
        assertThat(response.getSourcePeriodId()).isEqualTo(periodId);
        assertThat(response.getResultingPeriodId()).isEqualTo(periodId);

        // Assert: policy period was updated.
        BigDecimal persistedPremium = jdbcTemplate.queryForObject(
                "SELECT premium FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        BigDecimal persistedCoverage = jdbcTemplate.queryForObject(
                "SELECT coverage_amount FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        assertThat(persistedPremium).isEqualByComparingTo("15000.00");
        assertThat(persistedCoverage).isEqualByComparingTo("1200000.00");

        // Assert: completed OOS transaction was persisted.
        Integer transactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE id = ?
                  AND transaction_type = 'OOS'
                  AND transaction_status = 'COMPLETED'
                """,
                Integer.class,
                response.getId()
        );
        assertThat(transactionCount).isEqualTo(1);

        // Assert: BEFORE and AFTER snapshots were persisted.
        Integer snapshotCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type IN ('BEFORE', 'AFTER')
                """,
                Integer.class,
                response.getId(),
                periodId
        );
        assertThat(snapshotCount).isEqualTo(2);

        Integer beforeVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                Integer.class,
                response.getId(),
                periodId
        );
        Integer afterVersion = jdbcTemplate.queryForObject(
                """
                SELECT version_number
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                Integer.class,
                response.getId(),
                periodId
        );
        assertThat(beforeVersion).isEqualTo(2);
        assertThat(afterVersion).isEqualTo(3);

        // Assert: JSONB snapshots preserve the original and revised values.
        String beforePremium = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'premium'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'BEFORE'
                """,
                String.class,
                response.getId(),
                periodId
        );
        String afterPremium = jdbcTemplate.queryForObject(
                """
                SELECT policy_snapshot ->> 'premium'
                FROM policy_versions
                WHERE transaction_id = ?
                  AND policy_period_id = ?
                  AND snapshot_type = 'AFTER'
                """,
                String.class,
                response.getId(),
                periodId
        );
        assertThat(beforePremium).isEqualTo("12500.00");
        assertThat(afterPremium).isEqualTo("15000.00");
    }

    @Test
    void shouldRejectOosWhenLaterCompletedTransactionExistsWithoutPersistingOos() {

        // Arrange: create a later-dated completed MTA transaction.
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        MtaRequest laterMtaRequest = new MtaRequest();
        laterMtaRequest.setEffectiveDate(LocalDate.of(2027, 7, 1));
        laterMtaRequest.setRevisedPremium(new BigDecimal("14000.00"));
        laterMtaRequest.setReason("Later endorsement");

        policyTransactionService.processMta(policyId, laterMtaRequest);
        policyTransactionRepository.flush();
        policyVersionRepository.flush();
        policyPeriodRepository.flush();

        BigDecimal premiumBeforeOos = jdbcTemplate.queryForObject(
                "SELECT premium FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        Integer transactionsBeforeOos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM policy_transactions WHERE policy_id = ?",
                Integer.class,
                policyId
        );
        Integer versionsBeforeOos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM policy_versions WHERE policy_period_id = ?",
                Integer.class,
                periodId
        );

        // Act & Assert: OOS dated before the completed MTA must be rejected.
        assertThatThrownBy(() ->
                policyTransactionService.processOos(policyId, createValidOosRequest())
        ).isInstanceOf(RuntimeException.class);

        // Assert: no policy values, transaction records or snapshots were changed.
        BigDecimal premiumAfterOos = jdbcTemplate.queryForObject(
                "SELECT premium FROM policy_periods WHERE id = ?",
                BigDecimal.class,
                periodId
        );
        Integer transactionsAfterOos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM policy_transactions WHERE policy_id = ?",
                Integer.class,
                policyId
        );
        Integer versionsAfterOos = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM policy_versions WHERE policy_period_id = ?",
                Integer.class,
                periodId
        );
        Integer oosTransactionCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM policy_transactions
                WHERE policy_id = ?
                  AND transaction_type = 'OOS'
                """,
                Integer.class,
                policyId
        );

        assertThat(premiumAfterOos).isEqualByComparingTo(premiumBeforeOos);
        assertThat(transactionsAfterOos).isEqualTo(transactionsBeforeOos);
        assertThat(versionsAfterOos).isEqualTo(versionsBeforeOos);
        assertThat(oosTransactionCount).isZero();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackEntireOosWhenPolicyPeriodUpdateFails() {

        // Arrange: create valid policy data outside a test transaction.
        PolicyPeriod period = createPolicyPeriod();
        UUID policyId = period.getPolicy().getId();
        UUID periodId = period.getId();

        createPolicyPeriodUpdateFailureTrigger();

        try {
            OosRequest request = createValidOosRequest();

            // Act & Assert: PostgreSQL rejects the policy-period update.
            assertThatThrownBy(() ->
                    policyTransactionService.processOos(policyId, request)
            ).isInstanceOf(RuntimeException.class);

            // Assert: original policy values remain unchanged.
            BigDecimal persistedPremium = jdbcTemplate.queryForObject(
                    "SELECT premium FROM policy_periods WHERE id = ?",
                    BigDecimal.class,
                    periodId
            );
            BigDecimal persistedCoverage = jdbcTemplate.queryForObject(
                    "SELECT coverage_amount FROM policy_periods WHERE id = ?",
                    BigDecimal.class,
                    periodId
            );
            assertThat(persistedPremium).isEqualByComparingTo("12500.00");
            assertThat(persistedCoverage).isEqualByComparingTo("1000000.00");

            // Assert: no OOS transaction or transaction snapshots were committed.
            Integer transactionCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_transactions
                    WHERE policy_id = ?
                      AND transaction_type = 'OOS'
                    """,
                    Integer.class,
                    policyId
            );
            Integer snapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type IN ('BEFORE', 'AFTER')
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(transactionCount).isZero();
            assertThat(snapshotCount).isZero();

            // Assert: the original INITIAL snapshot remains.
            Integer initialSnapshotCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM policy_versions
                    WHERE policy_period_id = ?
                      AND snapshot_type = 'INITIAL'
                      AND version_number = 1
                    """,
                    Integer.class,
                    periodId
            );
            assertThat(initialSnapshotCount).isEqualTo(1);

        } finally {
            dropPolicyPeriodUpdateFailureTrigger();
        }
    }

    private OosRequest createValidOosRequest() {
        OosRequest request = new OosRequest();
        request.setEffectiveDate(LocalDate.of(2027, 6, 1));
        request.setRevisedPremium(new BigDecimal("15000.00"));
        request.setRevisedCoverageAmount(new BigDecimal("1200000.00"));
        request.setReason("Correcting an earlier policy change");
        return request;
    }

    private ReinstatementRequest createValidReinstatementRequest() {
        ReinstatementRequest request = new ReinstatementRequest();
        request.setEffectiveDate(LocalDate.of(2027, 7, 1));
        request.setReason("Customer cleared outstanding requirements");
        return request;
    }

    private CancellationRequest createValidCancellationRequest() {
        CancellationRequest request = new CancellationRequest();
        request.setEffectiveDate(LocalDate.of(2027, 6, 30));
        request.setReason("Customer requested policy cancellation");
        return request;
    }

    private RenewalRequest createValidRenewalRequest() {
        RenewalRequest request = new RenewalRequest();
        request.setEffectiveDate(LocalDate.of(2028, 1, 1));
        request.setNewEndDate(LocalDate.of(2028, 12, 31));
        request.setRevisedPremium(new BigDecimal("14000.00"));
        request.setRevisedCoverageAmount(new BigDecimal("1500000.00"));
        request.setReason("Annual policy renewal");
        return request;
    }

    private void createPolicyPeriodInsertFailureTrigger() {

        jdbcTemplate.execute(
                """
                CREATE OR REPLACE FUNCTION reject_policy_period_insert()
                RETURNS TRIGGER AS $$
                BEGIN
                    RAISE EXCEPTION 'Simulated policy period insert failure';
                END;
                $$ LANGUAGE plpgsql
                """
        );

        jdbcTemplate.execute(
                """
                CREATE TRIGGER trg_test_reject_policy_period_insert
                BEFORE INSERT ON policy_periods
                FOR EACH ROW
                EXECUTE FUNCTION reject_policy_period_insert()
                """
        );
    }

    private void dropPolicyPeriodInsertFailureTrigger() {

        jdbcTemplate.execute(
                """
                DROP TRIGGER IF EXISTS
                trg_test_reject_policy_period_insert
                ON policy_periods
                """
        );

        jdbcTemplate.execute(
                """
                DROP FUNCTION IF EXISTS reject_policy_period_insert()
                """
        );
    }

    private void createPolicyPeriodUpdateFailureTrigger() {

        jdbcTemplate.execute(
                """
                CREATE OR REPLACE FUNCTION reject_policy_period_update()
                RETURNS TRIGGER AS $$
                BEGIN
                    RAISE EXCEPTION 'Simulated policy period update failure';
                END;
                $$ LANGUAGE plpgsql
                """
        );

        jdbcTemplate.execute(
                """
                CREATE TRIGGER trg_test_reject_policy_period_update
                BEFORE UPDATE ON policy_periods
                FOR EACH ROW
                EXECUTE FUNCTION reject_policy_period_update()
                """
        );
    }

    private void dropPolicyPeriodUpdateFailureTrigger() {

        jdbcTemplate.execute(
                """
                DROP TRIGGER IF EXISTS
                trg_test_reject_policy_period_update
                ON policy_periods
                """
        );

        jdbcTemplate.execute(
                """
                DROP FUNCTION IF EXISTS reject_policy_period_update()
                """
        );
    }

    private PolicyPeriod createPolicyPeriod() {

        // 1. Create customer
        Customer customer = new Customer(
                "Integration",
                "Customer",
                "mta-" + UUID.randomUUID() + "@example.com",
                "9876543210"
        );

        customer = customerRepository.saveAndFlush(customer);

        // 2. Create insurance product
        InsuranceProduct product = new InsuranceProduct();
        product.setProductCode(
                "MTA-" + UUID.randomUUID()
                        .toString().substring(0, 8)
        );
        product.setProductName("MTA Integration Product");
        product.setPremiumRate(new BigDecimal("0.012500"));
        product.setMinimumCoverageAmount(
                new BigDecimal("100000.00")
        );
        product.setMaximumCoverageAmount(
                new BigDecimal("5000000.00")
        );
        product.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        product.setEffectiveTo(null);
        product.setActive(true);

        product = insuranceProductRepository.saveAndFlush(product);

        // 3. Create policy application
        PolicyApplication application = new PolicyApplication();
        application.setApplicationNumber(
                "APP-MTA-" + UUID.randomUUID()
                        .toString().substring(0, 8)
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

        // 4. Create issued policy
        Policy policy = new Policy();
        policy.setPolicyNumber(
                "POL-MTA-" + UUID.randomUUID()
                        .toString().substring(0, 8)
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

        // 5. Create active policy period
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

        // 6. Create initial policy version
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