package com.ina.gtms.service;

import com.ina.gtms.constants.GTMSCommonTestUtils;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.gtms.service.scheduler.ParameterScheduler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getDeviceDetails;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParameterSchedulerTest {

    @Mock
    private ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @InjectMocks
    private ParameterScheduler parameterScheduler;

    @Test
    void configureTasksTest() {
        ReflectionTestUtils.setField(parameterScheduler,"cronExpression","* */2 * * * *");
        ScheduledTaskRegistrar taskRegistrar = mock(ScheduledTaskRegistrar.class);
        parameterScheduler.configureTasks(taskRegistrar);

        verify(taskRegistrar,times(2)).addCronTask(any(),anyString());
    }

    @Test
    void testCheckAndUpdateScheduleParameterCancelStatusJob() {
        List<ScheduledParameterDetails> activeParams = GTMSCommonTestUtils.getScheduledParameterDetailsList(ScheduleStatus.ACTIVE);
        when(scheduledParameterDetailsRepository.findByStatus(ScheduleStatus.ACTIVE)).thenReturn(Optional.of(activeParams));
        parameterScheduler.checkAndUpdateScheduleParameterCancelStatusJob();

        verify(scheduledParameterDetailsRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleParameterActiveStatusJob() {
        List<ScheduledParameterDetails> createdParams = GTMSCommonTestUtils.getScheduledParameterDetailsList(ScheduleStatus.CREATED);
        when(scheduledParameterDetailsRepository.findByStatus(ScheduleStatus.CREATED)).thenReturn(Optional.of(createdParams));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        parameterScheduler.checkAndUpdateScheduleParameterActiveStatusJob();

        verify(scheduledParameterDetailsRepository).saveAll(anyList());
    }

    @Test
    void testSchedulerEmptyDeletedAndNullFcmBranches() {
        ScheduledParameterDetails deleted = new ScheduledParameterDetails();
        deleted.setIsDeleted(true);
        when(scheduledParameterDetailsRepository.findByStatus(ScheduleStatus.ACTIVE)).thenReturn(Optional.of(List.of(deleted)));
        parameterScheduler.checkAndUpdateScheduleParameterCancelStatusJob();

        ScheduledParameterDetails created = GTMSCommonTestUtils.getScheduledParameterDetailsList(ScheduleStatus.CREATED).get(1);
        created.setIsDeleted(false);
        com.ina.gtms.entity.DeviceDetails noFcm = getDeviceDetails();
        noFcm.setFcmAccessToken(null);
        when(scheduledParameterDetailsRepository.findByStatus(ScheduleStatus.CREATED)).thenReturn(Optional.of(List.of(deleted, created)));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(noFcm);
        parameterScheduler.checkAndUpdateScheduleParameterActiveStatusJob();
        verify(scheduledParameterDetailsRepository, times(1)).saveAll(anyList());
    }

}
