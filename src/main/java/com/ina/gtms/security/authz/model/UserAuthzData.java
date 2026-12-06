package com.ina.gtms.security.authz.model;

import lombok.*;

import java.io.Serializable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAuthzData implements Serializable {

    private static final long serialVersionUID = 1L;

    private String userId;
    private String userName;
    private boolean active;

    @Builder.Default
    private boolean registeredInRoleMapping = true;

    @Builder.Default
    private List<String> roles = List.of();

    @Builder.Default
    private Set<String> permissions = new HashSet<>();

    private Long authzVersion;
}

