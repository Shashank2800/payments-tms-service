package com.ina.gtms.model.heartbeat;

import com.ina.gtms.enums.RKIActionType;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.DeviceAction;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@Builder
public class ResponseData implements Serializable {

    @Serial
    private static final long serialVersionUID = -4355272585342679772L;

    private ScheduleStatus scheduleStatus;

    private ScheduleConfigFilesStatus scheduleConfigFilesStatus;

    private SchedulePackageFilesStatus schedulePackageFilesStatus;

    private RKIActionType scheduleRkiActionType;

    private DeviceAction scheduleDeviceAction;

}
