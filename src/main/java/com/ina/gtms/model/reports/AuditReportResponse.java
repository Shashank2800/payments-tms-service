package com.ina.gtms.model.reports;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class AuditReportResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 9149143031231187075L;

    private String auditMessage;

    private String timestamp;
}
