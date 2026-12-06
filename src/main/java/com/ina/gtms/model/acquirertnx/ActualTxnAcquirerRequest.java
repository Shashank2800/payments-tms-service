package com.ina.gtms.model.acquirertnx;

import com.ina.common.model.ApiInContext;
import com.ina.common.model.DeviceMetadata;
import lombok.Data;
import lombok.Builder;
import lombok.ToString;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ActualTxnAcquirerRequest {

    private ApiInContext apiInContext;

    private DeviceMetadata deviceMetadata;

    private String ppName;

    private String ppBaseUrl;

    private int ppId;

    private String ppMwRequesterId;

    private String serviceDataProtocol;

    private String serviceAuthType;

    private Boolean serviceAuthEnabled;

    private String connectivityType;

    private int pinTransRequired;

    private int dataEncRequired;

    private int macCheckRequired;

    private String address;

    private String city;

    private String state;

    private String country;

    private String pinCode;

    private String status;

    private String enteredBy;

    private String entryDate;

    private String updatedBy;

    private String updatedDate;
}
