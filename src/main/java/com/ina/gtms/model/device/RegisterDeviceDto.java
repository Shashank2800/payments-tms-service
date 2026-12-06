package com.ina.gtms.model.device;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.sql.Timestamp;

@Setter
@Getter
@Builder
public class RegisterDeviceDto implements Serializable {

    private Timestamp deviceRegisteredOn;

}
