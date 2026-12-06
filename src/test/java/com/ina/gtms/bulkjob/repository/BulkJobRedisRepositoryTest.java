package com.ina.gtms.bulkjob.repository;

import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.exception.GlobalExceptionHandlerForGTMS;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getBulkJobStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkJobRedisRepositoryTest {

    @Mock
    private RedisTemplate<String, BulkJobStatus> redisTemplate;

    @Mock
    private ValueOperations<String, BulkJobStatus> valueOperations;

    @Mock
    private org.springframework.data.redis.core.RedisOperations<String, BulkJobStatus> redisOperations;

    @InjectMocks
    private BulkJobRedisRepository bulkJobRedisRepository;

    @BeforeAll
    static void beforeAll() {
        GlobalExceptionHandlerForGTMS.getOutputRefId();
    }

    @AfterEach
    void tearDown() {
        Thread.interrupted();
    }

    @Test
    void testCreateJob() {
        BulkJobStatus bulkJobStatus = getBulkJobStatus();
        bulkJobStatus.setProcessed(5);
        bulkJobStatus.setSuccess(3);
        bulkJobStatus.setFailed(2);
        bulkJobStatus.setPercentage(50.0);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        doNothing().when(valueOperations).set(anyString(), any(BulkJobStatus.class), any(Duration.class));

        bulkJobRedisRepository.createJob(bulkJobStatus);

        assertEquals(0, bulkJobStatus.getProcessed());
        assertEquals(0, bulkJobStatus.getSuccess());
        assertEquals(0, bulkJobStatus.getFailed());
        assertEquals(0.0, bulkJobStatus.getPercentage());
        verify(valueOperations).set("gtms:bulk:job:" + bulkJobStatus.getJobId(), bulkJobStatus, Duration.ofHours(24));
    }

    @Test
    void testGetBulkJobStatusSuccess() {
        BulkJobStatus job = getBulkJobStatus();
        job.setTotal(10);
        job.setProcessed(5);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:test-job-id")).thenReturn(job);

        BulkJobStatus result = bulkJobRedisRepository.getBulkJobStatus("test-job-id", "test-ref-id");

        assertNotNull(result);
        assertEquals(50.0, result.getPercentage());
        verify(valueOperations).get("gtms:bulk:job:test-job-id");
    }

    @Test
    void testGetBulkJobStatusWhenTotalZeroOrNegative() {
        BulkJobStatus job = getBulkJobStatus();
        job.setTotal(0);
        job.setProcessed(0);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:test-job-id")).thenReturn(job);

        BulkJobStatus result = bulkJobRedisRepository.getBulkJobStatus("test-job-id", "test-ref-id");

        assertNotNull(result);
        assertEquals(0.0, result.getPercentage());
    }

    @Test
    void testGetBulkJobStatusNotFoundThrowsException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:test-job-id")).thenReturn(null);

        CommonFileUploadException ex = assertThrows(CommonFileUploadException.class,
                () -> bulkJobRedisRepository.getBulkJobStatus("test-job-id", "test-ref-id"));

        assertTrue(ex.getMessage().contains("Bulk job not found: test-job-id"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), ex.getError());
        assertEquals("test-ref-id", ex.getInputRefId());
    }

    @Test
    void testIncrementSuccess() {
        String jobId = "test-job-id";
        BulkJobStatus job = getBulkJobStatus();
        job.setSuccess(2);
        job.setProcessed(2);

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            SessionCallback<?> callback = invocation.getArgument(0);
            return callback.execute(redisOperations);
        });
        when(redisOperations.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(job);
        when(redisOperations.exec()).thenReturn(List.of("OK"));

        bulkJobRedisRepository.incrementSuccess(jobId, 5);

        verify(redisOperations).watch("gtms:bulk:job:" + jobId);
        verify(redisOperations).multi();
        verify(valueOperations).set("gtms:bulk:job:" + jobId, job, Duration.ofHours(24));
        assertEquals(7, job.getSuccess());
        assertEquals(7, job.getProcessed());
    }

    @Test
    void testIncrementFailed() {
        String jobId = "test-job-id";
        BulkJobStatus job = getBulkJobStatus();
        job.setFailed(1);
        job.setProcessed(1);

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            SessionCallback<?> callback = invocation.getArgument(0);
            return callback.execute(redisOperations);
        });
        when(redisOperations.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(job);
        when(redisOperations.exec()).thenReturn(List.of("OK"));

        bulkJobRedisRepository.incrementFailed(jobId, 3);

        verify(redisOperations).watch("gtms:bulk:job:" + jobId);
        verify(redisOperations).multi();
        verify(valueOperations).set("gtms:bulk:job:" + jobId, job, Duration.ofHours(24));
        assertEquals(4, job.getFailed());
        assertEquals(4, job.getProcessed());
    }

    @Test
    void testUpdateCompleted() {
        String jobId = "test-job-id";
        Object response = "TestResponsePayload";
        BulkJobStatus job = getBulkJobStatus();

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            SessionCallback<?> callback = invocation.getArgument(0);
            return callback.execute(redisOperations);
        });
        when(redisOperations.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(job);
        when(redisOperations.exec()).thenReturn(List.of("OK"));

        bulkJobRedisRepository.updateCompleted(jobId, response);

        verify(redisOperations).watch("gtms:bulk:job:" + jobId);
        verify(redisOperations).multi();
        verify(valueOperations).set("gtms:bulk:job:" + jobId, job, Duration.ofHours(24));
        assertEquals("Completed", job.getStatus());
        assertEquals(response, job.getResponse());
        assertNotNull(job.getCompletedTs());
    }

    @Test
    void testUpdateJobWhenJobNotFoundInTransactionThrowsException() {
        String jobId = "test-job-id";

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            SessionCallback<?> callback = invocation.getArgument(0);
            return callback.execute(redisOperations);
        });
        when(redisOperations.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(null);

        CommonFileUploadException ex = assertThrows(CommonFileUploadException.class,
                () -> bulkJobRedisRepository.incrementSuccess(jobId, 1));

        assertTrue(ex.getMessage().contains("Bulk job not found: " + jobId));
        verify(redisOperations).unwatch();
    }

    @Test
    void testUpdateJobFallbackSuccessWhenRetriesFailDueToInterruption() {
        String jobId = "test-job-id";
        BulkJobStatus fallbackJob = getBulkJobStatus();
        fallbackJob.setSuccess(1);
        fallbackJob.setProcessed(1);

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            Thread.currentThread().interrupt();
            return Collections.emptyList();
        });
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(fallbackJob);

        bulkJobRedisRepository.incrementSuccess(jobId, 2);

        verify(valueOperations).set("gtms:bulk:job:" + jobId, fallbackJob, Duration.ofHours(24));
        assertEquals(3, fallbackJob.getSuccess());
        assertEquals(3, fallbackJob.getProcessed());
    }

    @Test
    void testUpdateJobTransientExceptionInRetryLoopAndFallbackSuccess() {
        String jobId = "test-job-id";
        BulkJobStatus fallbackJob = getBulkJobStatus();
        fallbackJob.setSuccess(0);
        fallbackJob.setProcessed(0);

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Transient redis socket error");
        });
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(fallbackJob);

        bulkJobRedisRepository.incrementSuccess(jobId, 4);

        verify(valueOperations).set("gtms:bulk:job:" + jobId, fallbackJob, Duration.ofHours(24));
        assertEquals(4, fallbackJob.getSuccess());
        assertEquals(4, fallbackJob.getProcessed());
    }

    @Test
    void testUpdateJobFallbackThrowsExceptionWhenFallbackJobIsNull() {
        String jobId = "test-job-id";

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            Thread.currentThread().interrupt();
            return Collections.emptyList();
        });
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenReturn(null);

        CommonFileUploadException ex = assertThrows(CommonFileUploadException.class,
                () -> bulkJobRedisRepository.incrementSuccess(jobId, 2));

        assertTrue(ex.getMessage().contains("Failed to update bulk job after 15 retries: " + jobId));
    }

    @Test
    void testUpdateJobFallbackThrowsExceptionWhenFallbackGetThrowsException() {
        String jobId = "test-job-id";

        when(redisTemplate.execute(any(SessionCallback.class))).thenAnswer(invocation -> {
            Thread.currentThread().interrupt();
            return Collections.emptyList();
        });
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("gtms:bulk:job:" + jobId)).thenThrow(new RuntimeException("Redis connection error during fallback"));

        CommonFileUploadException ex = assertThrows(CommonFileUploadException.class,
                () -> bulkJobRedisRepository.incrementSuccess(jobId, 2));

        assertTrue(ex.getMessage().contains("Failed to update bulk job after 15 retries: " + jobId));
    }

    @Test
    void testUpdateJobRetrySuccessOnSecondAttempt() {
        String jobId = "test-job-id";

        when(redisTemplate.execute(any(SessionCallback.class)))
                .thenReturn(Collections.emptyList())
                .thenReturn(List.of("OK"));

        bulkJobRedisRepository.incrementSuccess(jobId, 1);

        verify(redisTemplate, times(2)).execute(any(SessionCallback.class));
    }
}

