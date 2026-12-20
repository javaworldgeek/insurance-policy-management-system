package com.company.insurance.policy.repository;

import com.company.insurance.policy.entity.HealthRiskMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HealthRiskMemberRepository
        extends JpaRepository<HealthRiskMember, UUID> {

    List<HealthRiskMember> findByHealthRiskDetails_Id(UUID healthRiskDetailsId);
}