package com.ina.gtms.repository;

import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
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
public interface ScheduleConfigFilesRepository extends JpaRepository<ScheduleConfigFiles, UUID> {
    Page<ScheduleConfigFiles> findAllByIsDeletedFalse(Pageable pageable);
    Page<ScheduleConfigFiles> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId, Pageable pageable);
    Page<ScheduleConfigFiles> findAllByStoreIdAndIsDeletedFalse(UUID storeId, Pageable pageable);
    List<ScheduleConfigFiles> findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(UUID merchantId, UUID storeId, Collection<String> serialNumbers);
    List<ScheduleConfigFiles> findAllByIsDeletedFalse();
    Optional<List<ScheduleConfigFiles>> findByMerchantIdAndSerialNumber(UUID merchantId, String serialNumber);
    boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    Optional<List<ScheduleConfigFiles>> findByStoreIdAndIsDeleted(UUID storeId, boolean isDeleted);
    Optional<List<ScheduleConfigFiles>> findBySerialNumberAndIsDeleted(String serialNumber, boolean isDeleted);
    Optional<ScheduleConfigFiles> findByIdAndIsDeletedFalse(UUID id);
    @Query("FROM ScheduleConfigFiles s WHERE s.status = :scheduleConfigFilesStatus")
    Optional<List<ScheduleConfigFiles>> findByStatus(ScheduleConfigFilesStatus scheduleConfigFilesStatus);
}
