package com.ina.gtms.repository;

import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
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
public interface SchedulePackageFilesRepository extends JpaRepository<SchedulePackageFiles, UUID> {
    Page<SchedulePackageFiles> findAllByIsDeletedFalse(Pageable pageable);
    Page<SchedulePackageFiles> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId, Pageable pageable);
    Page<SchedulePackageFiles> findAllByStoreIdAndIsDeletedFalse(UUID storeId, Pageable pageable);
    List<SchedulePackageFiles> findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(UUID merchantId, UUID storeId, Collection<String> serialNumbers);
    List<SchedulePackageFiles> findAllByIsDeletedFalse();
    Optional<List<SchedulePackageFiles>> findByMerchantIdAndSerialNumber(UUID merchantId, String serialNumber);
    Optional<List<SchedulePackageFiles>> findByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    Optional<List<SchedulePackageFiles>> findByStoreIdAndIsDeleted(UUID storeId, boolean isDeleted);
    Optional<List<SchedulePackageFiles>> findBySerialNumberAndIsDeleted(String serialNumber, boolean isDeleted);
    Optional<SchedulePackageFiles> findByIdAndIsDeletedFalse(UUID id);
    @Query("FROM SchedulePackageFiles s WHERE s.status = :schedulePackageFilesStatus")
    Optional<List<SchedulePackageFiles>> findByStatus(SchedulePackageFilesStatus schedulePackageFilesStatus);
}
