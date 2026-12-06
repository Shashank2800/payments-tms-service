package com.ina.gtms.utils;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommonOverview implements Serializable {

    @Serial
    private static final long serialVersionUID = 9104443231231169165L;

    private String name; // model name --> A99 --> merchant / store

    private Long count; // 1


}
