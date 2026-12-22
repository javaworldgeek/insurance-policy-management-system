package com.company.insurance.policy.service;

import com.company.insurance.policy.dto.CancellationRequest;
import com.company.insurance.policy.dto.MtaRequest;
import com.company.insurance.policy.dto.OosRequest;
import com.company.insurance.policy.dto.PolicyTransactionResponse;
import com.company.insurance.policy.dto.ReinstatementRequest;
import com.company.insurance.policy.dto.RenewalRequest;
import com.company.insurance.policy.entity.Policy;
import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.entity.PolicyTransaction;
import com.company.insurance.policy.entity.PolicyVersion;
import com.company.insurance.policy.repository.PolicyPeriodRepository;
import com.company.insurance.policy.repository.PolicyRepository;
import com.company.insurance.policy.repository.PolicyTransactionRepository;
import com.company.insurance.policy.repository.PolicyVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PolicyTransactionService {

    private final PolicyRepository policyRepository;
    private final PolicyPeriodRepository policyPeriodRepository;
    private final PolicyTransactionRepository policyTransactionRepository;
    private final PolicyVersionRepository policyVersionRepository;

    public PolicyTransactionService(
            PolicyRepository policyRepository,
            PolicyPeriodRepository policyPeriodRepository,
            PolicyTransactionRepository policyTransactionRepository,
            PolicyVersionRepository policyVersionRepository
    ) {
        this.policyRepository = policyRepository;
        this.policyPeriodRepository = policyPeriodRepository;
        this.policyTransactionRepository = policyTransactionRepository;
        this.policyVersionRepository = policyVersionRepository;
    }

    @Transactional
    public PolicyTransactionResponse processMta(
            UUID policyId,
            MtaRequest request
    ) {
        // 1. Verify that the policy exists.
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Policy not found: " + policyId
                ));

        // 2. Lock the active policy period.
        PolicyPeriod period = policyPeriodRepository
                .findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE")
                .orElseThrow(() -> new IllegalStateException(
                        "No active policy period found for policy: " + policyId
                ));

        // 3. Validate the effective date.
        if (request.getEffectiveDate().isBefore(period.getStartDate())
                || request.getEffectiveDate().isAfter(period.getEndDate())) {
            throw new IllegalArgumentException(
                    "MTA effective date must be within the active policy period"
            );
        }

        // 4. Create the transaction.
        PolicyTransaction transaction = new PolicyTransaction();
        transaction.setTransactionNumber("MTA-" + UUID.randomUUID());
        transaction.setPolicy(policy);
        transaction.setSourcePeriod(period);
        transaction.setResultingPeriod(period);
        transaction.setTransactionType("MTA");
        transaction.setStatus("PENDING");
        transaction.setEffectiveDate(request.getEffectiveDate());
        transaction.setTransactionDate(LocalDate.now());
        transaction.setReason(request.getReason());
        transaction.setCreatedBy("SYSTEM");

        transaction = policyTransactionRepository.save(transaction);

        // 5. Capture the BEFORE snapshot.
        int beforeVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, beforeVersion, "BEFORE");

        // 6. Apply the requested changes.
        if (request.getRevisedPremium() != null) {
            period.setPremium(request.getRevisedPremium());
        }

        if (request.getRevisedCoverageAmount() != null) {
            period.setCoverageAmount(request.getRevisedCoverageAmount());
        }

        policyPeriodRepository.save(period);

        // 7. Capture the AFTER snapshot.
        int afterVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, afterVersion, "AFTER");

        // 8. Complete the transaction.
        transaction.setStatus("COMPLETED");
        transaction = policyTransactionRepository.save(transaction);

        return mapToResponse(transaction);
    }

    @Transactional
    public PolicyTransactionResponse processRenewal(
            UUID policyId,
            RenewalRequest request
    ) {
        // 1. Verify that the policy exists.
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Policy not found: " + policyId
                ));

        // 2. Lock the currently active period.
        PolicyPeriod currentPeriod = policyPeriodRepository
                .findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE")
                .orElseThrow(() -> new IllegalStateException(
                        "No active policy period found for policy: " + policyId
                ));

        // 3. Verify that the active period is the latest term.
        List<PolicyPeriod> periods =
                policyPeriodRepository.findByPolicyIdOrderByTermNumberDesc(
                        policyId
                );

        if (periods.isEmpty()
                || !periods.get(0).getId().equals(currentPeriod.getId())) {
            throw new IllegalStateException(
                    "The active policy period is not the latest term"
            );
        }

        // 4. Validate the renewal effective date.
        LocalDate expectedRenewalDate =
                currentPeriod.getEndDate().plusDays(1);

        if (!request.getEffectiveDate().equals(expectedRenewalDate)) {
            throw new IllegalArgumentException(
                    "Renewal effective date must be the day after "
                            + "the current policy period ends: "
                            + expectedRenewalDate
            );
        }

        // 5. Validate the new coverage period.
        if (!request.getNewEndDate().isAfter(request.getEffectiveDate())) {
            throw new IllegalArgumentException(
                    "Renewal end date must be after renewal effective date"
            );
        }

        // 6. Create the renewal transaction.
        PolicyTransaction transaction = new PolicyTransaction();
        transaction.setTransactionNumber("REN-" + UUID.randomUUID());
        transaction.setPolicy(policy);
        transaction.setSourcePeriod(currentPeriod);
        transaction.setTransactionType("RENEWAL");
        transaction.setStatus("PENDING");
        transaction.setEffectiveDate(request.getEffectiveDate());
        transaction.setTransactionDate(LocalDate.now());
        transaction.setReason(request.getReason());
        transaction.setCreatedBy("SYSTEM");

        transaction = policyTransactionRepository.save(transaction);

        // 7. Capture the current period BEFORE snapshot.
        int beforeVersion = getNextVersionNumber(currentPeriod);

        saveSnapshot(
                currentPeriod,
                transaction,
                beforeVersion,
                "BEFORE"
        );

        // 8. Expire the existing policy period.
        currentPeriod.setStatus("EXPIRED");
        policyPeriodRepository.save(currentPeriod);

        // 9. Capture the final state of the old period.
        int oldPeriodAfterVersion = getNextVersionNumber(currentPeriod);

        saveSnapshot(
                currentPeriod,
                transaction,
                oldPeriodAfterVersion,
                "AFTER"
        );

        // 10. Create the new policy period.
        PolicyPeriod newPeriod = new PolicyPeriod();
        newPeriod.setPolicy(policy);
        newPeriod.setTermNumber(currentPeriod.getTermNumber() + 1);
        newPeriod.setStartDate(request.getEffectiveDate());
        newPeriod.setEndDate(request.getNewEndDate());
        newPeriod.setPremium(request.getRevisedPremium());
        newPeriod.setCoverageAmount(request.getRevisedCoverageAmount());
        newPeriod.setStatus("ACTIVE");
        newPeriod.setIssuedAt(LocalDateTime.now());

        newPeriod = policyPeriodRepository.saveAndFlush(newPeriod);

        // 11. Link the transaction to the resulting period.
        transaction.setResultingPeriod(newPeriod);

        // 12. Capture the initial snapshot of the new period.
        saveSnapshot(
                newPeriod,
                transaction,
                1,
                "INITIAL"
        );

        // 13. Complete the renewal transaction.
        transaction.setStatus("COMPLETED");
        transaction = policyTransactionRepository.save(transaction);

        return mapToResponse(transaction);
    }

    @Transactional
    public PolicyTransactionResponse processCancellation(
            UUID policyId,
            CancellationRequest request
    ) {
        // 1. Verify that the policy exists.
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Policy not found: " + policyId
                ));

        // 2. Lock the active policy period.
        PolicyPeriod period = policyPeriodRepository
                .findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE")
                .orElseThrow(() -> new IllegalStateException(
                        "No active policy period found for policy: " + policyId
                ));

        // 3. Validate the cancellation effective date.
        if (request.getEffectiveDate().isBefore(period.getStartDate())
                || request.getEffectiveDate().isAfter(period.getEndDate())) {
            throw new IllegalArgumentException(
                    "Cancellation effective date must be within the active policy period"
            );
        }

        // 4. Create the cancellation transaction.
        PolicyTransaction transaction = new PolicyTransaction();
        transaction.setTransactionNumber("CAN-" + UUID.randomUUID());
        transaction.setPolicy(policy);
        transaction.setSourcePeriod(period);
        transaction.setResultingPeriod(period);
        transaction.setTransactionType("CANCELLATION");
        transaction.setStatus("PENDING");
        transaction.setEffectiveDate(request.getEffectiveDate());
        transaction.setTransactionDate(LocalDate.now());
        transaction.setReason(request.getReason());
        transaction.setCreatedBy("SYSTEM");

        transaction = policyTransactionRepository.save(transaction);

        // 5. Capture the BEFORE snapshot.
        int beforeVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, beforeVersion, "BEFORE");

        // 6. Cancel the active policy period.
        period.setStatus("CANCELLED");
        policyPeriodRepository.saveAndFlush(period);

        // 7. Capture the AFTER snapshot.
        int afterVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, afterVersion, "AFTER");

        // 8. Complete the cancellation transaction.
        transaction.setStatus("COMPLETED");
        transaction = policyTransactionRepository.save(transaction);

        return mapToResponse(transaction);
    }

    @Transactional
    public PolicyTransactionResponse processReinstatement(
            UUID policyId,
            ReinstatementRequest request
    ) {
        // 1. Verify that the policy exists.
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Policy not found: " + policyId
                ));

        // 2. Lock the cancelled policy period.
        PolicyPeriod period = policyPeriodRepository
                .findByPolicyIdAndStatusForUpdate(policyId, "CANCELLED")
                .orElseThrow(() -> new IllegalStateException(
                        "No cancelled policy period found for policy: " + policyId
                ));

        // 3. Ensure that no other active period exists.
        boolean activePeriodExists = policyPeriodRepository
                .findByPolicyIdAndStatus(policyId, "ACTIVE")
                .isPresent();

        if (activePeriodExists) {
            throw new IllegalStateException(
                    "Cannot reinstate because an active policy period already exists"
            );
        }

        // 4. Validate the reinstatement effective date.
        if (request.getEffectiveDate().isBefore(period.getStartDate())
                || request.getEffectiveDate().isAfter(period.getEndDate())) {
            throw new IllegalArgumentException(
                    "Reinstatement effective date must be within the original policy period"
            );
        }

        // 5. Create the reinstatement transaction.
        PolicyTransaction transaction = new PolicyTransaction();
        transaction.setTransactionNumber("REI-" + UUID.randomUUID());
        transaction.setPolicy(policy);
        transaction.setSourcePeriod(period);
        transaction.setResultingPeriod(period);
        transaction.setTransactionType("REINSTATEMENT");
        transaction.setStatus("PENDING");
        transaction.setEffectiveDate(request.getEffectiveDate());
        transaction.setTransactionDate(LocalDate.now());
        transaction.setReason(request.getReason());
        transaction.setCreatedBy("SYSTEM");

        transaction = policyTransactionRepository.save(transaction);

        // 6. Capture the BEFORE snapshot.
        int beforeVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, beforeVersion, "BEFORE");

        // 7. Reactivate the original policy period.
        period.setStatus("ACTIVE");
        policyPeriodRepository.saveAndFlush(period);

        // 8. Capture the AFTER snapshot.
        int afterVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, afterVersion, "AFTER");

        // 9. Complete the reinstatement transaction.
        transaction.setStatus("COMPLETED");
        transaction = policyTransactionRepository.save(transaction);

        return mapToResponse(transaction);
    }

    @Transactional
    public PolicyTransactionResponse processOos(
            UUID policyId,
            OosRequest request
    ) {
        // 1. Verify that the policy exists.
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Policy not found: " + policyId
                ));

        // 2. Lock the active policy period.
        PolicyPeriod period = policyPeriodRepository
                .findByPolicyIdAndStatusForUpdate(policyId, "ACTIVE")
                .orElseThrow(() -> new IllegalStateException(
                        "No active policy period found for policy: " + policyId
                ));

        // 3. Validate the OOS effective date.
        if (request.getEffectiveDate().isBefore(period.getStartDate())
                || request.getEffectiveDate().isAfter(period.getEndDate())) {
            throw new IllegalArgumentException(
                    "OOS effective date must be within the active policy period"
            );
        }

        // 4. Detect conflicts with later completed transactions.
        boolean conflictExists =
                policyTransactionRepository
                        .existsBySourcePeriodIdAndStatusAndEffectiveDateGreaterThan(
                                period.getId(),
                                "COMPLETED",
                                request.getEffectiveDate()
                        );

        if (conflictExists) {
            throw new IllegalStateException(
                    "OOS transaction cannot be processed because a "
                            + "later-dated completed transaction already exists"
            );
        }

        // 5. Create the OOS transaction.
        PolicyTransaction transaction = new PolicyTransaction();
        transaction.setTransactionNumber("OOS-" + UUID.randomUUID());
        transaction.setPolicy(policy);
        transaction.setSourcePeriod(period);
        transaction.setResultingPeriod(period);
        transaction.setTransactionType("OOS");
        transaction.setStatus("PENDING");
        transaction.setEffectiveDate(request.getEffectiveDate());
        transaction.setTransactionDate(LocalDate.now());
        transaction.setReason(request.getReason());
        transaction.setCreatedBy("SYSTEM");

        transaction = policyTransactionRepository.save(transaction);

        // 6. Capture the BEFORE snapshot.
        int beforeVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, beforeVersion, "BEFORE");

        // 7. Apply the requested changes.
        if (request.getRevisedPremium() != null) {
            period.setPremium(request.getRevisedPremium());
        }

        if (request.getRevisedCoverageAmount() != null) {
            period.setCoverageAmount(request.getRevisedCoverageAmount());
        }

        policyPeriodRepository.save(period);

        // 8. Capture the AFTER snapshot.
        int afterVersion = getNextVersionNumber(period);
        saveSnapshot(period, transaction, afterVersion, "AFTER");

        // 9. Complete the OOS transaction.
        transaction.setStatus("COMPLETED");
        transaction = policyTransactionRepository.save(transaction);

        return mapToResponse(transaction);
    }

    private int getNextVersionNumber(PolicyPeriod period) {

        return policyVersionRepository
                .findTopByPolicyPeriodIdOrderByVersionNumberDesc(period.getId())
                .map(version -> version.getVersionNumber() + 1)
                .orElseThrow(() -> new IllegalStateException(
                        "No initial policy version found for policy period: "
                                + period.getId()
                ));
    }

    private void saveSnapshot(
            PolicyPeriod period,
            PolicyTransaction transaction,
            int versionNumber,
            String snapshotType
    ) {
        Map<String, Object> snapshot = new LinkedHashMap<>();

        snapshot.put("policyId", period.getPolicy().getId().toString());
        snapshot.put("policyNumber", period.getPolicy().getPolicyNumber());
        snapshot.put("termNumber", period.getTermNumber());
        snapshot.put("startDate", period.getStartDate().toString());
        snapshot.put("endDate", period.getEndDate().toString());
        snapshot.put("premium", period.getPremium());
        snapshot.put("coverageAmount", period.getCoverageAmount());
        snapshot.put("status", period.getStatus());
        snapshot.put("issuedAt", period.getIssuedAt().toString());

        PolicyVersion version = new PolicyVersion();
        version.setPolicyPeriod(period);
        version.setTransaction(transaction);
        version.setVersionNumber(versionNumber);
        version.setSnapshotType(snapshotType);
        version.setPolicySnapshot(snapshot);

        policyVersionRepository.saveAndFlush(version);
    }

    private PolicyTransactionResponse mapToResponse(
            PolicyTransaction transaction
    ) {
        PolicyTransactionResponse response =
                new PolicyTransactionResponse();

        response.setId(transaction.getId());
        response.setTransactionNumber(transaction.getTransactionNumber());
        response.setPolicyId(transaction.getPolicy().getId());
        response.setTransactionType(transaction.getTransactionType());
        response.setStatus(transaction.getStatus());
        response.setEffectiveDate(transaction.getEffectiveDate());
        response.setTransactionDate(transaction.getTransactionDate());
        response.setReason(transaction.getReason());
        response.setSourcePeriodId(transaction.getSourcePeriod().getId());

        response.setResultingPeriodId(
                transaction.getResultingPeriod() != null
                        ? transaction.getResultingPeriod().getId()
                        : null
        );

        response.setCreatedAt(transaction.getCreatedAt());

        return response;
    }
}