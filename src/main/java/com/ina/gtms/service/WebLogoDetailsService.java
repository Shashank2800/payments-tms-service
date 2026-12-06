package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.entity.WebLogoDetails;
import com.ina.gtms.model.weblogo.WebLogoAddRequest;
import com.ina.gtms.model.weblogo.WebLogoResponse;
import com.ina.gtms.repository.WebLogoDetailsRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_SHOULD_NOT_EMPTY;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_TYPE_NOT_ALLOWED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.WEB_LOGO_DETAILS_NOT_FOUND;

@Slf4j
@Service
public class WebLogoDetailsService extends CommonValidator<Request> {

    private final WebLogoDetailsRepository webLogoDetailsRepository;

    private final AmazonS3Service amazonS3Service;

    public WebLogoDetailsService(InaPayMessages inaPayMessages, WebLogoDetailsRepository webLogoDetailsRepository, AmazonS3Service amazonS3Service) {
        super(inaPayMessages);
        this.webLogoDetailsRepository = webLogoDetailsRepository;
        this.amazonS3Service = amazonS3Service;
    }

    public WebLogoResponse addWebLogoDetails(WebLogoAddRequest request, MultipartFile webLogoFile) throws IOException {

        evaluate(request.getApiInContext());
        log.info("---> Started add or update web logo details.....!");
        List<WebLogoDetails> webLogoDetailsList = webLogoDetailsRepository.findAllByIsDeletedFalse().orElse(List.of());
        WebLogoDetails webLogoDetailsToSaveOrUpdate = webLogoDetailsList.isEmpty() ? prepareWebLogoDetails(request) : webLogoDetailsList.getFirst();
        if(request.getLogoUrl() != null && StringUtils.isNotBlank(request.getLogoUrl())) {
            webLogoDetailsToSaveOrUpdate.setLogoUrl(request.getLogoUrl());
            webLogoDetailsToSaveOrUpdate.setHeaderBackground(request.getHeaderBackground());
            webLogoDetailsToSaveOrUpdate.setHeaderTextColour(request.getHeaderTextColour());
            webLogoDetailsToSaveOrUpdate.setFooterBackground(request.getFooterBackground());
            webLogoDetailsToSaveOrUpdate.setFooterTextColour(request.getFooterTextColour());
            webLogoDetailsToSaveOrUpdate.setUpdatedBy(GTMSCommonUtils.getUserName());
            webLogoDetailsToSaveOrUpdate.setUpdatedTs(Timestamp.from(Instant.now()));
        }
        else if (webLogoFile == null || webLogoFile.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    WEB_LOGO_SHOULD_NOT_EMPTY, messages.get(WEB_LOGO_SHOULD_NOT_EMPTY), new Throwable());
        }
        else {
            String contentType = Files.probeContentType(Paths.get(Objects.requireNonNull(webLogoFile.getOriginalFilename())));
            if(!List.of("image/jpeg", "image/png").contains(contentType)){
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                        WEB_LOGO_TYPE_NOT_ALLOWED, messages.get(WEB_LOGO_TYPE_NOT_ALLOWED), new Throwable());
            }
            if(StringUtils.isNotBlank(webLogoDetailsToSaveOrUpdate.getLogoUrl())){
                amazonS3Service.deleteFiles("webLogo", List.of(webLogoDetailsToSaveOrUpdate.getLogoUrl()));
            }
            webLogoDetailsToSaveOrUpdate.setLogoUrl(amazonS3Service.uploadFileAndGetUrl(webLogoFile, "webLogo"));
        }

        WebLogoDetails webLogoDetails = webLogoDetailsRepository.save(webLogoDetailsToSaveOrUpdate);
        String message = "Web logo details added Successfully";
        log.info(message);

        return prepareWebLogoResponse(webLogoDetails, request.getApiInContext().getInputRefId(), message);
    }

    private WebLogoDetails prepareWebLogoDetails(WebLogoAddRequest request) {
        return WebLogoDetails
                .builder()
                .headerBackground(request.getHeaderBackground())
                .headerTextColour(request.getHeaderTextColour())
                .footerBackground(request.getFooterBackground())
                .footerTextColour(request.getFooterTextColour())
                .isDeleted(Boolean.FALSE)
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .build();
    }

    private WebLogoResponse prepareWebLogoResponse(Object outputData, String inputRefId, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setStatus("Success");
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        WebLogoResponse webLogoResponse = new WebLogoResponse();
        webLogoResponse.setApiOutContext(apiOutContext);
        if(outputData != null) {
            webLogoResponse.setOutputData(outputData);
        }
        return webLogoResponse;
    }

    public WebLogoResponse fetchWebLogoDetails(Request request) {
        evaluate(request.getApiInContext());
        log.info("---> Started fetching web logo details.....!");
        List<WebLogoDetails> webLogoDetailsList = webLogoDetailsRepository.findAllByIsDeletedFalse()
                .orElse(List.of());
        if(webLogoDetailsList.isEmpty() ){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    WEB_LOGO_DETAILS_NOT_FOUND, messages.get(WEB_LOGO_DETAILS_NOT_FOUND), new Throwable());
        }
        else {
            WebLogoDetails webLogoDetails = webLogoDetailsList.getFirst();
            String message = "Web logo details fetched successfully";
            log.info(message);
            return prepareWebLogoResponse(webLogoDetails, request.getApiInContext().getInputRefId(), message);
        }
    }

    @Override
    public void evaluate(Request request) throws CommonValidationException {
        // Intentionally left blank
    }
}
