package com.ina.gtms.model.bulkupdates.bulktxnacquirer;

import com.ina.common.model.Request;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@MappedSuperclass
@EqualsAndHashCode(callSuper = true)
public class BulkTxnAcquirerRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9209193031231187075L;

    @Valid
    @NotNull(message = "Bulk acquirer info cannot be null or empty.")
    private List<BulkTxnAcquirerInfo> bulkTxnAcquirerInfos;
}
