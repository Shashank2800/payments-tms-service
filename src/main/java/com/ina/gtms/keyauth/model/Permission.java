package com.ina.gtms.keyauth.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Permission implements Serializable {

    @Serial
    private static final long serialVersionUID = 9194443031231169175L;

    @NotBlank(message = "Screen code cannot be null.")
    private String screenCode;

    @NotNull(message = "Actions cannot be null.")
    private Set<@NotNull(message = "Action cannot be null.")Action> actions = new HashSet<>();

}