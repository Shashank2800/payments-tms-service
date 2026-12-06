package com.ina.gtms.service;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.PackageFiles;
import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.packagefiles.*;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.schedulepackagefiles.FilesData;
import com.ina.gtms.model.schedulepackagefiles.FilesInfo;
import com.ina.gtms.repository.PackageFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.SUFFIX;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.PACKAGE_FILES_ALREADY_EXISTS;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_PACKAGE_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.NO_CHANGE_IN_LIST_OF_FILES;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_ASSOCIATED_PACKAGE_FILES_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.PACKAGE_FILES_CANNOT_BE_DELETED;
import static com.ina.gtms.utils.GTMSCommonUtils.*;

@Slf4j
@Service
public class PackageFilesService extends CommonValidator<PackageFilesCreateRequest> {

    private final PackageFilesRepository packageFilesRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final AmazonS3Service amazonS3Service;

    @Autowired
    protected PackageFilesService(InaPayMessages messages, PackageFilesRepository packageFilesRepository, AuditDetailsRepository auditDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, SchedulePackageFilesRepository schedulePackageFilesRepository, AmazonS3Service amazonS3Service) {
        super(messages);
        this.packageFilesRepository = packageFilesRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.amazonS3Service = amazonS3Service;
    }

    private String inputRefId;

    @Override
    public void evaluate(PackageFilesCreateRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public PackageFilesResponse addPackageFiles(PackageFilesCreateRequest request, List<MultipartFile> listOfFiles){
        evaluate(request.getApiInContext());
        log.info("--> Started add package files......!");
        inputRefId = request.getApiInContext().getInputRefId();
        PackageFilesInfo packageFilesInfo = request.getPackageFilesInfo();
        UUID merchantId = UUID.fromString(packageFilesInfo.getMerchantId());

        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(inputRefId, INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        List<PackageFiles> packageFilesList = packageFilesRepository.findByMerchantIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getFileType().equals(request.getPackageFilesInfo().getFileType()))
                .toList();
        if (!packageFilesList.isEmpty()){
            throw new CommonValidationException(inputRefId, PACKAGE_FILES_ALREADY_EXISTS, messages.get(PACKAGE_FILES_ALREADY_EXISTS), new Throwable());
        }

        PackageFiles packageFilesToSave = preparePackageFiles(packageFilesInfo, listOfFiles, inputRefId);
        PackageFiles packageFiles = packageFilesRepository.save(packageFilesToSave);
        packageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId));
        String auditMessage = "package files created successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(packageFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, packageFiles.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Add package files audited successfully.....!");

        return preparePackageFilesResponse(packageFiles, inputRefId, auditMessage);
    }

    private PackageFiles preparePackageFiles(PackageFilesInfo packageFilesInfo, List<MultipartFile> listOfFiles, String inputRefId){
        PackageFiles packageFiles = new PackageFiles();
        packageFiles.setFileType(packageFilesInfo.getFileType());
        packageFiles.setListOfFilesData(getListOfFilesData(amazonS3Service, packageFilesInfo.getMerchantId() + SUFFIX + packageFilesInfo.getFileType(), listOfFiles, inputRefId, messages));
        packageFiles.setMerchantId(UUID.fromString(packageFilesInfo.getMerchantId()));
        packageFiles.setCreatedBy(GTMSCommonUtils.getUserName());
        packageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        packageFiles.setCreatedTs(Timestamp.from(Instant.now()));
        packageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        packageFiles.setIsDeleted(Boolean.FALSE);
        return packageFiles;
    }

    private PackageFilesResponse preparePackageFilesResponse(Object outputData, String inputRefId, String message){
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        PackageFilesResponse packageFilesResponse = new PackageFilesResponse();
        packageFilesResponse.setApiOutContext(apiOutContext);
        if(outputData != null){
            packageFilesResponse.setOutputData(outputData);
        }
        return packageFilesResponse;
    }

    public PackageFilesResponse fetchPackageFilesById(GetRequest request){
        evaluate(request.getApiInContext());
        UUID packageFilesId = request.getGtmsCommonRequest().getId();
        log.info("--> Fetch package files by id : {}", packageFilesId);
        inputRefId = request.getApiInContext().getInputRefId();
        PackageFiles packageFiles = packageFilesRepository.findByIdAndIsDeletedFalse(packageFilesId)
                .orElseThrow(()->
                        new CommonValidationException(inputRefId,
                                INVALID_PACKAGE_ID, messages.get(INVALID_PACKAGE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(packageFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        packageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId));
        log.info("<-- package files fetched successfully by id.....!");
        return preparePackageFilesResponse(packageFiles, inputRefId, messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public PackageFilesResponse updatePackageFiles(PackageFilesUpdateRequest request, List<MultipartFile> listOfFiles){
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating package files info.....!");
        inputRefId = request.getApiInContext().getInputRefId();
        UUID packageFilesId = request.getGtmsCommonRequest().getId();
        PackageFiles packageFiles = packageFilesRepository.findByIdAndIsDeletedFalse(packageFilesId)
                .orElseThrow(()->
                        new CommonValidationException(inputRefId, INVALID_PACKAGE_ID, messages.get(INVALID_PACKAGE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(packageFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        PackageFiles clonePackageFiles = GTMSCommonUtils.copyProperties(PackageFiles.class, packageFiles);
        List<FilesData> filesDataList = convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId);
        List<String> listOfHttpUrls = filesDataList
                .stream()
                .map(FilesData::getFileUrl)
                .toList();
        boolean isNotValid = checkWhetherFilesAreDuplicate(listOfFiles, listOfHttpUrls);
        if (isNotValid) {
            throw new CommonValidationException(inputRefId,
                    NO_CHANGE_IN_LIST_OF_FILES, messages.get(NO_CHANGE_IN_LIST_OF_FILES), new Throwable());
        }
        else {
            List<FilesInfo> filesInfoList = validateAndGetFilesInfoList(listOfFiles, filesDataList);
            List<MultipartFile> eligibleListOfFiles = listOfFiles.stream()
                    .filter(file -> filesInfoList.stream()
                            .anyMatch(filesInfo -> !StringUtils.isNotBlank(filesInfo.getFailedReason())))
                    .toList();
            List<String> newlyUpdatedListOfFilesData = getListOfFilesData(amazonS3Service, packageFiles.getMerchantId() + SUFFIX + packageFiles.getFileType(), eligibleListOfFiles, inputRefId, messages);
            newlyUpdatedListOfFilesData.addAll(0, packageFiles.getListOfFilesData());
            packageFiles.setListOfFilesData(newlyUpdatedListOfFilesData);
            packageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
            packageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
            PackageFiles updatedPackageFiles = packageFilesRepository.save(packageFiles);
            updatedPackageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(updatedPackageFiles.getListOfFilesData(), inputRefId));
            String auditMessage = "package files updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(clonePackageFiles, updatedPackageFiles);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, updatedPackageFiles.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Updated package files and also audited successfully.....!");

            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(updatedPackageFiles,
                    filesInfoList.stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList());
            return preparePackageFilesResponse(bulkCommonResponse, inputRefId, auditMessage);
        }

    }

    private List<FilesInfo> validateAndGetFilesInfoList(List<MultipartFile> listOfFiles, List<FilesData> filesDataList) {
        List<FilesInfo> filesInfoList = new ArrayList<>();
        for (MultipartFile file : listOfFiles) {
            FilesInfo filesInfo = new FilesInfo();
            String fileName = file.getOriginalFilename();

            filesInfo.setFileName(fileName);
            for (FilesData filesData : filesDataList) {
                if (filesData.getFileName().equals(fileName)) {
                    filesInfo.setFailedReason("The given file is already exists.");
                    break;
                }
            }

            filesInfoList.add(filesInfo);
        }
        return filesInfoList;
    }

    public PackageFilesResponse deletePackageFiles(CommonDeleteRequest request){
        evaluate(request.getApiInContext());
        log.info("--> Initiate delete package files....!");
        inputRefId = request.getApiInContext().getInputRefId();
        UUID packageFilesId = request.getGtmsCommonRequest().getId();
        PackageFiles packageFiles = packageFilesRepository.findByIdAndIsDeletedFalse(packageFilesId)
                .orElseThrow(()->
                        new CommonValidationException(inputRefId, INVALID_PACKAGE_ID, messages.get(INVALID_PACKAGE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(packageFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findByMerchantIdAndIsDeleted(packageFiles.getMerchantId(), false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(schedulePackageFiles -> schedulePackageFiles.getFileType().equals(packageFiles.getFileType()))
                .toList();

        if(!schedulePackageFilesList.isEmpty()){
            PackageFilesResponse packageFilesResponse = new PackageFilesResponse();
            List<String> listOfSerialNumbers = schedulePackageFilesList.stream().map(SchedulePackageFiles::getSerialNumber).toList();
            packageFilesResponse.setApiOutContext(
                    buildApiOutContext(inputRefId, PACKAGE_FILES_CANNOT_BE_DELETED, messages.get(PACKAGE_FILES_CANNOT_BE_DELETED))
            );
            packageFilesResponse.setOutputData(Map.of("listOfSerialNumbers", listOfSerialNumbers));
            return packageFilesResponse;
        }

        PackageFiles clonePackageFiles = GTMSCommonUtils.copyProperties(PackageFiles.class, packageFiles);
        packageFiles.setIsDeleted(Boolean.TRUE);
        packageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        packageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        List<String> listOfHttpUrls = convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), request.getApiInContext().getInputRefId())
                .stream()
                .map(FilesData::getFileUrl)
                .toList();
        amazonS3Service.deleteFiles(packageFiles.getMerchantId() + SUFFIX + packageFiles.getFileType(), listOfHttpUrls);
        packageFilesRepository.save(packageFiles);
        String message = "package files (" + packageFiles.getId() +") deleted successfully";
        String auditMessage = "Package files deleted successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(clonePackageFiles, packageFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, packageFiles.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Deleted package files and also audited successfully.....!");

        return preparePackageFilesResponse(null, inputRefId, message);
    }

    public PackageFilesResponse fetchAllPackageFiles(Request request){
        evaluate(request.getApiInContext());
        inputRefId = request.getApiInContext().getInputRefId();
        log.info("--> Fetch all package files....!");
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        List<PackageFiles> sortedPackageFilesList = packageFilesRepository
                .findAllByIsDeletedFalse()
                .stream()
                .sorted(Comparator.comparing(PackageFiles::getUpdatedTs))
                .filter(packageFiles -> fetchedMerchantDetails == null || packageFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                .map(packageFiles -> {
                    packageFiles.setFilesDataList(
                            convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId)
                    );
                    return packageFiles;
                })
                .toList()
                .reversed();
        log.info("<-- Fetched all package files successfully....!");
        return preparePackageFilesResponse(sortedPackageFilesList,inputRefId,"All package files");
    }

    public PackageFilesResponse fetchPackageFilesByMerchantId(GetRequest request){
        evaluate(request.getApiInContext());
        inputRefId = request.getApiInContext().getInputRefId();
        UUID merchantId = request.getGtmsCommonRequest().getId();
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("--> Started fetching package files based on merchant id : {}", merchantId);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(inputRefId,
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        List<PackageFiles> sortedPackageFilesList = packageFilesRepository
                .findByMerchantIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(PackageFiles::getUpdatedTs))
                .map(packageFiles -> {
                    packageFiles.setFilesDataList(
                            convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId)
                    );
                    return packageFiles;
                })
                .toList()
                .reversed();
        if (sortedPackageFilesList.isEmpty()){
            throw new CommonValidationException(inputRefId,
                    MERCHANT_ASSOCIATED_PACKAGE_FILES_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_PACKAGE_FILES_NOT_FOUND), new Throwable());
        }

        log.info("<-- Fetched All package files based on merchant id successfully....!");
        return preparePackageFilesResponse(sortedPackageFilesList, inputRefId,"Merchant associated package files");
    }

    public PackageFilesResponse deleteIndividualPackageFiles(PackageFilesIndividualDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate individual delete package files....!");
        inputRefId = request.getApiInContext().getInputRefId();
        PackageFiles packageFiles = packageFilesRepository.findByIdAndIsDeletedFalse(UUID.fromString(request.getPackageFilesId()))
                .orElseThrow(()->
                        new CommonValidationException(inputRefId, INVALID_PACKAGE_ID, messages.get(INVALID_PACKAGE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(packageFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        PackageFiles clonePackageFiles = GTMSCommonUtils.copyProperties(PackageFiles.class, packageFiles);
        List<FilesInfo> filesInfoList = validateByDB(packageFiles, request.getFilesInfoList());
        List<FilesInfo> eligibleFilesInfoList = filesInfoList.stream()
                .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                .toList();
        List<FilesData> packageFilesDataList = new ArrayList<>(convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId));
        packageFilesDataList.removeIf(filesData ->
                     eligibleFilesInfoList.stream()
                            .anyMatch(fileInfo -> {
                                if (fileInfo.getFileId().equals(filesData.getFileId())) {
                                    amazonS3Service.deleteFiles(packageFiles.getMerchantId() + SUFFIX + packageFiles.getFileType(), List.of(filesData.getFileUrl()));
                                    return true;
                                }
                                return false;
                            })

        );
        List<String> listOfFilesData = new ArrayList<>();
        for(FilesData filesData : packageFilesDataList){
            try {
                listOfFilesData.add(OBJECT_MAPPER.writeValueAsString(filesData));
            } catch (JsonProcessingException exception) {
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(), inputRefId);
            }
        }
        String auditMessage;
        AuditDetails auditDetails;
        Changeset changeset;
        packageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        packageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        if(listOfFilesData.isEmpty()) {
            packageFiles.setIsDeleted(true);
            auditMessage = "Package files deleted successfully";
            changeset = GTMSCommonUtils.getChangeSet(clonePackageFiles, packageFiles);
            auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, packageFiles.getId(),
                    EventType.PACKAGE, EventSubType.DELETE, auditMessage);
        } else {
            packageFiles.setListOfFilesData(listOfFilesData);
            auditMessage = "Package files deleted individually";
            changeset = GTMSCommonUtils.getChangeSet(clonePackageFiles, packageFiles);
            auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, packageFiles.getId(),
                    EventType.PACKAGE, EventSubType.UPDATE, auditMessage);
        }
        log.info(auditMessage);
        packageFilesRepository.save(packageFiles);
        auditDetailsRepository.save(auditDetails);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                filesInfoList.stream()
                        .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                        .toList(),
                filesInfoList.stream()
                        .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                        .toList()
        );
        log.info("<--  Individual delete package files....!");
        return preparePackageFilesResponse(bulkCommonResponse, inputRefId,"package files individual deletion");
    }

    private List<FilesInfo> validateByDB(PackageFiles packageFiles,List<FilesInfo> filesInfoList) {

        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findByMerchantIdAndIsDeleted(packageFiles.getMerchantId(), false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(schedulePackageFiles1 -> schedulePackageFiles1.getFileType().equals(packageFiles.getFileType()))
                .toList();
        List<FilesData> packageFilesDataList = convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(), inputRefId);

        Map<String, FilesData> packageFilesDataMap = packageFilesDataList.stream()
                .collect(Collectors.toMap(FilesData::getFileId, f -> f));

        for (FilesInfo filesInfo : filesInfoList) {
            FilesData match = packageFilesDataMap.get(filesInfo.getFileId());
            if (match == null) {
                filesInfo.setFailedReason("The given file is not present");
            } else {
                filesInfo.setFileName(match.getFileName());
            }
        }
        if (!schedulePackageFilesList.isEmpty()) {

            Map<FilesInfo, List<String>> notValidMap = new HashMap<>();

            for (SchedulePackageFiles schedulePackageFiles : schedulePackageFilesList) {
                    List<FilesData> schedulePackageFilesDataList = convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(), inputRefId);

                    Map<String, FilesData> filesDatamap = schedulePackageFilesDataList.stream()
                            .collect(Collectors.toMap(FilesData::getFileId, f -> f));

                validateFilesInfo(filesInfoList, schedulePackageFiles, filesDatamap, notValidMap);
            }
            if(!notValidMap.isEmpty()){
                notValidMap.forEach(((filesInfo, serialNumbersList) ->{
                            filesInfo.setFailedReason("This file is linked with devices, so it can’t be delete.");
                            filesInfo.setListOfSerialNumbers(serialNumbersList);
                        }
                ));
            }
        }

        return filesInfoList;
    }

    public void validateFilesInfo(List<FilesInfo> filesInfoList, SchedulePackageFiles schedulePackageFiles, Map<String, FilesData> filesDatamap, Map<FilesInfo, List<String>> notValidMap) {
        for (FilesInfo filesInfo : filesInfoList) {
            FilesData match = filesDatamap.get(filesInfo.getFileId());
            if (match != null && filesInfo.getFailedReason() == null) {
                filesInfo.setFileName(match.getFileName());
                // Grouping matched filesInfo and listOfSerialNumbers
                notValidMap
                        .computeIfAbsent(filesInfo, k -> new ArrayList<>())
                        .add(schedulePackageFiles.getSerialNumber());
            }
        }
    }

}


