package com.ina.gtms.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.MapDifference;
import com.google.common.collect.Maps;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ModelDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.audit.KeyBeforeAfter;
import com.ina.gtms.model.audit.KeyValue;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.schedulepackagefiles.FileType;
import com.ina.gtms.model.schedulepackagefiles.FilesData;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ModelDetailsRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import com.ina.gtms.security.authz.service.DynamicAuthorizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.text.MessageFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;

@Slf4j
@Component
public class GTMSCommonUtils {

    private static final String DATE_FORMAT = "yyyy-MM-dd-HH-mm";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern(DATE_FORMAT);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    public static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static String clientReference;

    @SuppressWarnings({"java:S2696"})
    @Value("${client.reference}")
    public void setClientReference(String reference) {
        GTMSCommonUtils.clientReference = reference;
    }

    private static DynamicAuthorizationService dynamicAuthorizationService;

    @SuppressWarnings({"java:S2696"})
    @Autowired
    public void setDynamicAuthorizationService(DynamicAuthorizationService authzService) {
        GTMSCommonUtils.dynamicAuthorizationService = authzService;
    }

    private GTMSCommonUtils(){
    }

    @SneakyThrows
    public static <S, T> T copyProperties(Class<T> targetClz, S source) {
        T target = targetClz.getDeclaredConstructor().newInstance();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    @SneakyThrows
    public static <S, T> T copyProperties(T target, S source,String... ignoreProp) {
        BeanUtils.copyProperties(source, target, ignoreProp);
        return target;
    }

    @SneakyThrows
    public static String format(String data, String... args) {
        return MessageFormat.format(data, (Object[]) args);
    }

    public static String getTimesAndZone() {
        ZonedDateTime currentDateTime = ZonedDateTime.now(ZoneId.of("UTC"));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        return currentDateTime.format(formatter);
    }

    public static String getChecksum(String inputChecksum) {
        StringBuilder hexString = new StringBuilder();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(inputChecksum.getBytes(StandardCharsets.UTF_8));
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
        } catch (NoSuchAlgorithmException e) {
            log.error("checksum failed");
        }
        return hexString.toString();
    }

    public static String getUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        Object sid = jwt.getClaims().get("sid");
        return sid != null ? sid.toString() : null;
    }

    public static String getUserName() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }
        Object username = jwt.getClaims().get("preferred_username");
        return username != null ? username.toString() : null;
    }

    public static String getMerchantId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return null;
        }

        Object mid = jwt.getClaims().get("mid");

        return mid != null ? mid.toString() : null;
    }

    public static List<String> getUserRoles() {
        if (dynamicAuthorizationService != null) {
            try {
                List<String> dynamicRoles = dynamicAuthorizationService.getUserRoles();
                if (dynamicRoles != null && !dynamicRoles.isEmpty()) {
                    return dynamicRoles;
                }
            } catch (Exception e) {
                log.debug("Could not fetch dynamic roles, falling back to token: {}", e.getMessage());
            }
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return Collections.emptyList();
        }

        Object tmsClientObj = jwt.getClaimAsMap("resource_access").get(clientReference);
        Object roles = (tmsClientObj instanceof Map<?, ?> map) ? map.get("roles") : null;

        return roles instanceof Collection<?> collection
                ? collection.stream().map(Object::toString).toList()
                : Collections.emptyList();
    }

    public static boolean isFutureDate(String givenDate) {
        SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_FORMAT);
        dateFormat.setLenient(false);
        try {
            Date parsedDate = dateFormat.parse(givenDate);
            LocalDateTime givenTime = new Timestamp(parsedDate.getTime()).toLocalDateTime().plusSeconds(30);
            LocalDateTime currentTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
            return givenTime.isAfter(currentTime);
        } catch (ParseException e) {
            log.error("Invalid date format: {}", e.getMessage());
            return false;
        }
    }

    public static boolean isFutureDateAndBeforeValidUpTo(String inputValidUpTo) {
        SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_FORMAT);
        dateFormat.setLenient(false);
        try {
            Date parsedDate = dateFormat.parse(inputValidUpTo);
            Timestamp timestamp = new Timestamp(parsedDate.getTime());
            Timestamp currentTimestamp = new Timestamp(System.currentTimeMillis());
            return currentTimestamp.after(timestamp);
        } catch (ParseException e) {
            log.error("isFutureDateAndBeforeValidUpTo: Invalid date format: {}", e.getMessage());
            return false;
        }
    }

    public static boolean validateValidFromIsAfterTheValidUpToDate(String validFrom, String validUpTo) {
        LocalDateTime fromDate = LocalDateTime.parse(validFrom, FORMATTER);
        LocalDateTime toDate = LocalDateTime.parse(validUpTo, FORMATTER);
        return toDate.isAfter(fromDate);
    }

    public static boolean isCurrentDateBetween(String fromDate, String toDate) {
        LocalDateTime fromDateTime = LocalDateTime.parse(fromDate, FORMATTER);
        LocalDateTime toDateTime = LocalDateTime.parse(toDate, FORMATTER);
        LocalDateTime now = LocalDateTime.now();
        return (now.isAfter(fromDateTime) || now.isEqual(fromDateTime)) && now.isBefore(toDateTime);
    }

    public static boolean validateValidUpTo(String toDate) {
        LocalDateTime toDateTime = LocalDateTime.parse(toDate, FORMATTER);
        LocalDateTime now = LocalDateTime.now();
        return (now.isAfter(toDateTime));
    }

    public static Timestamp convertStringToTimestamp(String giveTime) {
            LocalDateTime givenTime = LocalDateTime.parse(giveTime, FORMATTER);
            return Timestamp.valueOf(givenTime);
    }

    public static String convertTimestampToString(Timestamp givenTime) {
        return givenTime.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    public static boolean isTimestampWithinRange(Timestamp givenTimestamp, int minutesBefore) {
        Timestamp thresholdTime = Timestamp.from(Instant.now().minus(minutesBefore, ChronoUnit.MINUTES));
        return givenTimestamp.after(thresholdTime);
    }

    public static <T> Changeset getChangeSet(T before) {
        if (before == null) {
            return Changeset.builder()
                    .added(Collections.emptySet())
                    .build();
        }
        Map<String, Object> beforeMap = OBJECT_MAPPER.convertValue(before, new TypeReference<Map<String, Object>>() {});
        Set<KeyValue<String>> added = mapToKeyValueSet(beforeMap);
        return Changeset.builder()
                .added(added)
                .build();
    }

    public static <T> Changeset getChangeSet(T before, T after) {
        if (after == null) {
            return emptyChangeset();
        }

        Map<String, Object> beforeMap = before != null
                ? OBJECT_MAPPER.convertValue(before, new TypeReference<>() {})
                : Map.of();

        Map<String, Object> afterMap = OBJECT_MAPPER.convertValue(after, new TypeReference<>() {});

        MapDifference<String, Object> difference = Maps.difference(beforeMap, afterMap);

        return Changeset.builder()
                .added(processAdditions(difference.entriesOnlyOnRight()))
                .removed(processRemovals(difference.entriesOnlyOnLeft()))
                .changed(processChanges(difference.entriesDiffering()))
                .build();
    }

    private static Set<KeyValue<String>> mapToKeyValueSet(Map<String, Object> map) {
        Set<KeyValue<String>> result = new HashSet<>();
        map.forEach((key, value) -> result.add(new KeyValue<>(key, String.valueOf(value))));
        return result;
    }

    private static Set<KeyValue<String>> processAdditions(Map<String, Object> entries) {
        Set<KeyValue<String>> additions = new HashSet<>();
        entries.forEach((key, value) -> {
            if (!ObjectUtils.isEmpty(value)) {
                additions.add(new KeyValue<>(key, String.valueOf(value)));
            }
        });
        return additions;
    }

    private static Set<KeyValue<String>> processRemovals(Map<String, Object> entries) {
        Set<KeyValue<String>> removals = new HashSet<>();
        entries.forEach((key, value) -> {
            if (!ObjectUtils.isEmpty(value)) {
                removals.add(new KeyValue<>(key, String.valueOf(value)));
            }
        });
        return removals;
    }

    private static Set<KeyBeforeAfter> processChanges(Map<String, MapDifference.ValueDifference<Object>> entries) {
        Set<KeyBeforeAfter> changes = new HashSet<>();
        entries.forEach((key, diff) -> {
            if (shouldAdd(diff)) {
                changes.add(createAddedKeyValue(key, diff.rightValue()));
            } else if (shouldRemove(diff)) {
                changes.add(createRemovedKeyValue(key, diff.leftValue()));
            } else {
                changes.add(createChangedKeyBeforeAfter(key, diff));
            }
        });
        return changes;
    }

    private static boolean shouldAdd(MapDifference.ValueDifference<Object> diff) {
        return ObjectUtils.isEmpty(diff.leftValue()) && !ObjectUtils.isEmpty(diff.rightValue());
    }

    private static boolean shouldRemove(MapDifference.ValueDifference<Object> diff) {
        return !ObjectUtils.isEmpty(diff.leftValue()) && ObjectUtils.isEmpty(diff.rightValue());
    }

    private static KeyBeforeAfter createChangedKeyBeforeAfter(String key, MapDifference.ValueDifference<Object> diff) {
        KeyBeforeAfter change = new KeyBeforeAfter();
        change.setKey(key);
        change.setBefore(Objects.toString(diff.leftValue(), ""));
        change.setAfter(Objects.toString(diff.rightValue(), ""));
        return change;
    }

    private static KeyBeforeAfter createAddedKeyValue(String key, Object value) {
        KeyBeforeAfter keyValue = new KeyBeforeAfter();
        keyValue.setKey(key);
        keyValue.setAfter(String.valueOf(value));
        keyValue.setBefore("");
        return keyValue;
    }

    private static KeyBeforeAfter createRemovedKeyValue(String key, Object value) {
        KeyBeforeAfter keyValue = new KeyBeforeAfter();
        keyValue.setKey(key);
        keyValue.setBefore(String.valueOf(value));
        keyValue.setAfter("");
        return keyValue;
    }

    private static Changeset emptyChangeset() {
        return Changeset.builder()
                .added(new HashSet<>())
                .removed(new HashSet<>())
                .changed(new HashSet<>())
                .build();
    }

    public static AuditDetails prepareAuditDetails(Changeset changeSet, UUID auditGivenId,EventType eventType, EventSubType eventSubType, String message) {
        return AuditDetails
                .builder()
                .auditGivenId(auditGivenId)
                .auditMessage(message)
                .eventType(eventType)
                .eventSubType(eventSubType)
                .changeset(changeSet)
                .createdBy(getUserName())
                .createdTs(Timestamp.from(Instant.now()))
                .build();
    }

    public static String extractBearerToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt token = jwtAuth.getToken();
            String tokenValue = token.getTokenValue();
            return "Bearer " + tokenValue;
        } else {
            String authType = authentication != null ? authentication.getClass().getName() : "null";
            throw new IllegalStateException("Unexpected authentication type: " + authType);
        }
    }

    public static Long getRandomNumber() {
        return SECURE_RANDOM.nextLong(9999999L);
    }

    public static <T> void applyConstraintValidations(List<T> items, java.util.function.BiConsumer<T, String> failedReasonSetter) {
        if (items == null || items.isEmpty()) {
            return;
        }
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            for (T item : items) {
                Set<ConstraintViolation<T>> violations = validator.validate(item);
                if (!violations.isEmpty()) {
                    String reason = violations.stream()
                            .map(ConstraintViolation::getMessage)
                            .collect(Collectors.joining(", "));
                    failedReasonSetter.accept(item, reason);
                }
            }
        }
    }

    public static List<BulkIdsInfo> validateBulkIdsInfo(List<BulkIdsInfo> bulkIdsInfo) {
        Set<String> seen = new HashSet<>();
        List<BulkIdsInfo> filterBulkIdsInfo = bulkIdsInfo
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if (!seen.add(info.getId())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate id in the given list ");
                    }
                    return info;
                }).toList();
        applyConstraintValidations(bulkIdsInfo, BulkIdsInfo::setFailedReason);
        return filterBulkIdsInfo;
    }

    public static List<SerialNumbersInfo> validateSerialNumbersInfo(List<SerialNumbersInfo> serialNumbersInfo) {
        Set<String> seen = new HashSet<>();
        List<SerialNumbersInfo> filterSerialNumbersInfo = serialNumbersInfo
                .stream()
                .map(info -> {
                    info.setFailedReason("");

                    if (!seen.add(info.getSerialNumber())) {
                        info.setFailedReason(info.getFailedReason() + "Duplicate serial number in the given list ");
                    }
                    return info;
                }).toList();
        applyConstraintValidations(filterSerialNumbersInfo, SerialNumbersInfo::setFailedReason);
        return filterSerialNumbersInfo;
    }

    public static void validateDates(String status, String validFrom, String validUpTo, ApiInContext apiInContext,InaPayMessages messages){
        if(validFrom.equals(validUpTo)) {
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, messages.get(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES), new Throwable());
        }
        boolean isValid = GTMSCommonUtils.validateValidFromIsAfterTheValidUpToDate(validFrom, validUpTo);

        boolean isFromDateFuture = GTMSCommonUtils.isFutureDate(validFrom);
        boolean isToDateFuture = GTMSCommonUtils.isFutureDate(validUpTo);
        if(!isFromDateFuture && !status.equals("ACTIVE")) {
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    INVALID_VALID_FROM_DATE, messages.get(INVALID_VALID_FROM_DATE), new Throwable());
        }
        else if(!isToDateFuture) {
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    INVALID_VALID_UP_TO_DATE, messages.get(INVALID_VALID_UP_TO_DATE), new Throwable());
        }

        if(!isValid) {
            throw new CommonValidationException(apiInContext.getInputRefId(),
                    VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, messages.get(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE), new Throwable());
        }
    }

    public static boolean checkWhetherFilesAreDuplicate(List<MultipartFile> listOfFiles,  List<String> listOfHttpUrls){
        List<String> filesUrls = new ArrayList<>(listOfHttpUrls);
        List<String> filesList = new ArrayList<>(listOfFiles.stream().map(MultipartFile::getOriginalFilename).toList());
        for (String url : listOfHttpUrls) {
            for (MultipartFile file : listOfFiles) {
                if(url.contains(Objects.requireNonNull(file.getOriginalFilename()))){
                    filesUrls.remove(url);
                    filesList.remove(file.getOriginalFilename());
                }
            }
        }
        return filesList.isEmpty() && filesUrls.isEmpty();
    }

    public static List<String> getListOfFilesData(AmazonS3Service amazonS3Service, String rootFolderName, List<MultipartFile> listOfFiles, String inputRefId, InaPayMessages messages) {
        List<String> listOfFilesData = new ArrayList<>();
        listOfFiles.forEach(file -> {
            FilesData filesData = new FilesData();
            try {
                String fileName = file.getOriginalFilename();
                if(!rootFolderName.contains(FileType.PACKAGE.name()) && !rootFolderName.contains(FileType.FIRMWARE.name())) {
                    String contentType = Files.probeContentType(Paths.get(Objects.requireNonNull(fileName)));
                    if(!Objects.requireNonNull(contentType).startsWith("image/") && !Objects.requireNonNull(contentType).startsWith("video/")){
                        throw new CommonValidationException(inputRefId, FILE_CONTENT_TYPE_NOT_ALLOWED,
                                messages.get(FILE_CONTENT_TYPE_NOT_ALLOWED), new Throwable());
                    }
                }
                filesData.setFileId(UUID.randomUUID().toString());
                filesData.setFileName(fileName);
                filesData.setSha256(computeAndGetSha256(file.getInputStream()));
                filesData.setFileUrl(amazonS3Service.uploadFileAndGetUrl(file, rootFolderName));
                filesData.setExtensionType(getFileExtensionType(fileName));
                filesData.setFileSizeInMB(getFileSizeInMB(file));
                listOfFilesData.add(OBJECT_MAPPER.writeValueAsString(filesData));
            } catch (Exception exception){
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(), inputRefId);
            }
        });
        return listOfFilesData;
    }

    private static Double getFileSizeInMB(MultipartFile file) {
        double sizeInMB = file.getSize() / (1024.0 * 1024.0);
        BigDecimal bd = BigDecimal.valueOf(sizeInMB)
                .setScale(2, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public static String getFileExtensionType(String filename) {
        return (filename != null && filename.contains(".")) ? filename.substring(filename.lastIndexOf('.') + 1) : "";
    }

    public static String computeAndGetSha256(InputStream input) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] buffer = new byte[8192];
        int read;
        while ((read = input.read(buffer)) != -1) {
            digest.update(buffer, 0, read);
        }
        byte[] hashed = digest.digest();

        StringBuilder stringBuilder = new StringBuilder();
        for (byte b : hashed) {
            stringBuilder.append(String.format("%02x", b));
        }
        return stringBuilder.toString();
    }

    public static List<FilesData> convertListOfFilesDataToFilesDataListObject(List<String> filesDataString, String inputRefId) {
        return filesDataString.stream().map(filesData -> {
            try {
                return OBJECT_MAPPER.readValue(filesData, FilesData.class);
            } catch (JsonProcessingException exception) {
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(), inputRefId);
            }
        }).toList();
    }

    public static int checkHowManyFilesAllowed(FileType fileType) {
        return switch (fileType){
            case  DASHBOARD_VIDEO, SCREENSAVER, INTERSTITIAL_AD, POPUP_AD, LOGIN_SCREEN, SPLASH_SCREEN -> 1;
            default -> 100;
        };
    }

    public static ApiOutContext buildApiOutContext(String inputRefId, String code, String message) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(code);
        apiOutContext.setMessage(message);
        return apiOutContext;
    }

    public static void checkAndValidateIfUserIsMerchant(UUID mid, ApiInContext apiInContext, MerchantDetailsRepository merchantDetailsRepository, InaPayMessages messages){
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(apiInContext, merchantDetailsRepository, messages);
        if(fetchedMerchantDetails != null && !fetchedMerchantDetails.getId().equals(mid)){
            throw new CommonValidationException(apiInContext.getInputRefId(), ACCESS_DENIED,
                    messages.get(ACCESS_DENIED), new Throwable());
        }
    }

    public static List<ModelDetails> fetchMerchantRelatedModelDetailsList(MerchantDetails fetchedMerchantDetails, DeviceDetailsRepository deviceDetailsRepository, ModelDetailsRepository modelDetailsRepository) {
        List<DeviceDetails> allDevices = deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId())
                .orElse(Collections.emptyList())
                .stream()
                .filter(deviceDetails -> !deviceDetails.getIsDeleted())
                .toList();
        Set<UUID> modelIds = allDevices.stream().map(DeviceDetails::getModelId).collect(Collectors.toSet());
        return modelDetailsRepository.findAllByIsDeletedFalse()
                .orElse(Collections.emptyList())
                .stream()
                .filter(modelDetails -> modelIds.contains(modelDetails.getId()))
                .toList();
    }

    public static MerchantDetails fetchMerchantDetailsIfUserIsMerchant(ApiInContext apiInContext, MerchantDetailsRepository merchantDetailsRepository, InaPayMessages messages) {
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT)){
            UUID mid = null;
            try {
                mid = UUID.fromString(Objects.requireNonNull(getMerchantId()));
            } catch (Exception exception){
                throw new CommonValidationException(apiInContext.getInputRefId(),
                        WRONG_UUID, messages.get(WRONG_UUID), new Throwable());
            }
            MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(mid,false)
                    .orElseThrow(() -> new CommonValidationException(apiInContext.getInputRefId(),
                            INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
            if(!merchantDetails.getName().equalsIgnoreCase(GTMSCommonUtils.getUserName())){
                throw new CommonValidationException(apiInContext.getInputRefId(),
                        INVALID_MERCHANT_TOKEN, messages.get(INVALID_MERCHANT_TOKEN), new Throwable());
            }
            return merchantDetails;
        }
        else return null;
    }

    public static List<UserDataRequest> prepareUserDataRequestList(List<MerchantDetails> merchantDetailsList){
        return merchantDetailsList
                .stream()
                .map(merchantDetails ->
                     UserDataRequest.builder()
                            .username(merchantDetails.getName())
                            .mid(String.valueOf(merchantDetails.getId()))
                            .firstName(merchantDetails.getName())
                            .lastName(merchantDetails.getName())
                            .email(merchantDetails.getEmail())
                            .otp(Boolean.TRUE.equals(merchantDetails.getIsOtpRequired()))
                            .build()
                )
                .toList();
    }

}
