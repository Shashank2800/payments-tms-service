package com.ina.gtms.repository;

import com.ina.gtms.entity.PackageFiles;
import com.ina.gtms.model.schedulepackagefiles.FileType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PackageFilesRepository extends JpaRepository<PackageFiles, UUID> {
    boolean existsByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    List<PackageFiles> findAllByIsDeletedFalse();
    Optional<PackageFiles> findByIdAndIsDeletedFalse(UUID id);
    Optional<List<PackageFiles>> findByMerchantIdAndIsDeleted(UUID merchantId, boolean isDeleted);
    @Query("SELECT dev FROM PackageFiles dev WHERE dev.merchantId = :merchantId " +
            "AND dev.fileType = :fileType AND dev.isDeleted = :isDeleted")
    Optional<PackageFiles> findByMerchantIdAndFileTypeAndIsDeleted(UUID merchantId, FileType fileType, boolean isDeleted);
}
