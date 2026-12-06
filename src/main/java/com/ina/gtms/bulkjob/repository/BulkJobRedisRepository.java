package com.ina.gtms.bulkjob.repository;

import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.exception.CommonFileUploadException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import static com.ina.gtms.exception.GlobalExceptionHandlerForGTMS.getOutputRefId;

@Repository
public class BulkJobRedisRepository {

    private final RedisTemplate<String, BulkJobStatus> redisTemplate;

    private static final Duration JOB_EXPIRY = Duration.ofHours(24);
    private static final int MAX_RETRIES = 15;

    public BulkJobRedisRepository(RedisTemplate<String, BulkJobStatus> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String getJobKey(String jobId) {
        return "gtms:bulk:job:" + jobId;
    }

    public void createJob(BulkJobStatus bulkJobStatus) {
        bulkJobStatus.setProcessed(0);
        bulkJobStatus.setSuccess(0);
        bulkJobStatus.setFailed(0);
        bulkJobStatus.setPercentage(0.0);

        String key = getJobKey(bulkJobStatus.getJobId());
        redisTemplate.opsForValue().set(key, bulkJobStatus, JOB_EXPIRY);
    }

    public void incrementSuccess(String jobId, int successCount) {
        updateJob(jobId, job -> {
            job.setSuccess(job.getSuccess() + successCount);
            job.setProcessed(job.getProcessed() + successCount);
        });
    }

    public void incrementFailed(String jobId, int failedCount) {
        updateJob(jobId, job -> {
            job.setFailed(job.getFailed() + failedCount);
            job.setProcessed(job.getProcessed() + failedCount);
        });
    }

    public void updateCompleted(String jobId, Object response) {
        updateJob(jobId, job -> {
            job.setStatus("Completed");
            job.setCompletedTs(Timestamp.from(Instant.now()));
            job.setResponse(response);
        });
    }

    public BulkJobStatus getBulkJobStatus(String jobId, String inputRefId) {
        String key = getJobKey(jobId);
        BulkJobStatus job = redisTemplate.opsForValue().get(key);
        if (job == null) {
            throw new CommonFileUploadException("Bulk job not found: " + jobId, HttpStatus.INTERNAL_SERVER_ERROR.value(), inputRefId);
        }
        job.setPercentage(calculatePercentage(job.getTotal(), job.getProcessed()));
        return job;
    }

    private double calculatePercentage(int total, int processed) {
        if (total <= 0) {return 0.0;}
        double percentage = ((double) processed / total) * 100;
        return Math.round(percentage * 100.0) / 100.0;
    }

    @SuppressWarnings({"java:S2638", "java:S2259", "unchecked"})
    private void updateJob(String jobId, Consumer<BulkJobStatus> mutator) {
        String key = getJobKey(jobId);

        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                List<Object> txResults = redisTemplate.execute(new SessionCallback<List<Object>>() {
                    @Override
                    public List<Object> execute(RedisOperations operations) {
                        operations.watch(key);
                        BulkJobStatus job = (BulkJobStatus) operations.opsForValue().get(key);
                        if (job == null) {
                            operations.unwatch();
                            throw new CommonFileUploadException("Bulk job not found: " + jobId, HttpStatus.INTERNAL_SERVER_ERROR.value(), getOutputRefId());
                        }
                        mutator.accept(job);
                        operations.multi();
                        operations.opsForValue().set(key, job, JOB_EXPIRY);
                        return operations.exec();
                    }
                });

                if (!txResults.isEmpty()) {
                    return;
                }
            } catch (CommonFileUploadException cfe) {
                throw cfe;
            } catch (Exception ex) {
                // Ignore transient redis errors during retries
            }

            try {
                Thread.sleep(20L + (attempt * 15L));
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        try {
            BulkJobStatus fallbackJob = redisTemplate.opsForValue().get(key);
            if (fallbackJob != null) {
                mutator.accept(fallbackJob);
                redisTemplate.opsForValue().set(key, fallbackJob, JOB_EXPIRY);
                return;
            }
        } catch (Exception e) {
            // Logged below
        }

        throw new CommonFileUploadException(
                "Failed to update bulk job after " + MAX_RETRIES + " retries: " + jobId,
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                getOutputRefId()
        );
    }
}