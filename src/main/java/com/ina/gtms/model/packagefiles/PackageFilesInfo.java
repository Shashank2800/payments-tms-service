package com.ina.gtms.model.packagefiles;

import com.ina.gtms.model.schedulepackagefiles.FileType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.core.annotation.Order;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PackageFilesInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9194443031231169175L;

    @Order(1)
    @NotBlank(message = "Merchant id cannot be null or empty.")
    @UUID
    private String merchantId;

    @Order(2)
    @Enumerated(EnumType.STRING)
    @NotNull(message = "File type cannot be null or empty.")
    private FileType fileType;

}
