package com.ina.gtms.bulkjob.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.model.ApiOutContext;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.model.GetBulkJobStatusRequest;
import com.ina.gtms.bulkjob.repository.BulkJobRedisRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
public class BulkJobService {

    private final BulkJobRedisRepository bulkJobRedisRepository;

    public BulkJobService(BulkJobRedisRepository bulkJobRedisRepository) {
        this.bulkJobRedisRepository = bulkJobRedisRepository;
    }

    public BulkJobStatus createJob(BulkJobType bulkJobType, int total) {
        String jobId = UUID.randomUUID().toString();
        BulkJobStatus bulkJobStatus = BulkJobStatus.builder()
                        .jobId(jobId)
                        .bulkJobType(bulkJobType)
                        .total(total)
                        .processed(0)
                        .success(0)
                        .failed(0)
                        .percentage(0.0)
                        .status("IN_PROGRESS")
                        .createdBy(GTMSCommonUtils.getUserName())
                        .createdTs(Timestamp.from(Instant.now()))
                        .build();
        bulkJobRedisRepository.createJob(bulkJobStatus);
        return bulkJobStatus;
    }

    public void markSuccess(String jobId, int successCount) {
        if (successCount <= 0) {
            return;
        }
        try {
            bulkJobRedisRepository.incrementSuccess(jobId, successCount);
        } catch (Exception ex) {
            log.warn("Non-fatal: Failed to update success count in Redis for jobId {}: {}", jobId, ex.getMessage(), ex);
        }
    }

    public void markFailed(String jobId, int failedCount) {
        if (failedCount <= 0) {
            return;
        }
        try {
            bulkJobRedisRepository.incrementFailed(jobId, failedCount);
        } catch (Exception ex) {
            log.warn("Non-fatal: Failed to update failed count in Redis for jobId {}: {}", jobId, ex.getMessage(), ex);
        }
    }

    public void markCompleted(String jobId, Object response) {
        try {
            bulkJobRedisRepository.updateCompleted(jobId, response);
        } catch (Exception ex) {
            log.error("Error marking job completed for jobId {}: {}", jobId, ex.getMessage(), ex);
            try {
                BulkJobStatus job = bulkJobRedisRepository.getBulkJobStatus(jobId, null);
                if (job != null) {
                    job.setStatus("Completed");
                    job.setCompletedTs(Timestamp.from(Instant.now()));
                    job.setResponse(response);
                    job.setPercentage(100.0);
                    bulkJobRedisRepository.createJob(job);
                }
            } catch (Exception fallbackEx) {
                log.error("Fatal: Fallback completion update failed for jobId {}: {}", jobId, fallbackEx.getMessage(), fallbackEx);
            }
        }
    }

    public BulkJobStatusResponse prepareBulkJobStatusResponse(BulkJobStatus bulkJobStatus, String inputRefId, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        BulkJobStatusResponse bulkJobStatusResponse = new BulkJobStatusResponse();
        bulkJobStatusResponse.setApiOutContext(apiOutContext);
        bulkJobStatusResponse.setBulkJobStatus(bulkJobStatus);
        return bulkJobStatusResponse;
    }

    public BulkJobStatusResponse getBulkJobStatus(GetBulkJobStatusRequest request) {
        log.info("--> Inside BulkJobService getBulkJobStatus ......!");
        BulkJobStatus bulkJobStatus = bulkJobRedisRepository.getBulkJobStatus(request.getJobId(), request.getApiInContext().getInputRefId());
        return prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk job status");
    }

}
