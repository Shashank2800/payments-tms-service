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
public class FilesData implements Serializable {

    @Serial
    private static final long serialVersionUID = 9149943181231169175L;

    private String fileId;

    private String fileName;

    private String sha256;

    private String fileUrl;

    private String extensionType;

    private Double fileSizeInMB;

}
