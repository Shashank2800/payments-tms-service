package com.ina.gtms.aws.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.config.AmazonS3Config;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.services.s3.S3Client;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getListOfFiles;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

@ExtendWith(MockitoExtension.class)
class AmazonS3ServiceTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private InaPayMessages messages;

    @Mock
    private AmazonS3Config amazonS3Config;

    @InjectMocks
    private AmazonS3Service amazonS3Service;

    private final List<MultipartFile> listOfFiles = getListOfFiles();

    @BeforeEach
    void setUp(){
        ReflectionTestUtils.setField(amazonS3Service,"s3BucketName","test-bucket");
        ReflectionTestUtils.setField(amazonS3Service,"awsRegion","test-region");
        MDC.put("inRefId","test-id");
    }

    @Test
    void testUploadFilesAndGetListOfUrlsAndGetUrl(){
        listOfFiles.add(new MockMultipartFile("file2", "files.mp4", "videos/mp4", "file-content".getBytes()));
        List<String> scheduleImageInfoAsUrls = amazonS3Service.uploadFilesAndGetListOfUrls("12345", listOfFiles);
        assertNotNull(scheduleImageInfoAsUrls);
    }

    @Test
    void testUploadFilesAndGetListOfUrlsThrowsIOExceptionAndGetUrl() {
        listOfFiles.add(new MockMultipartFile("file2", "files", "images/png", "file-content".getBytes()));
        try(MockedStatic<Files> mockedStatic = mockStatic(Files.class)) {
            mockedStatic.when(()->Files.probeContentType(any())).thenThrow(new IOException("test error message"));
            CommonValidationException exception = assertThrows(CommonValidationException.class,
                    () -> amazonS3Service.uploadFilesAndGetListOfUrls("12345", listOfFiles));
            assertNotNull(exception);
            assertTrue(exception.getCode().contains("test error message"));
        }
    }

    @Test
    void testDeleteFiles(){
        amazonS3Service.deleteFiles("12345", List.of("https://test/12345/images/image.png,https://test/12345/videos/video.mp4"));
        amazonS3Service.evaluate(new Request());
        assertNotNull(s3Client);
    }

}
