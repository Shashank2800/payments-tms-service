package com.ina.gtms.keyauth.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserData implements Serializable {

    @Serial
    private static final long serialVersionUID = 7820879421306671423L;

    private String username;
    private boolean enabled;
    private boolean emailVerified;
    private String email;
    private String firstName;
    private String lastName;
    private Map<String, String> attributes;
    private List<Credential> credentials;
    private List<String> requiredActions;
    private List<String> groups;
}
