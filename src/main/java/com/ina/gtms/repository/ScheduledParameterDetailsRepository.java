package com.ina.gtms.repository;

import com.ina.gtms.entity.ScheduledParameterDetails;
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
public interface ScheduledParameterDetailsRepository extends JpaRepository<ScheduledParameterDetails, UUID> {

    Page<ScheduledParameterDetails> findAllByIsDeletedFalse(Pageable pageable);
    Page<ScheduledParameterDetails> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId, Pageable pageable);
    Page<ScheduledParameterDetails> findAllByStoreIdAndIsDeletedFalse(UUID storeId, Pageable pageable);
    List<ScheduledParameterDetails> findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(UUID merchantId, UUID storeId, Collection<String> serialNumbers);
    Optional<List<ScheduledParameterDetails>> findAllByMerchantIdAndSerialNumber(UUID merchantId, String serialNumber);
    Optional<List<ScheduledParameterDetails>> findBySerialNumberAndIsDeleted(String serialNumber, Boolean isDeleted);
    Optional<List<ScheduledParameterDetails>> findByMerchantId(UUID merchantId);
    boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    Optional<List<ScheduledParameterDetails>> findByStoreId(UUID storeId);
    Optional<List<ScheduledParameterDetails>> findBySerialNumber(String serialNumber);
    Optional<ScheduledParameterDetails> findByIdAndIsDeletedFalse(UUID id);
    @Query("FROM ScheduledParameterDetails s WHERE s.status = :scheduleStatus")
    Optional<List<ScheduledParameterDetails>> findByStatus(ScheduleStatus scheduleStatus);
}
