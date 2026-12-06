package com.ina.gtms.repository;

import com.ina.gtms.entity.RkiKeysActionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface RkiKeysActionStatusRepository extends JpaRepository<RkiKeysActionStatus, UUID> {
    List<RkiKeysActionStatus> findAllByIsDeletedFalse();
    Page<RkiKeysActionStatus> findAllByIsDeletedFalse(Pageable pageable);
    Page<RkiKeysActionStatus> findAllBySerialNumberInAndIsDeletedFalse(Collection<String> serialNumbers, Pageable pageable);
}
