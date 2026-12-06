package com.ina.gtms.repository;

import com.ina.gtms.entity.ConfigFiles;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConfigFilesRepository extends JpaRepository<ConfigFiles, UUID> {
    boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    List<ConfigFiles> findAllByIsDeletedFalse();
    Optional<ConfigFiles> findByIdAndIsDeletedFalse(UUID id);
    Optional<List<ConfigFiles>> findByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
}
