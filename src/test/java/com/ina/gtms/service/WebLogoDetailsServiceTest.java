package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.model.weblogo.WebLogoAddRequest;
import com.ina.gtms.model.weblogo.WebLogoResponse;
import com.ina.gtms.repository.WebLogoDetailsRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getWebLogoAddRequest;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getWebLogoDetails;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getListOfFiles;
import static com.ina.gtms.constants.GTMSCommonTestUtils.prepareMockJwt;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_SHOULD_NOT_EMPTY;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_TYPE_NOT_ALLOWED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_DETAILS_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebLogoDetailsServiceTest {

    @Mock
    WebLogoDetailsRepository webLogoDetailsRepository;

    @Mock
    InaPayMessages inaPayMessages;

    @Mock
    AmazonS3Service amazonS3Service;

    @InjectMocks
    WebLogoDetailsService webLogoDetailsService;

    @Test
    void testAddWebLogoDetailsWithMultipartFile() throws IOException {
        WebLogoAddRequest request = getWebLogoAddRequest();
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of(getWebLogoDetails())));
        when(amazonS3Service.uploadFileAndGetUrl(any(), any())).thenReturn("https://test-url.com");
        WebLogoResponse response = webLogoDetailsService.addWebLogoDetails(request, getListOfFiles().getFirst());
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertNotNull(response);
    }

    @Test
    void testAddWebLogoDetailsWithLogoUrl() throws IOException {
        WebLogoAddRequest request = getWebLogoAddRequest();
        prepareMockJwt();
        request.setLogoUrl("https://logo-url.com");
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of(getWebLogoDetails())));
        WebLogoResponse response = webLogoDetailsService.addWebLogoDetails(request, getListOfFiles().getFirst());
        assertNotNull(response);
    }

    @Test
    void testAddWebLogoDetailsThrowsWebLogoNotBeEmpty() {
        WebLogoAddRequest request = getWebLogoAddRequest();
        prepareMockJwt();
        webLogoDetailsService.evaluate(request);
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of()));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> webLogoDetailsService.addWebLogoDetails(request, null));
        assertEquals(WEB_LOGO_SHOULD_NOT_EMPTY, exception.getCode());
    }

    @Test
    void testAddWebLogoDetailsThrowsWebLogoTypeNotAllowed() {
        WebLogoAddRequest request = getWebLogoAddRequest();
        MultipartFile multipartFile = new MockMultipartFile("file2", "video.mp4", "video/mp4", "file-content".getBytes());
        prepareMockJwt();
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of()));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> webLogoDetailsService.addWebLogoDetails(request, multipartFile));
        assertEquals(WEB_LOGO_TYPE_NOT_ALLOWED, exception.getCode());
    }

    @Test
    void testFetchWebLogoDetails(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of(getWebLogoDetails())));
        WebLogoResponse response = webLogoDetailsService.fetchWebLogoDetails(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchWebLogoDetailsThrowsNotFound(){
        Request request = new Request();
        when(webLogoDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of()));
        request.setApiInContext(getApiInContext());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> webLogoDetailsService.fetchWebLogoDetails(request));
        assertEquals(WEB_LOGO_DETAILS_NOT_FOUND, exception.getCode());
    }

}
