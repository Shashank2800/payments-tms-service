package com.ina.gtms.repository;

import com.ina.gtms.entity.HeartBeatDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HeartBeatDetailsRepository extends JpaRepository<HeartBeatDetails, UUID> {

    @Query("FROM HeartBeatDetails h WHERE h.serialNumber = :serialNumber ORDER BY h.createdTs DESC")
    Page<HeartBeatDetails> findRecentHeartBeatBySerialNumber(String serialNumber, Pageable pageable);

    @Query("FROM HeartBeatDetails h WHERE h.serialNumber = :serialNumber ORDER BY h.createdTs DESC")
    Optional<List<HeartBeatDetails>> findRecentHeartBeatBySerialNumber(String serialNumber);

    @Query("FROM HeartBeatDetails h WHERE h.serialNumber = :serialNumber AND h.createdTs BETWEEN :validFrom AND :validUpTo ORDER BY h.createdTs DESC")
    Optional<List<HeartBeatDetails>> findInBetweenHeartBeatRecordsBySerialNumber(String serialNumber, Timestamp validFrom, Timestamp validUpTo);

    @Query("FROM HeartBeatDetails h WHERE h.createdTs BETWEEN :validFrom AND :validUpTo ORDER BY h.createdTs DESC")
    Optional<List<HeartBeatDetails>> findInBetweenHeartBeatRecords(Timestamp validFrom, Timestamp validUpTo);
}
