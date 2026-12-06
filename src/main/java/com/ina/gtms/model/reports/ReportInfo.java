package com.ina.gtms.model.reports;

import jakarta.persistence.MappedSuperclass;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.io.Serializable;

@Data
@Builder
@Validated
@NoArgsConstructor
@AllArgsConstructor
@MappedSuperclass
public class ReportInfo  implements Serializable {

    @Serial
    private static final long serialVersionUID = 9109143835231187075L;

    private String sortBy;

    private String validFrom;

    private String validUpTo;

    private String serialNumber;
}
