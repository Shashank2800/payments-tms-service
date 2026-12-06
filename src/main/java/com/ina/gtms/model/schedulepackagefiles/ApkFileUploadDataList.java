package com.ina.gtms.model.schedulepackagefiles;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ApkFileUploadDataList implements Serializable {

    @Serial
    private static final long serialVersionUID = 9149143131291169175L;

    private String fileName;

    private String installationType;

}

