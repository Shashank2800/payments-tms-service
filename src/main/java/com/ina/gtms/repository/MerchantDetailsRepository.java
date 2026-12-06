package com.ina.gtms.repository;

import com.ina.gtms.entity.MerchantDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MerchantDetailsRepository extends JpaRepository<MerchantDetails, UUID> {
   boolean existsByNameAndIsDeleted(String name, boolean isDeleted);
   boolean existsByMerchantGivenIdAndIsDeleted(String merchantGivenId, boolean isDeleted);
   Optional<MerchantDetails> findByIdAndIsDeleted(UUID id, boolean isDeleted);
   List<MerchantDetails> findAllByIsDeletedFalse();
   Page<MerchantDetails> findAllByIsDeletedFalse(Pageable pageable);
   Long countByIsDeletedFalse();
   Optional<MerchantDetails> findByNameAndIsDeleted(String name, boolean isDeleted);
}
