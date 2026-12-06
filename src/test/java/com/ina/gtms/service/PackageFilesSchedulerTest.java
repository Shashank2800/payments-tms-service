package com.ina.gtms.service;

import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.service.scheduler.PackageFilesScheduler;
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
import static com.ina.gtms.constants.GTMSCommonTestUtils.getSchedulePackageFilesList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PackageFilesSchedulerTest {

    @Mock
    private SchedulePackageFilesRepository schedulePackageFilesRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @InjectMocks
    private PackageFilesScheduler configFilesScheduler;

    @Test
    void configureTasksTest() {
        ReflectionTestUtils.setField(configFilesScheduler,"cronExpression","* */2 * * * *");
        ScheduledTaskRegistrar taskRegistrar = mock(ScheduledTaskRegistrar.class);
        configFilesScheduler.configureTasks(taskRegistrar);

        verify(taskRegistrar,times(2)).addCronTask(any(),anyString());
    }

    @Test
    void testCheckAndUpdateScheduleParameterCancelStatusJob() {
        List<SchedulePackageFiles> schedulePackageFilesList = getSchedulePackageFilesList();
        when(schedulePackageFilesRepository.findByStatus(SchedulePackageFilesStatus.ACTIVE)).thenReturn(Optional.of(schedulePackageFilesList));
        configFilesScheduler.checkAndUpdateSchedulePackageFilesStatusFromActiveToCanceled();

        verify(schedulePackageFilesRepository).saveAll(anyList());
    }

    @Test
    void testCheckAndUpdateScheduleParameterActiveStatusJob() {
        List<SchedulePackageFiles> schedulePackageFilesList = getSchedulePackageFilesList();
        when(schedulePackageFilesRepository.findByStatus(SchedulePackageFilesStatus.CREATED)).thenReturn(Optional.of(schedulePackageFilesList));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        configFilesScheduler.checkAndUpdateSchedulePackageFilesStatusFromCreatedToActive();

        verify(schedulePackageFilesRepository).saveAll(anyList());
    }

    @Test
    void testSchedulerDeletedAndNullFcmBranches() {
        SchedulePackageFiles del = new SchedulePackageFiles();
        del.setIsDeleted(true);
        when(schedulePackageFilesRepository.findByStatus(SchedulePackageFilesStatus.ACTIVE)).thenReturn(Optional.of(List.of(del)));
        configFilesScheduler.checkAndUpdateSchedulePackageFilesStatusFromActiveToCanceled();

        SchedulePackageFiles created = getSchedulePackageFilesList().get(1);
        created.setIsDeleted(false);
        com.ina.gtms.entity.DeviceDetails noFcm = getDeviceDetails();
        noFcm.setFcmAccessToken(null);
        when(schedulePackageFilesRepository.findByStatus(SchedulePackageFilesStatus.CREATED)).thenReturn(Optional.of(List.of(del, created)));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(noFcm);
        configFilesScheduler.checkAndUpdateSchedulePackageFilesStatusFromCreatedToActive();
        verify(schedulePackageFilesRepository, times(1)).saveAll(anyList());
    }

}
