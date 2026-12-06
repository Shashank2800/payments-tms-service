package com.ina.gtms.repository;

import com.ina.gtms.entity.MaxRkiCountRequestDetails;
import com.ina.gtms.enums.MaxDeviceCountRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MaxRkiCountRequestRepository extends JpaRepository<MaxRkiCountRequestDetails, UUID> {
    List<MaxRkiCountRequestDetails> findAllByIsDeletedFalse();
    Optional<MaxRkiCountRequestDetails> findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(UUID moduleId, MaxDeviceCountRequestStatus maxRkiCountRequestStatus);
    Optional<MaxRkiCountRequestDetails> findByIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(UUID id, MaxDeviceCountRequestStatus maxRkiCountRequestStatus);
}

