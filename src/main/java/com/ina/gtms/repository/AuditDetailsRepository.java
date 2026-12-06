package com.ina.gtms.repository;

import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AuditDetailsRepository extends JpaRepository<AuditDetails, UUID> {
    Optional<List<AuditDetails>> findByAuditGivenIdAndEventSubType(UUID auditGivenId, EventSubType eventSubType);
    Optional<List<AuditDetails>> findByAuditGivenId(UUID auditGivenId);
    Optional<List<AuditDetails>> findByEventType(EventType eventType);
}
