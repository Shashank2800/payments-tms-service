package com.ina.gtms.bulkjob.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.model.GetBulkJobStatusRequest;
import com.ina.gtms.bulkjob.repository.BulkJobRedisRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkJobServiceTest {

    @Mock
    private BulkJobRedisRepository bulkJobRedisRepository;

    @InjectMocks
    private BulkJobService bulkJobService;

    @Test
    void testCreateJobSuccess() {
        prepareMockJwt();
        doNothing().when(bulkJobRedisRepository).createJob(any(BulkJobStatus.class));
        BulkJobStatus result = bulkJobService.createJob(BulkJobType.DEVICE, 10);
        assertNotNull(result);
        verify(bulkJobRedisRepository).createJob(any(BulkJobStatus.class));
    }

    @Test
    void testMarkSuccessWithValidCount() {
        String jobId = "test-job-id";
        doNothing().when(bulkJobRedisRepository).incrementSuccess(jobId, 5);
        bulkJobService.markSuccess(jobId, 5);
        verify(bulkJobRedisRepository).incrementSuccess(jobId, 5);
    }

    @Test
    void testMarkSuccessWithZeroCount() {
        bulkJobService.markSuccess("test-job-id", 0);
        verify(bulkJobRedisRepository, never()).incrementSuccess(anyString(), anyInt());
    }

    @Test
    void testMarkSuccessWithNegativeCount() {
        bulkJobService.markSuccess("test-job-id", -5);
        verify(bulkJobRedisRepository, never()).incrementSuccess(anyString(), anyInt());
    }

    @Test
    void testMarkSuccessWhenExceptionThrown() {
        String jobId = "test-job-id";
        doThrow(new RuntimeException("Redis connection failure")).when(bulkJobRedisRepository).incrementSuccess(jobId, 5);
        assertDoesNotThrow(() -> bulkJobService.markSuccess(jobId, 5));
        verify(bulkJobRedisRepository).incrementSuccess(jobId, 5);
    }

    @Test
    void testMarkFailedWithValidCount() {
        String jobId = "test-job-id";
        doNothing().when(bulkJobRedisRepository).incrementFailed(jobId, 3);
        bulkJobService.markFailed(jobId, 3);
        verify(bulkJobRedisRepository).incrementFailed(jobId, 3);
    }

    @Test
    void testMarkFailedWithZeroCount() {
        bulkJobService.markFailed("test-job-id", 0);
        verify(bulkJobRedisRepository, never()).incrementFailed(anyString(), anyInt());
    }

    @Test
    void testMarkFailedWithNegativeCount() {
        bulkJobService.markFailed("test-job-id", -3);
        verify(bulkJobRedisRepository, never()).incrementFailed(anyString(), anyInt());
    }

    @Test
    void testMarkFailedWhenExceptionThrown() {
        String jobId = "test-job-id";
        doThrow(new RuntimeException("Redis connection failure")).when(bulkJobRedisRepository).incrementFailed(jobId, 3);
        assertDoesNotThrow(() -> bulkJobService.markFailed(jobId, 3));
        verify(bulkJobRedisRepository).incrementFailed(jobId, 3);
    }

    @Test
    void testMarkCompletedSuccess() {
        String jobId = "test-job-id";
        Object response = "TestResponsePayload";
        doNothing().when(bulkJobRedisRepository).updateCompleted(jobId, response);
        bulkJobService.markCompleted(jobId, response);
        verify(bulkJobRedisRepository).updateCompleted(jobId, response);
        verify(bulkJobRedisRepository, never()).getBulkJobStatus(anyString(), any());
    }

    @Test
    void testMarkCompletedWhenUpdateCompletedThrowsExceptionAndFallbackSucceeds() {
        String jobId = "test-job-id";
        Object response = "TestResponsePayload";
        BulkJobStatus existingJob = getBulkJobStatus();
        doThrow(new RuntimeException("Update completed failed in redis"))
                .when(bulkJobRedisRepository).updateCompleted(jobId, response);
        when(bulkJobRedisRepository.getBulkJobStatus(jobId, null)).thenReturn(existingJob);
        doNothing().when(bulkJobRedisRepository).createJob(existingJob);
        bulkJobService.markCompleted(jobId, response);
        verify(bulkJobRedisRepository).getBulkJobStatus(jobId, null);
        verify(bulkJobRedisRepository).createJob(existingJob);
        assertEquals("Completed", existingJob.getStatus());
        assertEquals(response, existingJob.getResponse());
        assertEquals(100.0, existingJob.getPercentage());
        assertNotNull(existingJob.getCompletedTs());
    }

    @Test
    void testMarkCompletedWhenUpdateCompletedThrowsExceptionAndJobNotFound() {
        String jobId = "test-job-id";
        Object response = "TestResponsePayload";

        doThrow(new RuntimeException("Update completed failed in redis"))
                .when(bulkJobRedisRepository).updateCompleted(jobId, response);
        when(bulkJobRedisRepository.getBulkJobStatus(jobId, null)).thenReturn(null);

        bulkJobService.markCompleted(jobId, response);

        verify(bulkJobRedisRepository).getBulkJobStatus(jobId, null);
        verify(bulkJobRedisRepository, never()).createJob(any());
    }

    @Test
    void testMarkCompletedWhenUpdateCompletedThrowsExceptionAndFallbackThrowsException() {
        String jobId = "test-job-id";
        Object response = "TestResponsePayload";

        doThrow(new RuntimeException("Update completed failed in redis"))
                .when(bulkJobRedisRepository).updateCompleted(jobId, response);
        when(bulkJobRedisRepository.getBulkJobStatus(jobId, null))
                .thenThrow(new RuntimeException("Fallback getBulkJobStatus failed"));

        assertDoesNotThrow(() -> bulkJobService.markCompleted(jobId, response));
        verify(bulkJobRedisRepository).getBulkJobStatus(jobId, null);
    }

    @Test
    void testPrepareBulkJobStatusResponse() {
        BulkJobStatus bulkJobStatus = getBulkJobStatus();
        String inputRefId = "test-input-ref-id";
        String message = "bulk job status";

        BulkJobStatusResponse response = bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, inputRefId, message);

        assertNotNull(response);
        assertEquals(bulkJobStatus, response.getBulkJobStatus());
        assertNotNull(response.getApiOutContext());
        assertEquals(inputRefId, response.getApiOutContext().getOutputRefId());
        assertEquals(message, response.getApiOutContext().getMessage());
        assertEquals(AppErrorConstants.SUCCESS_CODE, response.getApiOutContext().getCode());
        assertNotNull(response.getApiOutContext().getTimeStamp());
    }

    @Test
    void testGetBulkJobStatusSuccess() {
        GetBulkJobStatusRequest request = getBulkJobStatusRequest();
        BulkJobStatus bulkJobStatus = getBulkJobStatus();

        when(bulkJobRedisRepository.getBulkJobStatus(request.getJobId(), request.getApiInContext().getInputRefId()))
                .thenReturn(bulkJobStatus);

        BulkJobStatusResponse response = bulkJobService.getBulkJobStatus(request);

        assertNotNull(response);
        assertEquals(bulkJobStatus, response.getBulkJobStatus());
        assertNotNull(response.getApiOutContext());
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertEquals("bulk job status", response.getApiOutContext().getMessage());
        assertEquals(AppErrorConstants.SUCCESS_CODE, response.getApiOutContext().getCode());
        assertNotNull(response.getApiOutContext().getTimeStamp());

        verify(bulkJobRedisRepository).getBulkJobStatus(request.getJobId(), request.getApiInContext().getInputRefId());
    }
}
