package com.ina.gtms.model.schedule;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.validator.constraints.UUID;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class BulkIdsInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 9129140031231187077L;

    @NotBlank(message = "Id cannot be null or empty.")
    @UUID
    private String id;

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    private String failedReason;

}
