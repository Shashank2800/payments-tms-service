package com.ina.gtms.service.scheduler;

import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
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
public class ParameterScheduler implements SchedulingConfigurer {

    @Value("${config.schedule-interval}")
    private String cronExpression;

    private final ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    public ParameterScheduler(ScheduledParameterDetailsRepository scheduledParameterDetailsRepository, DeviceDetailsRepository deviceDetailsRepository) {
        this.scheduledParameterDetailsRepository = scheduledParameterDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addCronTask(this::checkAndUpdateScheduleParameterActiveStatusJob, cronExpression);
        taskRegistrar.addCronTask(this::checkAndUpdateScheduleParameterCancelStatusJob, cronExpression);
    }

    public void checkAndUpdateScheduleParameterCancelStatusJob() {
        log.info("--> Inside Parameter Scheduler for cancel status job.....!");
        List<ScheduledParameterDetails> parameterDetailsList = scheduledParameterDetailsRepository
                .findByStatus(ScheduleStatus.ACTIVE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted())
                .filter(params -> GTMSCommonUtils.validateValidUpTo(params.getValidUpTo()))
                .map(params -> {
                    params.setStatus(ScheduleStatus.CANCELED);
                    params.setUpdatedTs(Timestamp.from(Instant.now()));
                    return params;
                }).toList();
        log.info("==> Number of records Cancelled: {}", parameterDetailsList.size());
        if(CollectionUtils.isNotEmpty(parameterDetailsList))
            scheduledParameterDetailsRepository.saveAll(parameterDetailsList);
        log.info("Saved all scheduled parameter details for cancelled jobs....");
    }

    public void checkAndUpdateScheduleParameterActiveStatusJob() {
        log.info("--> Inside Parameter Scheduler for active status job.....!");
        List<ScheduledParameterDetails> parameterDetailsList = scheduledParameterDetailsRepository
                .findByStatus(ScheduleStatus.CREATED)
                .orElse(Collections.emptyList())
                .stream()
                .filter(params -> !params.getIsDeleted())
                .filter(params -> GTMSCommonUtils.isCurrentDateBetween(params.getValidFrom(), params.getValidUpTo()))
                .map(params -> {
                    params.setStatus(ScheduleStatus.ACTIVE);
                    params.setUpdatedTs(Timestamp.from(Instant.now()));
                    return params;
                }).toList();
        log.info("==> Number of records Activated: {}", parameterDetailsList.size());
        if(CollectionUtils.isNotEmpty(parameterDetailsList)) {
            scheduledParameterDetailsRepository.saveAll(parameterDetailsList);
            parameterDetailsList.forEach(
                    scheduledParameterDetails -> {
                        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduledParameterDetails.getSerialNumber(), false);
                        if(deviceDetails.getFcmAccessToken() != null) {
                            pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.PARAMETERS.name());
                        }
                    }
            );
        }
        log.info("Saved all scheduled parameter details for activated jobs....");
    }
}
