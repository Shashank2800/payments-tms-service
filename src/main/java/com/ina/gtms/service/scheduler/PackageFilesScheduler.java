package com.ina.gtms.service.scheduler;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;

@Slf4j
@Service
@Transactional
public class PackageFilesScheduler implements SchedulingConfigurer {

    @Value("${config.schedule-interval}")
    private String cronExpression;

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    public PackageFilesScheduler(SchedulePackageFilesRepository schedulePackageFilesRepository, DeviceDetailsRepository deviceDetailsRepository) {
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addCronTask(this :: checkAndUpdateSchedulePackageFilesStatusFromCreatedToActive, cronExpression);
        taskRegistrar.addCronTask(this :: checkAndUpdateSchedulePackageFilesStatusFromActiveToCanceled, cronExpression);
    }

    public void checkAndUpdateSchedulePackageFilesStatusFromCreatedToActive(){
        log.info("--> Inside package files scheduler to check and update package files status from created to active.....!");
        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findByStatus(SchedulePackageFilesStatus.CREATED)
                .orElse(Collections.emptyList())
                .stream()
                .filter(schedulePackageFiles -> schedulePackageFiles.getIsDeleted().equals(Boolean.FALSE))
                .filter(schedulePackageFiles ->
                        GTMSCommonUtils.isCurrentDateBetween(schedulePackageFiles.getValidFrom(), schedulePackageFiles.getValidUpTo()))
                .map(schedulePackageFiles -> {
                    schedulePackageFiles.setStatus(SchedulePackageFilesStatus.ACTIVE);
                    schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                    return schedulePackageFiles;
                })
                .toList();
        log.info("==> Number of schedule package files records are updated from created to active: {}", schedulePackageFilesList.size());
        if(CollectionUtils.isNotEmpty(schedulePackageFilesList)){
            schedulePackageFilesRepository.saveAll(schedulePackageFilesList);
            schedulePackageFilesList.forEach(
                    schedulePackageFiles -> {
                        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(schedulePackageFiles.getSerialNumber(), false);
                        if(deviceDetails.getFcmAccessToken() != null) {
                            pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.PACKAGE_FILES.name());
                        }
                    }
            );
        }
        log.info("<-- Saved all schedule package files records with updated active state.....!");
    }

    public void checkAndUpdateSchedulePackageFilesStatusFromActiveToCanceled(){
        log.info("--> Inside package files scheduler to check and update package files status from active to canceled.....!");
        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findByStatus(SchedulePackageFilesStatus.ACTIVE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(schedulePackageFiles -> schedulePackageFiles.getIsDeleted().equals(Boolean.FALSE))
                .filter(schedulePackageFiles ->
                        GTMSCommonUtils.validateValidUpTo(schedulePackageFiles.getValidUpTo()))
                .map(schedulePackageFiles -> {
                    schedulePackageFiles.setStatus(SchedulePackageFilesStatus.CANCELED);
                    schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                    return schedulePackageFiles;
                })
                .toList();
        log.info("==> Number of schedule package files records are updated from active to canceled: {}", schedulePackageFilesList.size());
        if(CollectionUtils.isNotEmpty(schedulePackageFilesList)){
            schedulePackageFilesRepository.saveAll(schedulePackageFilesList);
        }
        log.info("<-- Saved all schedule package files records with updated canceled state.....!");
    }

}
