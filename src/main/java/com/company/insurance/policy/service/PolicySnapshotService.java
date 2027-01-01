package com.company.insurance.policy.service;

import com.company.insurance.policy.entity.PolicyPeriod;
import com.company.insurance.policy.entity.PolicyTransaction;
import com.company.insurance.policy.entity.PolicyVersion;
import com.company.insurance.policy.repository.PolicyVersionRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class PolicySnapshotService {

    private final PolicyVersionRepository policyVersionRepository;

    public PolicySnapshotService(
            PolicyVersionRepository policyVersionRepository
    ) {
        this.policyVersionRepository = policyVersionRepository;
    }

    public void saveSnapshot(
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
}