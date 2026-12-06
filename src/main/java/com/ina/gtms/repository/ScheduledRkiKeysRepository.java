package com.ina.gtms.repository;

import com.ina.gtms.entity.ScheduleRkiKeys;
import com.ina.gtms.enums.ScheduleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScheduledRkiKeysRepository extends JpaRepository<ScheduleRkiKeys, UUID> {

    Optional<List<ScheduleRkiKeys>> findAllByMerchantIdAndSerialNumber(UUID merchantId, String serialNumber);
    Optional<List<ScheduleRkiKeys>> findBySerialNumberAndIsDeleted(String serialNumber, Boolean isDeleted);
    Optional<List<ScheduleRkiKeys>> findByMerchantId(UUID merchantId);
    boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    Optional<List<ScheduleRkiKeys>> findByStoreId(UUID storeId);
    Optional<List<ScheduleRkiKeys>> findBySerialNumber(String serialNumber);
    Optional<ScheduleRkiKeys> findByIdAndIsDeletedFalse(UUID id);
    @Query("FROM ScheduleRkiKeys s WHERE s.status = :scheduleStatus")
    Optional<List<ScheduleRkiKeys>> findByStatus(ScheduleStatus scheduleStatus);

    Page<ScheduleRkiKeys> findAllByStoreIdAndIsDeletedFalse(UUID storeId, Pageable pageable);
    Page<ScheduleRkiKeys> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId, Pageable pageable);
    Page<ScheduleRkiKeys> findAllByIsDeletedFalse(Pageable pageable);
}
