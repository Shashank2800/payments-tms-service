package com.ina.gtms.service;

import com.ina.gtms.entity.ScheduleRkiKeys;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledRkiKeysRepository;
import com.ina.gtms.service.scheduler.RkiScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RkiSchedulerTest {

    @Mock
    private ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @InjectMocks
    private RkiScheduler rkiScheduler;

    @Test
    void configureTasksTest() {
        ReflectionTestUtils.setField(rkiScheduler,"cronExpression","* */2 * * * *");
        ScheduledTaskRegistrar taskRegistrar = mock(ScheduledTaskRegistrar.class);
        rkiScheduler.configureTasks(taskRegistrar);

        verify(taskRegistrar,times(2)).addCronTask(any(),anyString());
    }

    @Test
    void testCheckAndUpdateScheduleParameterCancelStatusJob() {
        List<ScheduleRkiKeys> scheduleRkiKeysList = getScheduleRkiKeysList();
        when(scheduledRkiKeysRepository.findByStatus(ScheduleStatus.ACTIVE)).thenReturn(Optional.of(scheduleRkiKeysList));
        rkiScheduler.checkAndUpdateScheduleRkiStatusFromActiveToCanceled();

        verify(scheduledRkiKeysRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleParameterActiveStatusJob() {
        List<ScheduleRkiKeys> scheduleRkiKeysList = getScheduleRkiKeysList();
        when(scheduledRkiKeysRepository.findByStatus(ScheduleStatus.CREATED)).thenReturn(Optional.of(scheduleRkiKeysList));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        rkiScheduler.checkAndUpdateScheduleRkiStatusFromCreatedToActive();

        verify(scheduledRkiKeysRepository).saveAll(anyList());
    }

    @Test
    void testSchedulerDeletedAndNullFcmBranches() {
        ScheduleRkiKeys del = new ScheduleRkiKeys();
        del.setIsDeleted(true);
        when(scheduledRkiKeysRepository.findByStatus(ScheduleStatus.ACTIVE)).thenReturn(Optional.of(List.of(del)));
        rkiScheduler.checkAndUpdateScheduleRkiStatusFromActiveToCanceled();

        ScheduleRkiKeys created = getScheduleRkiKeysList().get(1);
        created.setIsDeleted(false);
        com.ina.gtms.entity.DeviceDetails noFcm = getDeviceDetails();
        noFcm.setFcmAccessToken(null);
        when(scheduledRkiKeysRepository.findByStatus(ScheduleStatus.CREATED)).thenReturn(Optional.of(List.of(del, created)));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(noFcm);
        rkiScheduler.checkAndUpdateScheduleRkiStatusFromCreatedToActive();
        verify(scheduledRkiKeysRepository, times(1)).saveAll(anyList());
    }

}
