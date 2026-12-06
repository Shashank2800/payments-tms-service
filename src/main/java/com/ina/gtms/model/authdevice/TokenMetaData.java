package com.ina.gtms.model.authdevice;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TokenMetaData implements Serializable {
    private String accessToken;
    private String refreshToken;
    private String name;
    private String email;
    private String sub;
    private double accessTokenExpiresIn;
    private double refreshExpiresIn;
}
