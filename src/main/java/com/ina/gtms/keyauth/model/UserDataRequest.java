package com.ina.gtms.keyauth.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserDataRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 7620879424206671423L;

    private String userId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private boolean otp;
    private String rowNo;
    private String userType;
    private String mid;
    private String failedReason;
}

