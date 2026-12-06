package com.ina.gtms.repository;

import com.ina.gtms.entity.DeviceDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeviceDetailsRepository extends JpaRepository<DeviceDetails, UUID> {

    boolean existsBySerialNumberAndIsDeleted(String sno, boolean isDeleted);
    boolean existsByTerminalIdAndIsDeleted(String terminalId, boolean isDeleted);
    DeviceDetails findBySerialNumberAndIsDeleted(String sno, boolean isDeleted);
    List<DeviceDetails> findAllBySerialNumberInAndIsDeleted(Collection<String> serialNumbers, boolean isDeleted);
    Optional<DeviceDetails> findByIdAndIsDeleted(UUID deviceId, boolean isDeleted);
    List<DeviceDetails> findAllByIsDeletedFalse();
    Optional<List<DeviceDetails>> findAllByMerchantId(UUID merchantId);
    Optional<List<DeviceDetails>> findAllByStoreId(UUID storeId);
    List<DeviceDetails> findByModelId(UUID modelId);
    Long countByIsDeletedFalse();
    Long countByMerchantIdAndIsDeletedFalse(UUID merchantId);

    @Query("FROM DeviceDetails d WHERE d.createdTs BETWEEN :validFrom AND :validUpTo ORDER BY d.createdTs DESC")
    Optional<List<DeviceDetails>> getNewlyActivatedDevices(Timestamp validFrom, Timestamp validUpTo);
}
