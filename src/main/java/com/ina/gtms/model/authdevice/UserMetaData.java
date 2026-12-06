package com.ina.gtms.model.authdevice;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.core.annotation.Order;
import org.springframework.validation.annotation.Validated;

import java.io.Serializable;

@Getter
@Setter
@Validated
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserMetaData implements Serializable {

    @Order(3)
    @NotBlank(message = "User id cannot be null or empty.")
    @JsonProperty("userId")
    private String userId;

    @NotBlank(message = "Password cannot be null or empty.")
    @JsonProperty("password")
    private String password;
}
