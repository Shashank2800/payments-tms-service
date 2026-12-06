package com.ina.gtms.keyauth.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class Credential implements Serializable {

    @Serial
    private static final long serialVersionUID = 7620879421306671483L;

    private String type;
    private String value;
    private boolean temporary;

}
