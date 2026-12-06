package com.ina.gtms.service;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduleDeviceActions;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduleDeviceActionsRepository;
import com.ina.gtms.service.scheduler.DeviceActionsScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeviceActionsSchedulerTest {

    @Mock
    private ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @InjectMocks
    private DeviceActionsScheduler deviceActionsScheduler;

    @Test
    void configureTasksTest() {
        ReflectionTestUtils.setField(deviceActionsScheduler, "cronExpression", "* */2 * * * *");
        ScheduledTaskRegistrar taskRegistrar = mock(ScheduledTaskRegistrar.class);
        deviceActionsScheduler.configureTasks(taskRegistrar);

        verify(taskRegistrar, times(2)).addCronTask(any(), anyString());
    }

    @Test
    void testCheckAndUpdateScheduleDeviceActionsStatusFromCreatedToActiveWithFcm() {
        List<ScheduleDeviceActions> scheduleDeviceActionsList = getScheduleDeviceActionsList();
        when(scheduleDeviceActionsRepository.findByStatus(ScheduleStatus.CREATED))
                .thenReturn(Optional.of(scheduleDeviceActionsList));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setFcmAccessToken("test-fcm-token");
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);

        deviceActionsScheduler.checkAndUpdateScheduleDeviceActionsStatusFromCreatedToActive();

        verify(scheduleDeviceActionsRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleDeviceActionsStatusFromCreatedToActiveWithoutFcm() {
        List<ScheduleDeviceActions> scheduleDeviceActionsList = getScheduleDeviceActionsList();
        when(scheduleDeviceActionsRepository.findByStatus(ScheduleStatus.CREATED))
                .thenReturn(Optional.of(scheduleDeviceActionsList));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setFcmAccessToken(null);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);

        deviceActionsScheduler.checkAndUpdateScheduleDeviceActionsStatusFromCreatedToActive();

        verify(scheduleDeviceActionsRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleDeviceActionsStatusFromCreatedToActiveEmptyList() {
        when(scheduleDeviceActionsRepository.findByStatus(ScheduleStatus.CREATED))
                .thenReturn(Optional.of(Collections.emptyList()));

        deviceActionsScheduler.checkAndUpdateScheduleDeviceActionsStatusFromCreatedToActive();

        verify(scheduleDeviceActionsRepository, never()).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleDeviceActionsStatusFromActiveToCanceled() {
        List<ScheduleDeviceActions> scheduleDeviceActionsList = getScheduleDeviceActionsList();
        when(scheduleDeviceActionsRepository.findByStatus(ScheduleStatus.ACTIVE))
                .thenReturn(Optional.of(scheduleDeviceActionsList));

        deviceActionsScheduler.checkAndUpdateScheduleDeviceActionsStatusFromActiveToCanceled();

        verify(scheduleDeviceActionsRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleDeviceActionsStatusFromActiveToCanceledEmptyList() {
        when(scheduleDeviceActionsRepository.findByStatus(ScheduleStatus.ACTIVE))
                .thenReturn(Optional.of(Collections.emptyList()));

        deviceActionsScheduler.checkAndUpdateScheduleDeviceActionsStatusFromActiveToCanceled();

        verify(scheduleDeviceActionsRepository, never()).saveAll(anyList());
    }

}
