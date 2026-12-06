package com.ina.gtms.service;

import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.service.scheduler.ConfigFilesScheduler;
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
import static com.ina.gtms.constants.GTMSCommonTestUtils.getScheduleConfigFilesList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigFilesSchedulerTest {

    @Mock
    private ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @InjectMocks
    private ConfigFilesScheduler configFilesScheduler;

    @Test
    void configureTasksTest() {
        ReflectionTestUtils.setField(configFilesScheduler,"cronExpression","* */2 * * * *");
        ScheduledTaskRegistrar taskRegistrar = mock(ScheduledTaskRegistrar.class);
        configFilesScheduler.configureTasks(taskRegistrar);

        verify(taskRegistrar,times(2)).addCronTask(any(),anyString());
    }

    @Test
    void testCheckAndUpdateScheduleParameterCancelStatusJob() {
        List<ScheduleConfigFiles> scheduleConfigFilesList = getScheduleConfigFilesList();
        when(scheduleConfigFilesRepository.findByStatus(ScheduleConfigFilesStatus.ACTIVE)).thenReturn(Optional.of(scheduleConfigFilesList));
        configFilesScheduler.checkAndUpdateScheduleConfigFilesStatusFromActiveToCanceled();

        verify(scheduleConfigFilesRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleParameterActiveStatusJob() {
        List<ScheduleConfigFiles> scheduleConfigFilesList = getScheduleConfigFilesList();
        when(scheduleConfigFilesRepository.findByStatus(ScheduleConfigFilesStatus.CREATED)).thenReturn(Optional.of(scheduleConfigFilesList));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        configFilesScheduler.checkAndUpdateScheduleConfigFilesStatusFromCreatedToActive();

        verify(scheduleConfigFilesRepository).saveAll(anyList());
    }

    @Test
    void testSchedulerDeletedAndNullFcmBranches() {
        ScheduleConfigFiles del = new ScheduleConfigFiles();
        del.setIsDeleted(true);
        when(scheduleConfigFilesRepository.findByStatus(ScheduleConfigFilesStatus.ACTIVE)).thenReturn(Optional.of(List.of(del)));
        configFilesScheduler.checkAndUpdateScheduleConfigFilesStatusFromActiveToCanceled();

        ScheduleConfigFiles created = getScheduleConfigFilesList().get(1);
        created.setIsDeleted(false);
        com.ina.gtms.entity.DeviceDetails noFcm = getDeviceDetails();
        noFcm.setFcmAccessToken(null);
        when(scheduleConfigFilesRepository.findByStatus(ScheduleConfigFilesStatus.CREATED)).thenReturn(Optional.of(List.of(del, created)));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(noFcm);
        configFilesScheduler.checkAndUpdateScheduleConfigFilesStatusFromCreatedToActive();
        verify(scheduleConfigFilesRepository, times(1)).saveAll(anyList());
    }

}
