package com.ina.gtms.service.scheduler;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduleRkiKeys;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledRkiKeysRepository;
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
public class RkiScheduler implements SchedulingConfigurer {

    @Value("${config.schedule-interval}")
    private String cronExpression;

    private final ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    public RkiScheduler(ScheduledRkiKeysRepository scheduledRkiKeysRepository, DeviceDetailsRepository deviceDetailsRepository) {
        this.scheduledRkiKeysRepository = scheduledRkiKeysRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addCronTask(this :: checkAndUpdateScheduleRkiStatusFromCreatedToActive, cronExpression);
        taskRegistrar.addCronTask(this :: checkAndUpdateScheduleRkiStatusFromActiveToCanceled, cronExpression);
    }

    public void checkAndUpdateScheduleRkiStatusFromCreatedToActive(){
        log.info("--> Inside rki scheduler to check and update rki status from created to active.....!");
        List<ScheduleRkiKeys> scheduleRkiList = scheduledRkiKeysRepository
                .findByStatus(ScheduleStatus.CREATED)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleRki -> scheduleRki.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleRki ->
                        GTMSCommonUtils.isCurrentDateBetween(scheduleRki.getValidFrom(), scheduleRki.getValidUpTo()))
                .map(scheduleRki -> {
                    scheduleRki.setStatus(ScheduleStatus.ACTIVE);
                    scheduleRki.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleRki;
                })
                .toList();
        log.info("==> Number of schedule rki records are updated from created to active: {}", scheduleRkiList.size());
        if(CollectionUtils.isNotEmpty(scheduleRkiList)){
            scheduledRkiKeysRepository.saveAll(scheduleRkiList);
            scheduleRkiList.forEach(
                    scheduleRki -> {
                        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduleRki.getSerialNumber(), false);
                        if(deviceDetails.getFcmAccessToken() != null) {
                            pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.CONFIG_FILES.name());
                        }
                    }
            );
        }
        log.info("<-- Saved all schedule rki records with updated active state.....!");
    }

    public void checkAndUpdateScheduleRkiStatusFromActiveToCanceled(){
        log.info("--> Inside rki scheduler to check and update rki status from active to canceled.....!");
        List<ScheduleRkiKeys> scheduleRkiList = scheduledRkiKeysRepository
                .findByStatus(ScheduleStatus.ACTIVE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleRki -> scheduleRki.getIsDeleted().equals(Boolean.FALSE))
                .filter(scheduleRki ->
                        GTMSCommonUtils.validateValidUpTo(scheduleRki.getValidUpTo()))
                .map(scheduleRki -> {
                    scheduleRki.setStatus(ScheduleStatus.CANCELED);
                    scheduleRki.setUpdatedTs(Timestamp.from(Instant.now()));
                    return scheduleRki;
                })
                .toList();
        log.info("==> Number of schedule rki records are updated from active to canceled: {}", scheduleRkiList.size());
        if(CollectionUtils.isNotEmpty(scheduleRkiList)){
            scheduledRkiKeysRepository.saveAll(scheduleRkiList);
        }
        log.info("<-- Saved all schedule rki records with updated canceled state.....!");
    }

}
