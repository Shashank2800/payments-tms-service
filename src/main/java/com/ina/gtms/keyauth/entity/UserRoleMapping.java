package com.ina.gtms.keyauth.entity;

import com.ina.gtms.keyauth.model.UserRoleAndDeniedPermissions;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "user_role_mapping", schema = "keyauth")
public class UserRoleMapping {

    @Id
    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "user_name", nullable = false)
    private String userName;

    @Builder.Default
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "user_role_and_denied_permissions_list", nullable = false, columnDefinition = "jsonb")
    private List<UserRoleAndDeniedPermissions> userRoleAndDeniedPermissionsList = new ArrayList<>();

    @Column(name = "created_ts", nullable = false)
    private Timestamp createdTs;

    @Column(name = "updated_ts", nullable = false)
    private Timestamp updatedTs;

    @Builder.Default
    @Column(name = "active", columnDefinition = "boolean default true")
    private Boolean active = true;

    @Builder.Default
    @Column(name = "authz_version", columnDefinition = "bigint default 1")
    private Long authzVersion = 1L;

    public boolean isActive() {
        return active == null || active;
    }

    public long getAuthzVersion() {
        return authzVersion != null ? authzVersion : 1L;
    }

}

