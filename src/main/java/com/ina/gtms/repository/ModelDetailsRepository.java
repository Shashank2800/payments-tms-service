package com.ina.gtms.repository;

import com.ina.gtms.entity.ModelDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ModelDetailsRepository extends JpaRepository<ModelDetails, UUID> {

    Optional<ModelDetails> findByNameAndIsDeleted(String name, boolean isDeleted);
    boolean existsByNameAndIsDeleted(String name, boolean isDeleted);
    Optional<ModelDetails> findByIdAndIsDeleted(UUID id, boolean isDeleted);
    Optional<List<ModelDetails>> findAllByIsDeletedFalse();
    Long countByIsDeletedFalse();

    Optional<ModelDetails> findByIdAndIsDeletedFalse(UUID uuid);
}
