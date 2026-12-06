package com.ina.gtms.model.bulkupdates;

import com.ina.common.model.Request;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class BulkDeleteRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9149143131031169175L;

    @Valid
    @NotNull(message = "Bulk ids info list cannot be null or empty.")
    private transient List<BulkIdsInfo> bulkIdsInfoList;

}
