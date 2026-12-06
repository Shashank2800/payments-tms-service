package com.ina.gtms.model.maxdevicecountrequest;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;

import java.io.Serial;
import java.io.Serializable;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkStoreIdsInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9129140031231187077L;

    @NotBlank(message = "Id cannot be null or empty.")
    @UUID
    private String id;

    @Min(value = 0, message = "Requested device max count must be 0 or a positive number.")
    @Max(value = 99999999, message = "Requested device max count cannot exceed 8 digits.")
    @NotBlank(message = "Requested device max count cannot be null or empty.")
    private String requestedDeviceMaxCount;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String failedReason;

}
