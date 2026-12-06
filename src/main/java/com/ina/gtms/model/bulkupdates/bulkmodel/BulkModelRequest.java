package com.ina.gtms.model.bulkupdates.bulkmodel;

import com.ina.common.model.Request;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@MappedSuperclass
@EqualsAndHashCode(callSuper = true)
public class BulkModelRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9209143031231187075L;

    @Valid
    @NotNull(message = "Model info list cannot be null or empty.")
    private List<BulkModelInfo> bulkModelInfoList;
}
