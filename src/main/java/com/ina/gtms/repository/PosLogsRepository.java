package com.ina.gtms.repository;

import com.ina.gtms.entity.PosLogs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PosLogsRepository extends JpaRepository<PosLogs, UUID> {
    Optional<List<PosLogs>> findBySerialNumberAndIsDeleted(String serialNumber, boolean isDeleted);
}
