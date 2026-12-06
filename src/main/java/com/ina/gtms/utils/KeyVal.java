package com.ina.gtms.utils;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KeyVal implements Serializable {

    @Serial
    private static final long serialVersionUID = 9104449331231169175L;

    private UUID id;
    private String name;
}
