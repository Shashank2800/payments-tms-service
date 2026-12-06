package com.ina.gtms.keyauth.repository;

import com.ina.gtms.keyauth.entity.UserRoleMapping;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRoleMappingRepository extends JpaRepository<UserRoleMapping, String> {

    Optional<UserRoleMapping> findByUserId(String userId);

    @Transactional
    void deleteByUserId(String userId);
}