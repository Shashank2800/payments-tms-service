package com.ina.gtms.service.scheduler;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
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
public class ConfigFilesScheduler implements SchedulingConfigurer {

    @Value("${config.schedule-interval}")
    private String cronExpression;

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    public ConfigFilesScheduler(ScheduleConfigFilesRepository scheduleConfigFilesRepository, DeviceDetailsRepository deviceDetailsRepository) {
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addCronTask(this :: checkAndUpdateScheduleConfigFilesStatusFromCreatedToActive, cronExpression);
        taskRegistrar.addCronTask(this :: checkAndUpdateScheduleConfigFilesStatusFromActiveToCanceled, cronExpression);
    }

    public void checkAndUpdateScheduleConfigFilesStatusFromCreatedToActive(){
        log.info("--> Inside config files scheduler to check and update config files status from created to active.....!");
        List<ScheduleConfigFiles> scheduleConfigFilesList = scheduleConfigFilesRepository
                .findByStatus(ScheduleConfigFilesStatus.CREATED)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleConfigFiles -> scheduleConfigFiles.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleConfigFiles ->
                        GTMSCommonUtils.isCurrentDateBetween(scheduleConfigFiles.getValidFrom(), scheduleConfigFiles.getValidUpTo()))
                .map(scheduleConfigFiles -> {
                    scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.ACTIVE);
                    scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleConfigFiles;
                })
                .toList();
        log.info("==> Number of schedule config files records are updated from created to active: {}", scheduleConfigFilesList.size());
        if(CollectionUtils.isNotEmpty(scheduleConfigFilesList)){
            scheduleConfigFilesRepository.saveAll(scheduleConfigFilesList);
            scheduleConfigFilesList.forEach(
                    scheduleConfigFiles -> {
                        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduleConfigFiles.getSerialNumber(), false);
                        if(deviceDetails.getFcmAccessToken() != null) {
                            pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.CONFIG_FILES.name());
                        }
                    }
            );
        }
        log.info("<-- Saved all schedule config files records with updated active state.....!");
    }

    public void checkAndUpdateScheduleConfigFilesStatusFromActiveToCanceled(){
        log.info("--> Inside config files scheduler to check and update config files status from active to canceled.....!");
        List<ScheduleConfigFiles> scheduleConfigFilesList = scheduleConfigFilesRepository
                .findByStatus(ScheduleConfigFilesStatus.ACTIVE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleConfigFiles -> scheduleConfigFiles.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleConfigFiles ->
                        GTMSCommonUtils.validateValidUpTo(scheduleConfigFiles.getValidUpTo()))
                .map(scheduleConfigFiles -> {
                    scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.CANCELED);
                    scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleConfigFiles;
                })
                .toList();
        log.info("==> Number of schedule config files records are updated from active to canceled: {}", scheduleConfigFilesList.size());
        if(CollectionUtils.isNotEmpty(scheduleConfigFilesList)){
            scheduleConfigFilesRepository.saveAll(scheduleConfigFilesList);
        }
        log.info("<-- Saved all schedule config files records with updated canceled state.....!");
    }

}
