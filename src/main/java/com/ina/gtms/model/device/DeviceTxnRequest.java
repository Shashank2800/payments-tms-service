package com.ina.gtms.model.device;

import com.ina.common.model.ApiInContext;
import com.ina.common.model.DeviceMetadata;
import lombok.Data;
import lombok.ToString;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class DeviceTxnRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 9102143031231169175L;

    private DeviceMetadata deviceMetadata;

    private ApiInContext apiInContext;

    private String mId;

    private String tId;

    private String serialId;

    private String storeId;

    private String status;

    private String enteredBy;

    private String entryDate;

    private String updatedBy;

    private String updatedDate;
}
