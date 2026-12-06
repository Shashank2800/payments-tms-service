package com.ina.gtms.bulkjob.model;

import com.ina.common.model.Request;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class GetBulkJobStatusRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9109143131231169975L;

    @NotBlank(message = "Job id cannot be null or empty.")
    @UUID
    private String jobId;

}
