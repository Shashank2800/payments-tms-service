package com.ina.gtms.model.bulkupdates.bulktxnacquirer;

import com.ina.gtms.model.acquirertnx.AcquirerTnXInfo;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.experimental.SuperBuilder;
import org.springframework.validation.annotation.Validated;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Validated
public class BulkTxnAcquirerInfo extends AcquirerTnXInfo {

    @Transient
    @Min(value = 0, message = "Row number must be a positive integer only.")
    @NotBlank(message = "Row number cannot be null or empty.")
    private String rowNo;

    private String failedReason;

}
