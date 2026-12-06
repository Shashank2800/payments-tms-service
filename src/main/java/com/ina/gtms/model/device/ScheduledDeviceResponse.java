package com.ina.gtms.model.device;

import com.ina.common.model.CommonResponse;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class ScheduledDeviceResponse extends CommonResponse {

    @Serial
    private static final long serialVersionUID = 9104449811941094805L;

    private UUID scheduledParameterDetailsId;

    private UUID scheduleConfigFilesId;

    private List<UUID> schedulePackageFilesIdList;

    private UUID scheduleRkiKeysId;

}
