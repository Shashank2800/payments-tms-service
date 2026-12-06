package com.ina.gtms.repository;

import com.ina.gtms.entity.MaxDeviceCountRequestDetails;
import com.ina.gtms.enums.MaxDeviceCountRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MaxDeviceCountRequestRepository extends JpaRepository<MaxDeviceCountRequestDetails, UUID> {
    List<MaxDeviceCountRequestDetails> findAllByIsDeletedFalse();
    Optional<MaxDeviceCountRequestDetails> findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(UUID moduleId, MaxDeviceCountRequestStatus maxDeviceCountRequestStatus);
    Optional<MaxDeviceCountRequestDetails> findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(UUID id, MaxDeviceCountRequestStatus maxDeviceCountRequestStatus);
}
