package com.ina.gtms.repository;

import com.ina.gtms.entity.StoreDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StoreDetailsRepository extends JpaRepository<StoreDetails, UUID> {
    Boolean existsByMerchantIdAndNameAndIsDeleted(UUID merchantId, String name, Boolean isDeleted);
    Optional<StoreDetails> findByMerchantIdAndNameAndIsDeleted(UUID merchantId, String name, Boolean isDeleted);
    Optional<StoreDetails> findByIdAndIsDeleted(UUID id, boolean isDeleted);
    List<StoreDetails> findAllByIsDeletedFalse();
    List<StoreDetails> findAllByMerchantIdInAndIsDeletedFalse(Collection<UUID> merchantIds);
    List<StoreDetails> findAllByMerchantIdAndIsDeletedFalse(UUID merchantId);
    Optional<List<StoreDetails>> findByMerchantId(UUID id);
    Long countByIsDeletedFalse();
    Long countByMerchantIdAndIsDeletedFalse(UUID merchantId);
}
