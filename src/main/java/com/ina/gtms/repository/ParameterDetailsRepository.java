package com.ina.gtms.repository;

import com.ina.gtms.entity.ParameterDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ParameterDetailsRepository extends JpaRepository<ParameterDetails, UUID> {
    Boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    Optional<List<ParameterDetails>> findAllByIsDeletedFalse();
    Optional<ParameterDetails> findByIdAndIsDeletedFalse(UUID id);
    Optional<List<ParameterDetails>> findByMerchantId(UUID merchantId);
}
