package com.ina.gtms.security.authz.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InternalAuthzRequest {
    private String userId;
}

