package com.ina.gtms.service.scheduler;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduleDeviceActions;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduleDeviceActionsRepository;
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
public class DeviceActionsScheduler implements SchedulingConfigurer {

    @Value("${config.schedule-interval}")
    private String cronExpression;

    private final ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    public DeviceActionsScheduler(ScheduleDeviceActionsRepository scheduleDeviceActionsRepository, DeviceDetailsRepository deviceDetailsRepository) {
        this.scheduleDeviceActionsRepository = scheduleDeviceActionsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addCronTask(this ::checkAndUpdateScheduleDeviceActionsStatusFromCreatedToActive, cronExpression);
        taskRegistrar.addCronTask(this ::checkAndUpdateScheduleDeviceActionsStatusFromActiveToCanceled, cronExpression);
    }

    public void checkAndUpdateScheduleDeviceActionsStatusFromCreatedToActive(){
        log.info("--> Inside DeviceActionsScheduler to check and update schedule device actions records status from created to active.....!");
        List<ScheduleDeviceActions> scheduleDeviceActionsList = scheduleDeviceActionsRepository
                .findByStatus(ScheduleStatus.CREATED)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleDeviceActions -> scheduleDeviceActions.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleDeviceActions ->
                        GTMSCommonUtils.isCurrentDateBetween(scheduleDeviceActions.getValidFrom(), scheduleDeviceActions.getValidUpTo()))
                .map(scheduleDeviceActions -> {
                    scheduleDeviceActions.setStatus(ScheduleStatus.ACTIVE);
                    scheduleDeviceActions.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleDeviceActions;
                })
                .toList();
        log.info("==> Number of schedule device actions records are updated from created to active: {}", scheduleDeviceActionsList.size());
        if(CollectionUtils.isNotEmpty(scheduleDeviceActionsList)){
            scheduleDeviceActionsRepository.saveAll(scheduleDeviceActionsList);
            scheduleDeviceActionsList.forEach(
                    scheduleRki -> {
                        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduleRki.getSerialNumber(), false);
                        if(deviceDetails.getFcmAccessToken() != null) {
                            pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.CONFIG_FILES.name());
                        }
                    }
            );
        }
        log.info("<-- Saved all schedule device actions records records with updated active state.....!");
    }

    public void checkAndUpdateScheduleDeviceActionsStatusFromActiveToCanceled(){
        log.info("--> Inside DeviceActionsScheduler to check and update device actions status from active to canceled.....!");
        List<ScheduleDeviceActions> scheduleDeviceActionsList = scheduleDeviceActionsRepository
                .findByStatus(ScheduleStatus.ACTIVE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleDeviceActions -> scheduleDeviceActions.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleDeviceActions ->
                        GTMSCommonUtils.validateValidUpTo(scheduleDeviceActions.getValidUpTo()))
                .map(scheduleDeviceActions -> {
                    scheduleDeviceActions.setStatus(ScheduleStatus.CANCELED);
                    scheduleDeviceActions.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleDeviceActions;
                })
                .toList();
        log.info("==> Number of schedule device actions records are updated from active to canceled: {}", scheduleDeviceActionsList.size());
        if(CollectionUtils.isNotEmpty(scheduleDeviceActionsList)){
            scheduleDeviceActionsRepository.saveAll(scheduleDeviceActionsList);
        }
        log.info("<-- Saved all schedule device actions records with updated canceled state.....!");
    }

}