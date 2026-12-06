package com.ina.gtms.keyauth.model;

import lombok.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRoleAndDeniedPermissions implements Serializable {

    private String roleName;

    @Builder.Default
    private List<Permission> deniedPermissions = new ArrayList<>();

    private Boolean isAnyPermissionDenied;
}
