package com.ina.gtms.model.packagefiles;

import com.ina.common.model.Request;
import com.ina.gtms.model.schedulepackagefiles.FilesInfo;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.util.List;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PackageFilesIndividualDeleteRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9129146831231169175L;

    @NotNull(message = "Package files id list cannot be null or empty.")
    @UUID
    private String packageFilesId;

    @NotNull(message = "File info list cannot be null or empty.")
    private List<FilesInfo> filesInfoList;

}
