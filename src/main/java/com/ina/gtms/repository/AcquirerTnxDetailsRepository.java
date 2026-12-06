package com.ina.gtms.repository;

import com.ina.gtms.entity.AcquirerTnxDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AcquirerTnxDetailsRepository extends JpaRepository<AcquirerTnxDetails, UUID> {
    boolean existsByPpNameAndPpIdAndStatus(String ppName, int ppId, String deletedStatus);
    boolean existsByPpNameAndStatus(String ppName, String status);
    boolean existsByPpIdAndStatus(int ppId, String status);
    Optional<AcquirerTnxDetails> findByIdAndStatus(UUID id , String isDeleted);
    Optional<AcquirerTnxDetails> findByPpNameAndStatus(String acquirerName, String isDeleted);
    Optional<List<AcquirerTnxDetails>> findAllByStatus(String status);
}
