package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.HeartBeatDetails;
import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.heartbeat.HeartBeatInfo;
import com.ina.gtms.model.heartbeat.HeartBeatRequest;
import com.ina.gtms.model.heartbeat.HeartBeatResponse;
import com.ina.gtms.repository.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_BLOCKED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HeartBeatServiceTest {

    @Mock
    private HeartBeatDetailsRepository heartBeatDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    private ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Mock
    private SchedulePackageFilesRepository schedulePackageFilesRepository;

    @Mock
    private ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    @Mock
    private ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    private HeartBeatService heartBeatService;


    @Test
    void heartBeatStoresDetailsSuccessfully() {
        HeartBeatRequest request = new HeartBeatRequest();
        HeartBeatInfo heartBeatInfo = new HeartBeatInfo();
        heartBeatInfo.setSerialNumber("12345");
        request.setHeartBeatInfo(heartBeatInfo);
        request.setApiInContext(getApiInContext());
        prepareMockJwt();
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setStatus(StatusType.ACTIVE);
        ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
        scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
        scheduledParameterDetails.setValidFrom("2025-03-01-00-00");
        scheduledParameterDetails.setValidUpTo("2100-03-01-00-00");
        scheduledParameterDetails.setIsDeleted(false);
        ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
        scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.ACTIVE);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(deviceDetails);
        when(scheduledParameterDetailsRepository.findBySerialNumber("12345"))
                .thenReturn(Optional.of(Collections.singletonList(scheduledParameterDetails)));
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(scheduleConfigFiles)));
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(getSchedulePackageFiles())));
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(getScheduleRkiKeys())));
        when(scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(getScheduleDeviceActions())));
        when(heartBeatDetailsRepository.save(ArgumentMatchers.any(HeartBeatDetails.class)))
                .thenReturn(new HeartBeatDetails());
        HeartBeatResponse response = heartBeatService.heartBeat(request);
        Assertions.assertNotNull(response);
        verify(heartBeatDetailsRepository).save(ArgumentMatchers.any(HeartBeatDetails.class));
    }

    @Test
    void heartBeatThrowsExceptionForInvalidDevice() {
        HeartBeatRequest request = new HeartBeatRequest();
        HeartBeatInfo heartBeatInfo = new HeartBeatInfo();
        heartBeatInfo.setSerialNumber("12345");
        request.setHeartBeatInfo(heartBeatInfo);
        request.setApiInContext(getApiInContext());

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(null);

        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> heartBeatService.heartBeat(request)
        );
        Assertions.assertEquals("TMS-5013", exception.getCode(), INVALID_DEVICE);
    }

    @Test
    void heartBeatThrowsExceptionForBlockedDevice() {
        HeartBeatRequest request = new HeartBeatRequest();
        HeartBeatInfo heartBeatInfo = new HeartBeatInfo();
        heartBeatInfo.setSerialNumber("12345");
        request.setHeartBeatInfo(heartBeatInfo);
        request.setApiInContext(getApiInContext());
        prepareMockJwt();

        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setStatus(StatusType.BLOCK);

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(deviceDetails);

        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> heartBeatService.heartBeat(request)
        );
        Assertions.assertEquals("TMS-5062", exception.getCode(), DEVICE_BLOCKED);
    }

    @Test
    void heartBeatHandlesNoActiveScheduledParameters() {
        HeartBeatRequest request = new HeartBeatRequest();
        HeartBeatInfo heartBeatInfo = new HeartBeatInfo();
        heartBeatInfo.setSerialNumber("12345");
        request.setHeartBeatInfo(heartBeatInfo);
        request.setApiInContext(getApiInContext());
        prepareMockJwt();
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setStatus(StatusType.INACTIVE);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(deviceDetails);
        when(scheduledParameterDetailsRepository.findBySerialNumber("12345"))
                .thenReturn(Optional.of(Collections.emptyList()));
        ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
        scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.ACTIVE);
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(scheduleConfigFiles)));
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(getSchedulePackageFiles())));
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.singletonList(getScheduleRkiKeys())));
        when(scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(Collections.emptyList()));
        when(heartBeatDetailsRepository.save(ArgumentMatchers.any(HeartBeatDetails.class)))
                .thenReturn(new HeartBeatDetails());
        HeartBeatResponse response = heartBeatService.heartBeat(request);
        Assertions.assertNotNull(response);
    }

    @Test
    void testMerchantInactiveActiveSchedulesAndEmptyFallbacks() {
        lenient().when(messages.get(any())).thenReturn("msg");
        prepareMockJwt();
        HeartBeatRequest request = new HeartBeatRequest();
        HeartBeatInfo info = new HeartBeatInfo();
        info.setSerialNumber("12345");
        request.setHeartBeatInfo(info);
        request.setApiInContext(getApiInContext());

        java.util.UUID mid = java.util.UUID.randomUUID();
        DeviceDetails dev = new DeviceDetails();
        dev.setStatus(StatusType.ACTIVE);
        dev.setMerchantId(mid);
        com.ina.gtms.entity.MerchantDetails inactM = getMerchantDetails();
        inactM.setStatus(StatusType.INACTIVE);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(dev);
        when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(inactM));

        CommonValidationException inactEx = Assertions.assertThrows(CommonValidationException.class,
                () -> heartBeatService.heartBeat(request));
        Assertions.assertEquals(com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_INACTIVE, inactEx.getCode());

        // Active merchant + all 5 active valid schedules + deleted param branch
        com.ina.gtms.entity.MerchantDetails actM = getMerchantDetails();
        actM.setStatus(StatusType.ACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(actM));

        ScheduledParameterDetails delParam = new ScheduledParameterDetails();
        delParam.setIsDeleted(true);
        delParam.setStatus(ScheduleStatus.ACTIVE);
        when(scheduledParameterDetailsRepository.findBySerialNumber("12345")).thenReturn(Optional.of(List.of(delParam)));

        ScheduleConfigFiles cfg = getScheduleConfigFiles();
        cfg.setStatus(ScheduleConfigFilesStatus.ACTIVE);
        cfg.setValidFrom("2025-03-01-00-00");
        cfg.setValidUpTo("2100-03-01-00-00");
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.of(List.of(cfg)));

        com.ina.gtms.entity.SchedulePackageFiles pkg = getSchedulePackageFiles();
        pkg.setStatus(com.ina.gtms.enums.SchedulePackageFilesStatus.ACTIVE);
        pkg.setValidFrom("2025-03-01-00-00");
        pkg.setValidUpTo("2100-03-01-00-00");
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.of(List.of(pkg)));

        com.ina.gtms.entity.ScheduleRkiKeys rki = getScheduleRkiKeys();
        rki.setStatus(ScheduleStatus.ACTIVE);
        rki.setValidFrom("2025-03-01-00-00");
        rki.setValidUpTo("2100-03-01-00-00");
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.of(List.of(rki)));

        com.ina.gtms.entity.ScheduleDeviceActions act = getScheduleDeviceActions();
        act.setStatus(ScheduleStatus.ACTIVE);
        act.setValidFrom("2025-03-01-00-00");
        act.setValidUpTo("2100-03-01-00-00");
        when(scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.of(List.of(act)));
        when(heartBeatDetailsRepository.save(ArgumentMatchers.any(HeartBeatDetails.class))).thenReturn(new HeartBeatDetails());

        Assertions.assertNotNull(heartBeatService.heartBeat(request));

        // Empty schedules fallback (INACTIVE defaults for config/package/rki)
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.empty());
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.empty());
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted("12345", false)).thenReturn(Optional.empty());
        Assertions.assertNotNull(heartBeatService.heartBeat(request));
    }
}