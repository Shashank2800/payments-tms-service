package com.ina.gtms.repository;

import com.ina.gtms.entity.ScheduleDeviceActions;
import com.ina.gtms.enums.ScheduleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScheduleDeviceActionsRepository extends JpaRepository<ScheduleDeviceActions, UUID> {

    Page<ScheduleDeviceActions> findAllByIsDeletedFalse(Pageable pageable);
    Page<ScheduleDeviceActions> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId, Pageable pageable);
    Page<ScheduleDeviceActions> findAllByStoreIdAndIsDeletedFalse(UUID storeId, Pageable pageable);
    List<ScheduleDeviceActions> findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(UUID merchantId, UUID storeId, Collection<String> serialNumbers);
    Optional<List<ScheduleDeviceActions>> findAllByMerchantIdAndSerialNumber(UUID merchantId, String serialNumber);
    Optional<List<ScheduleDeviceActions>> findBySerialNumberAndIsDeleted(String serialNumber, Boolean isDeleted);
    Optional<List<ScheduleDeviceActions>> findByMerchantId(UUID merchantId);
    Optional<List<ScheduleDeviceActions>> findByStoreId(UUID storeId);
    Optional<List<ScheduleDeviceActions>> findBySerialNumber(String serialNumber);
    Optional<ScheduleDeviceActions> findByIdAndIsDeletedFalse(UUID id);
    @Query("FROM ScheduleDeviceActions s WHERE s.status = :scheduleStatus")
    Optional<List<ScheduleDeviceActions>> findByStatus(ScheduleStatus scheduleStatus);

}
